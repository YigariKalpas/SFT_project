package com.didian.billing;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface PricingRuleMapper {
    // 仅排除未来生效的规则，起止时刻相等时的行为暂沿用原查询。
    @Select("""
            select * from pricing_rule
            where station_id = #{stationId}
              and effective_from <= now()
              and (effective_to is null or effective_to >= now())
            order by tier_no
            """)
    List<PricingRule> listActive(long stationId);
}
