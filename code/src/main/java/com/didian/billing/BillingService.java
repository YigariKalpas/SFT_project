package com.didian.billing;

import com.didian.common.BizException;
import com.didian.common.ErrorCode;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;

/**
 * 计费服务（五档价，3/5/6/8/10 元）：条件 = 件型 × 距离 × 是否易损（无楼层因子）。
 * 规则从 pricing_rule 读取（站内有效档位），按 tier_no 升序取第一个命中档位。
 */
@Service
public class BillingService {
    private static final List<BigDecimal> ALLOWED_PRICES = List.of(
            BigDecimal.valueOf(3), BigDecimal.valueOf(5), BigDecimal.valueOf(6),
            BigDecimal.valueOf(8), BigDecimal.TEN);

    private final PricingRuleMapper rules;

    public BillingService(PricingRuleMapper rules) {
        this.rules = rules;
    }

    public QuoteVO quote(QuoteDTO d) {
        List<PricingRule> list = rules.listActive(d.stationId);
        boolean fragile = Boolean.TRUE.equals(d.fragile) || "F".equals(d.sizeTier);
        PricingRule hit = null;
        for (PricingRule r : list) {
            boolean sizeOk = r.condSize != null && r.condSize.replace(" ", "").contains(d.sizeTier);
            boolean distOk = "ANY".equals(r.condDistance) || d.distanceTier.equals(r.condDistance);
            boolean fragOk = !r.condFragile || fragile;
            if (sizeOk && distOk && fragOk) {
                if (hit == null || r.tierNo < hit.tierNo) hit = r;
            }
        }
        if (hit == null) {
            throw new BizException(ErrorCode.BAD_PARAM, "未匹配到计费档位，请检查件型/距离/易损条件");
        }
        if (!isAllowedPrice(hit.tierPrice)) {
            throw new BizException(ErrorCode.BAD_PARAM, "计价规则配置错误，价格须为 3、5、6、8 或 10 元");
        }
        QuoteVO v = new QuoteVO();
        v.tierNo = hit.tierNo;
        v.price = hit.tierPrice;
        return v;
    }

    private static boolean isAllowedPrice(BigDecimal price) {
        return price != null && ALLOWED_PRICES.stream().anyMatch(p -> p.compareTo(price) == 0);
    }
}
