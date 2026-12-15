package com.didian.task;
import com.didian.user.RiderProfile; import com.didian.user.RiderMapper; import org.springframework.beans.factory.annotation.Value; import org.springframework.stereotype.Service; import org.springframework.transaction.annotation.Transactional;
import java.time.*; import java.util.*;
@Service public class DispatchService {
 private final TaskMapper tm; private final RiderMapper rm;
 @Value("${didian.dispatch.ack-seconds:60}") int ackSeconds;
 @Value("${didian.dispatch.capacity-score:6}") int capacity;
 public DispatchService(TaskMapper t,RiderMapper r){ this.tm=t; this.rm=r; }
 @Transactional public Batch run(long stationId, LocalDateTime windowStart){
  Batch b=new Batch(); b.stationId=stationId; b.windowStart=windowStart; b.windowEnd=windowStart.plusMinutes(15);
  Batch exist=tm.findBatch(stationId,windowStart); if(exist!=null) return exist; // 幂等：站点+窗口唯一
  tm.newBatch(b); b.status="GENERATED";
  if(b.id==null){ Batch again=tm.findBatch(stationId,windowStart); if(again!=null) return again; } // 并发下已存在
  List<TaskOrder> list=tm.pending(stationId, 200);
  List<RiderProfile> riders=rm.availableToday(stationId);
  // 简化分配：容量未满的骑手轮转；实际按分数/上次派发/今日单量排序（rider_id 统一指 rider_profile.id）
  int i=0; LocalDateTime deadline=LocalDateTime.now().plusSeconds(ackSeconds);
  for(TaskOrder o: list){
   if(riders.isEmpty()) break;
   RiderProfile r=riders.get(i++ % riders.size());
   if(tm.inTransit(r.id) >= capacity) continue; // 容量约束（6 分，骨架按单数近似）
   tm.dispatch(o.id, r.id, b.id, deadline);
  }
  return b;
 }
 @Transactional public boolean ack(long taskId,long riderId){ return tm.ack(taskId,riderId)==1; }
 @Transactional public void reject(long taskId){ tm.backToPending(taskId); }
}
