package com.didian.billing;
import com.didian.task.TaskMapper; import org.springframework.beans.factory.annotation.Value; import org.springframework.stereotype.Service; import org.springframework.transaction.annotation.Transactional; import java.time.LocalDate;
@Service public class WorkdayService {
 private final WorkdayMapper wm; private final TaskMapper tm;
 @Value("${didian.effective-day.min-weight-kg:20}") double minKg = 20;
 @Value("${didian.effective-day.min-count:10}") int minCount = 10;
 public WorkdayService(WorkdayMapper w,TaskMapper t){ this.wm=w; this.tm=t; }
 /** 仅判定，不落库：满足 ≥20kg 或 ≥10 件才算有效日 */
 public boolean qualify(double weight, int count){ return weight>=minKg || count>=minCount; }
 @Transactional public boolean judge(long riderId, LocalDate day){
  double w=tm.weightOfDay(riderId,day); int c=tm.countOfDay(riderId,day);
  if(!qualify(w,c)) return false;                 // 未达标不保留记录
  Workday d=new Workday(); d.riderId=riderId; d.day=day; d.totalWeightKg=java.math.BigDecimal.valueOf(w); d.taskCount=c;
  wm.insertIfValid(d); return true;
 }
}
