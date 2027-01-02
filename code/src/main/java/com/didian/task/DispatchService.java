package com.didian.task;
import com.didian.common.BizException;
import com.didian.common.ErrorCode;
import com.didian.common.PageResult;
import com.didian.user.RiderProfile;
import com.didian.user.RiderMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.*;
import java.time.format.DateTimeParseException;
import java.util.*;

/**
 * 批次派发服务：I-31 幂等批次 + I-32 分配算法（CN-056）。
 * 顺序：待派发任务按创建时间 FIFO 取出 → 件型分组 → 同件型楼栋聚类 →
 * 候选骑手按“剩余容量最多 → 上次派发最久 → 今日单量最少 → riderId”排序 →
 * 逐单条件更新；本批同件型同楼栋优先沿用已分配骑手以保持聚类。
 */
@Service public class DispatchService {
 private static final LocalDateTime EPOCH = LocalDateTime.of(1970, 1, 1, 0, 0);
 private final TaskMapper tm; private final RiderMapper rm;
 @Value("${didian.dispatch.ack-seconds:60}") int ackSeconds;
 @Value("${didian.dispatch.capacity-score:6}") int capacity;
 public DispatchService(TaskMapper t,RiderMapper r){ this.tm=t; this.rm=r; }

 /** 统一截断到 15 分钟窗口起点，手动/定时触发共用同一幂等键。 */
 public static LocalDateTime windowOf(LocalDateTime now) {
  int minute = now.getMinute();
  return now.withMinute((minute / 15) * 15).withSecond(0).withNano(0);
 }

 @Transactional public Batch run(long stationId, LocalDateTime windowStart){
  if (stationId <= 0 || windowStart == null) {
   throw new BizException(ErrorCode.BAD_PARAM, "站点或窗口参数无效");
  }
  Batch b=new Batch(); b.stationId=stationId; b.windowStart=windowStart; b.windowEnd=windowStart.plusMinutes(15);
  Batch exist=tm.findBatch(stationId,windowStart); if(exist!=null) return exist; // 幂等：站点+窗口唯一
  tm.newBatch(b);
  if(b.id==null){ Batch again=tm.findBatch(stationId,windowStart); if(again!=null) return again; throw new BizException(ErrorCode.SYSTEM_ERROR, "批次写入失败"); }

  List<TaskOrder> ordered = groupForDispatch(tm.pending(stationId, 200));
  List<RiderProfile> riders = rm.availableToday(stationId);
  Map<Long,Integer> load = new HashMap<>();
  Map<Long,LocalDateTime> last = new HashMap<>();
  Map<Long,Integer> today = new HashMap<>();
  for (RiderProfile r : riders) {
   load.put(r.id, tm.inTransitScore(r.id));
   last.put(r.id, tm.lastDispatchAt(r.id));
   today.put(r.id, tm.todayDispatchedCount(r.id));
  }
  Map<String,Long> clusterOwner = new HashMap<>(); // sizeTier|building -> riderId
  LocalDateTime now = LocalDateTime.now();
  LocalDateTime deadline = now.plusSeconds(ackSeconds);
  int dispatched=0, score=0;
  for (TaskOrder o : ordered) {
   int cost = scoreOf(o.sizeTier);
   List<RiderProfile> eligible = new ArrayList<>();
   for (RiderProfile r : riders) {
    if (load.getOrDefault(r.id, 0) + cost <= capacity) eligible.add(r);
   }
   if (eligible.isEmpty()) continue;
   String clusterKey = String.valueOf(o.sizeTier) + "|" + String.valueOf(o.building);
   Long preferred = clusterOwner.get(clusterKey);
   RiderProfile chosen = null;
   if (preferred != null) {
    for (RiderProfile r : eligible) {
     if (r.id.equals(preferred)) { chosen = r; break; }
    }
   }
   if (chosen == null) {
    final int cap = capacity;
    eligible.sort(Comparator
            .<RiderProfile>comparingInt(r -> cap - load.getOrDefault(r.id, 0)).reversed()
            .thenComparing(r -> last.get(r.id) == null ? EPOCH : last.get(r.id))
            .thenComparingInt(r -> today.getOrDefault(r.id, 0))
            .thenComparingLong(r -> r.id));
    chosen = eligible.get(0);
   }
   if (tm.dispatch(o.id, chosen.id, b.id, deadline) == 1) {
    load.merge(chosen.id, cost, Integer::sum);
    today.merge(chosen.id, 1, Integer::sum);
    last.put(chosen.id, now);
    clusterOwner.put(clusterKey, chosen.id);
    dispatched++;
    score += cost;
   }
  }
  b.taskCount=dispatched; b.capacityScore=score;
  b.status = dispatched > 0 ? "DISPATCHED" : "GENERATED";
  tm.updateBatch(b);
  return b;
 }

 /** 件型分组（按首次出现的件型顺序）+ 组内楼栋聚类（按首次出现的楼栋顺序）+ 组内 FIFO。 */
 private static List<TaskOrder> groupForDispatch(List<TaskOrder> fifo) {
  Map<String, Map<String, List<TaskOrder>>> bySize = new LinkedHashMap<>();
  for (TaskOrder t : fifo) {
   String size = t.sizeTier == null ? "" : t.sizeTier;
   String building = t.building == null ? "" : t.building;
   bySize.computeIfAbsent(size, k -> new LinkedHashMap<>())
           .computeIfAbsent(building, k -> new ArrayList<>())
           .add(t);
  }
  List<TaskOrder> ordered = new ArrayList<>();
  for (Map<String, List<TaskOrder>> buildings : bySize.values()) {
   for (List<TaskOrder> tasks : buildings.values()) ordered.addAll(tasks);
  }
  return ordered;
 }

 static int scoreOf(String sizeTier) {
  return switch (sizeTier == null ? "" : sizeTier) {
   case "M" -> 2;
   case "L" -> 4;
   case "F" -> 3;
   default -> 1;
  };
 }

 public PageResult<Batch> listBatches(long stationId, String date) {
  if (stationId <= 0) throw new BizException(ErrorCode.BAD_PARAM, "站点 ID 无效");
  LocalDateTime start = null, end = null;
  if (date != null && !date.isBlank()) {
   try {
    LocalDate d = LocalDate.parse(date);
    start = d.atStartOfDay();
    end = d.plusDays(1).atStartOfDay();
   } catch (DateTimeParseException ex) {
    throw new BizException(ErrorCode.BAD_PARAM, "日期格式应为 yyyy-MM-dd");
   }
  }
  List<Batch> list = tm.listBatches(stationId, start, end);
  return PageResult.of(list.size(), list);
 }

 public Batch detail(long id) {
  if (id <= 0) throw new BizException(ErrorCode.BAD_PARAM, "批次 ID 无效");
  Batch b = tm.findBatchById(id);
  if (b == null) throw new BizException(ErrorCode.BAD_PARAM, "批次不存在");
  return b;
 }

 @Transactional public boolean ack(long taskId,long riderId){ return tm.ack(taskId,riderId)==1; }
 @Transactional public void reject(long taskId){ tm.backToPending(taskId); }
}
