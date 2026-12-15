package com.didian.billing;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface PricingRuleMapper {
    @Select("select * from pricing_rule where station_id=#{stationId} and (effective_to is null or effective_to >= now()) order by tier_no")
    List<PricingRule> listActive(long stationId);
}
