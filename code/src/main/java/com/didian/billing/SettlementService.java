package com.didian.billing;
import org.springframework.beans.factory.annotation.Value; import org.springframework.stereotype.Service; import org.springframework.transaction.annotation.Transactional; import java.math.BigDecimal;
@Service public class SettlementService { private final WorkdayMapper wm;
 @Value("${didian.pay.daily-rate:100.00}") BigDecimal daily; @Value("${didian.pay.monthly-max-days:15}") int maxDays;
 public SettlementService(WorkdayMapper w){ this.wm=w; }
 @Transactional public Settlement generate(long riderId,String month){
  int days=Math.min(wm.countMonth(riderId,month), maxDays);
  Settlement s=new Settlement(); s.riderId=riderId; s.month=month; s.validDays=days; s.dailyRate=daily;
  s.totalAmount=daily.multiply(BigDecimal.valueOf(days)); s.capped=wm.countMonth(riderId,month)>=maxDays; s.status="PENDING_CONFIRM"; return s;
 }
}
