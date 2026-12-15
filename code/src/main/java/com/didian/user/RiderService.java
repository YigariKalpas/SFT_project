package com.didian.user;

import com.didian.common.BizException;
import com.didian.common.ErrorCode;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RiderService {

    private final RiderMapper m;
    private final UserMapper users;

    public RiderService(RiderMapper m, UserMapper u) {
        this.m = m;
        this.users = u;
    }

    /** (23) 申请：同一用户重复申请由 insert ignore + 幂等语义兜底（PENDING 期间不重复建档）。 */
    @Transactional
    public Long apply(long userId, String studentNo) {
        RiderProfile p = new RiderProfile();
        p.userId = userId;
        p.studentNo = studentNo;
        m.apply(p);
        return p.id;
    }

    /** (24) 站长单级审核：仅 PENDING 可审；驳回写 reject_reason。 */
    @Transactional
    public void review(long id, boolean ok, String reason) {
        int n = m.review(id, ok ? "ACTIVE" : "REJECTED", reason);
        if (n == 0) throw new BizException(ErrorCode.STATE_NOT_ALLOWED, "状态不允许或已审核");
        // TODO(I-10): 通过后同步 user.role = RIDER 并写 status_flow
    }

    /** (25) 排班（DTO 版本，与接口层字段一致）。 */
    @Transactional
    public Long addShift(ShiftDTO d) {
        Shift s = new Shift();
        s.riderId = d.riderId;
        s.day = d.day;
        s.startTime = d.start;
        s.endTime = d.end;
        m.addShift(s);
        return s.id;
    }
}
