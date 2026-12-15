package com.didian.billing;

import org.apache.ibatis.annotations.*;

import java.util.List;

@Mapper
public interface SettlementMapper {
    @Select("select * from settlement where rider_id=#{riderId} and month=#{month}")
    Settlement byRiderMonth(@Param("riderId") long riderId, @Param("month") String month);

    @Select("select * from settlement where id=#{id}")
    Settlement byId(long id);

    @Select("select * from settlement where rider_id=#{riderId} order by month desc")
    List<Settlement> listByRider(long riderId);

    @Insert("insert ignore into settlement(rider_id,month,valid_days,daily_rate,total_amount,capped,status) "
            + "values(#{riderId},#{month},#{validDays},#{dailyRate},#{totalAmount},#{capped},'PENDING_CONFIRM')")
    int insertIfAbsent(Settlement s);

    @Update("update settlement set status='SETTLED', settled_at=now() "
            + "where id=#{id} and rider_id=#{riderId} and status='PENDING_CONFIRM'")
    int confirm(@Param("id") long id, @Param("riderId") long riderId);
}
