package com.didian.billing;
import org.apache.ibatis.annotations.*; import java.time.*; import java.util.List;
@Mapper public interface WorkdayMapper {
 @Insert("insert ignore into workday(rider_id,day,total_weight_kg,task_count,status) values(#{riderId},#{day},#{totalWeightKg},#{taskCount},'VALID')")
 int insertIfValid(Workday d);
 @Select("select count(*) from workday where rider_id=#{riderId} and day between #{first} and #{last}") int countMonth(@Param("riderId") long r,@Param("first") LocalDate first,@Param("last") LocalDate last);
 @Select("select * from workday where rider_id=#{riderId} and day between #{first} and #{last} order by day") List<Workday> listMonth(@Param("riderId") long r,@Param("first") LocalDate first,@Param("last") LocalDate last);
}
