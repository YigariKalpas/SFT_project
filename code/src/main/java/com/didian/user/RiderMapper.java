package com.didian.user;
import org.apache.ibatis.annotations.*; import java.util.List;
@Mapper public interface RiderMapper {
 @Select("select user_id from rider_profile where id=#{id}") long applicant(long id);
 @Select("select user_id from rider_profile where id=#{id}") Long userIdOf(long id);
 @Select("select id from rider_profile where user_id=#{userId}")
 List<Long> profileIdsByUser(@Param("userId") long userId);
 @Select("select status from rider_profile where id=#{riderId}")
 String profileStatus(@Param("riderId") long riderId);
 @Insert("insert ignore into rider_profile(user_id,student_no,status) values(#{userId},#{studentNo},'PENDING')")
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
