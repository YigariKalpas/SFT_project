package com.didian.user;
import com.didian.common.BizException; import org.springframework.stereotype.Service; import org.springframework.transaction.annotation.Transactional;
@Service public class RiderService { private final RiderMapper m; private final UserMapper users;
 public RiderService(RiderMapper m,UserMapper u){this.m=m;this.users=u;}
 @Transactional public Long apply(long userId,String studentNo){ RiderProfile p=new RiderProfile(); p.userId=userId; p.studentNo=studentNo; m.apply(p); return p.id; }
 @Transactional public void review(long id,boolean ok,String reason){ int n=m.review(id, ok?"ACTIVE":"REJECTED", reason); if(n==0) throw new BizException(2002,"状态不允许或已审核"); }
 @Transactional public Long addShift(Shift s){ m.addShift(s); return s.id; }
}
