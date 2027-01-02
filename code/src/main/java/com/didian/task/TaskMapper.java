package com.didian.task;
import org.apache.ibatis.annotations.*; import java.util.List; import java.time.*;
@Mapper public interface TaskMapper {
 @Insert("insert ignore into batch(station_id,window_start,window_end) values(#{stationId},#{windowStart},#{windowEnd})")
 @Options(useGeneratedKeys=true,keyProperty="id") int newBatch(Batch b);
 @Select("select * from batch where station_id=#{stationId} and window_start=#{windowStart}") Batch findBatch(@Param("stationId") long s,@Param("windowStart") LocalDateTime ws);
 @Select("select * from batch where id=#{id}") Batch findBatchById(long id);
 @Select("""
         <script>
         select * from batch where station_id=#{stationId}
         <if test="start != null"> and window_start &gt;= #{start} and window_start &lt; #{end}</if>
         order by window_start desc, id desc
         </script>
         """)
 List<Batch> listBatches(@Param("stationId") long stationId, @Param("start") LocalDateTime start,
                         @Param("end") LocalDateTime end);
 @Update("update batch set task_count=#{taskCount}, capacity_score=#{capacityScore}, status=#{status} where id=#{id}")
 int updateBatch(Batch b);
 @Select("select * from task_order where station_id=#{stationId} and status='PENDING' order by created_at asc, id asc limit #{limit}") List<TaskOrder> pending(@Param("stationId") long s,@Param("limit") int n);
 @Update("update task_order set status='DISPATCHED', rider_id=#{riderId}, batch_id=#{batchId}, ack_deadline=#{deadline}, dispatched_at=now(), version=version+1 where id=#{id} and status='PENDING'")
 int dispatch(@Param("id") long id,@Param("riderId") long riderId,@Param("batchId") long batchId,@Param("deadline") LocalDateTime d);
 @Update("update task_order set status='ACCEPTED', accepted_at=now(), version=version+1 where id=#{id} and rider_id=#{riderId} and status='DISPATCHED' and now()<=ack_deadline")
 int ack(@Param("id") long id,@Param("riderId") long riderId);
 @Update("update task_order set status='PENDING', rider_id=null, reassign_count=reassign_count+1 where id=#{id} and status='DISPATCHED'")
 int backToPending(long id);
 @Select("select count(*) from task_order where rider_id=#{riderId} and status in ('DISPATCHED','ACCEPTED','TAKEN','DELIVERING','DELIVERED')") int inTransit(long riderId);
 @Select("select coalesce(sum(case size_tier when 'M' then 2 when 'L' then 4 when 'F' then 3 else 1 end),0) from task_order where rider_id=#{riderId} and status in ('DISPATCHED','ACCEPTED','TAKEN','DELIVERING','DELIVERED')") int inTransitScore(long riderId);
 @Select("select max(dispatched_at) from task_order where rider_id=#{riderId}") LocalDateTime lastDispatchAt(long riderId);
 @Select("select count(*) from task_order where rider_id=#{riderId} and cast(dispatched_at as date)=curdate()") int todayDispatchedCount(long riderId);
 @Select("select coalesce(sum(p.weight_kg),0) from task_order t join parcel p on p.id=t.parcel_id where t.rider_id=#{riderId} and t.status in ('DELIVERED','DONE') and cast(t.delivered_at as date)=#{day}") double weightOfDay(@Param("riderId") long r,@Param("day") LocalDate d);
 @Select("select count(*) from task_order t join parcel p on p.id=t.parcel_id where t.rider_id=#{riderId} and t.status in ('DELIVERED','DONE') and cast(t.delivered_at as date)=#{day}") int countOfDay(@Param("riderId") long r,@Param("day") LocalDate d);
}
