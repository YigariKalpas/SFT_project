package com.didian.user;
import org.apache.ibatis.annotations.*; import java.util.List;
import java.time.LocalDateTime;
@Mapper public interface RiderMapper {
 @Select("select user_id from rider_profile where id=#{id}") long applicant(long id);
 @Select("select user_id from rider_profile where id=#{id}") Long userIdOf(long id);
 @Select("select id from rider_profile where user_id=#{userId}")
 List<Long> profileIdsByUser(@Param("userId") long userId);
 @Select("select status from rider_profile where id=#{riderId}")
 String profileStatus(@Param("riderId") long riderId);
 @Select("select id from rider_profile where user_id=#{userId} and status='PENDING' order by id limit 1")
 Long pendingApplicationId(@Param("userId") long userId);
 // approved_at 即审核时间：通过/驳回均写审核时刻，用于 30 天冷却边界（CN-054）。
 @Select("""
         select count(*) from rider_profile
         where user_id=#{userId} and status='REJECTED'
           and approved_at > timestampadd(day, -30, coalesce(#{at,jdbcType=TIMESTAMP}, current_timestamp))
         """)
 int countRecentRejections(@Param("userId") long userId, @Param("at") LocalDateTime at);
 @Insert("insert into rider_profile(user_id,student_no,status) values(#{userId},#{studentNo},'PENDING')")
 @Options(useGeneratedKeys=true,keyProperty="id") int apply(RiderProfile p);
 @Update("update rider_profile set status=#{status}, reject_reason=#{reason}, approved_at=now() where id=#{id} and status='PENDING'")
 int review(@Param("id") long id,@Param("status") String status,@Param("reason") String reason);
 @Insert("insert into shift(rider_id,day,start_time,end_time) values(#{riderId},#{day},#{startTime},#{endTime})")
 @Options(useGeneratedKeys=true,keyProperty="id") int addShift(Shift s);
 @Select("select r.* from rider_profile r join user u on u.id=r.user_id join shift s on s.rider_id=r.id where s.day=curdate() and r.status='ACTIVE' and u.station_id=#{stationId}")
 List<RiderProfile> availableToday(@Param("stationId") long stationId);
 @Select("select id from rider_profile where status='ACTIVE'")
 List<Long> activeIds();
}
