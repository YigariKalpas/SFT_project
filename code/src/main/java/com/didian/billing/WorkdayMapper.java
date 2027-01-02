package com.didian.billing;
import org.apache.ibatis.annotations.*; import java.time.*; import java.util.List;
@Mapper public interface WorkdayMapper {
 @Insert("insert ignore into workday(rider_id,day,total_weight_kg,task_count,status) values(#{riderId},#{day},#{totalWeightKg},#{taskCount},'VALID')")
 int insertIfValid(Workday d);
 @Select("select count(*) from workday where rider_id=#{riderId} and date_format(day,'%Y-%m')=#{month}") int countMonth(@Param("riderId") long r,@Param("month") String m);
 @Select("select * from workday where rider_id=#{riderId} and date_format(day,'%Y-%m')=#{month}") List<Workday> listMonth(@Param("riderId") long r,@Param("month") String m);
}
