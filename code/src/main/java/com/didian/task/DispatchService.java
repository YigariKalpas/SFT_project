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
 * 批次派发服务。当前为 A 端接管的 I-31 最小实现（CN-055）：
 * 批次幂等、基础容量检查、批次查询与定时入口已可用；
 * 完整 I-32 的件型分组/楼栋聚类/公平排序仍待 A 继续并由 B 复核。
 */
@Service public class DispatchService {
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
  List<TaskOrder> list=tm.pending(stationId, 200);
  List<RiderProfile> riders=rm.availableToday(stationId);
  Map<Long,Integer> load=new HashMap<>();
  for (RiderProfile r : riders) load.put(r.id, tm.inTransitScore(r.id));
  LocalDateTime deadline=LocalDateTime.now().plusSeconds(ackSeconds);
  int dispatched=0, score=0;
  for(TaskOrder o: list){
   int cost = switch (o.sizeTier == null ? "" : o.sizeTier) { case "M" -> 2; case "L" -> 4; case "F" -> 3; default -> 1; };
   RiderProfile chosen = null;
   for (RiderProfile r : riders) {
    if (load.getOrDefault(r.id, 0) + cost <= capacity) { chosen = r; break; }
   }
   if (chosen == null) continue;
   if (tm.dispatch(o.id, chosen.id, b.id, deadline) == 1) {
    load.merge(chosen.id, cost, Integer::sum);
    dispatched++;
    score += cost;
   }
  }
  b.taskCount=dispatched; b.capacityScore=score;
  b.status = dispatched > 0 ? "DISPATCHED" : "GENERATED";
  tm.updateBatch(b);
  return b;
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
