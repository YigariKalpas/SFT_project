package com.didian.billing;

import org.apache.ibatis.annotations.*;

import java.time.LocalDate;
import java.util.List;

@Mapper
public interface SettlementMapper {
    @Select("select count(*) from workday where rider_id=#{riderId} and status='VALID' "
            + "and day between #{first} and #{last}")
    int countValidDays(@Param("riderId") long riderId, @Param("first") LocalDate first,
                       @Param("last") LocalDate last);

    @Select("select * from settlement where rider_id=#{riderId} and month=#{month}")
    Settlement byRiderMonth(@Param("riderId") long riderId, @Param("month") String month);

    // 并发插入时读取唯一键竞争的获胜行，避免 MySQL 可重复读沿用插入前的快照。
    @Select("select * from settlement where rider_id=#{riderId} and month=#{month} for update")
    Settlement currentMonth(@Param("riderId") long riderId, @Param("month") String month);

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

    @Insert("insert into status_flow(biz_type,biz_id,from_status,to_status,operator) "
            + "values('SETTLEMENT',#{id},'PENDING_CONFIRM','SETTLED',#{actor})")
    int auditConfirmation(@Param("id") long id, @Param("actor") String actor);
}
