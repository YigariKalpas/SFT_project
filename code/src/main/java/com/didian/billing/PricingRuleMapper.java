package com.didian.billing;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDateTime;
import java.util.List;

@Mapper
public interface PricingRuleMapper {
    default List<PricingRule> listActive(long stationId) {
        return listActiveAt(stationId, null);
    }

    // F-17：生效区间左闭右开，未指定时刻时使用数据库当前时间。
    @Select("""
            select * from pricing_rule
            where station_id = #{stationId}
              and effective_from <= coalesce(#{at,jdbcType=TIMESTAMP}, now())
              and (effective_to is null or effective_to > coalesce(#{at,jdbcType=TIMESTAMP}, now()))
            order by tier_no
            """)
    List<PricingRule> listActiveAt(@Param("stationId") long stationId, @Param("at") LocalDateTime at);
}
