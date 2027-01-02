package com.didian.user;

import com.didian.common.BizException;
import com.didian.common.ErrorCode;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RiderService {

    private final RiderMapper m;
    private final RoleService roles;
    private final UserMapper users;

    public RiderService(RiderMapper m, RoleService roles, UserMapper users) {
        this.m = m;
        this.roles = roles;
        this.users = users;
    }

    /** (23) 按申请人串行处理待审申请的查询和创建。 */
    @Transactional
    public Long apply(long userId, String studentNo) {
        // 即使尚无申请记录，同一用户的并发请求也会争用同一行锁。
        User applicant = users.lockById(userId);
        if (applicant == null || !"STUDENT".equals(applicant.role)) {
            throw new BizException(ErrorCode.NO_PERMISSION, "仅学生可提交勤工助学申请");
        }
        Long pending = m.pendingApplicationId(userId);
        if (pending != null) return pending;

        // approved_at 由审核更新写入，驳回时同样记录实际审核时间。
        if (m.countRecentRejections(userId, null) > 0) {
            throw new BizException(ErrorCode.STATE_NOT_ALLOWED, "驳回后 30 天内不得再次申请");
        }

        RiderProfile p = new RiderProfile();
        p.userId = userId;
        p.studentNo = studentNo;
        m.apply(p);
        return p.id;
    }

    /** (24) 站长单级审核：仅 PENDING 可审；驳回写 reject_reason。 */
    @Transactional
    public void review(long id, boolean ok, String reason, long actor) {
        if (!ok && (reason == null || reason.isBlank())) {
            throw new BizException(ErrorCode.BAD_PARAM, "驳回申请时必须填写理由");
        }
        int n = m.review(id, ok ? "ACTIVE" : "REJECTED", reason);
        if (n == 0) throw new BizException(ErrorCode.STATE_NOT_ALLOWED, "状态不允许或已审核");
        if (ok) roles.change(m.applicant(id), "RIDER", actor);
    }

    /** (25) 排班（DTO 版本，与接口层字段一致）。 */
    @Transactional
    public Long addShift(ShiftDTO d) {
        if (!d.start.isBefore(d.end)) {
            throw new BizException(ErrorCode.BAD_PARAM, "排班开始时间必须早于结束时间");
        }
        String status = m.profileStatus(d.riderId);
        if (status == null) {
            throw new BizException(ErrorCode.BAD_PARAM, "骑手档案不存在");
        }
        if (!"ACTIVE".equals(status)) {
            throw new BizException(ErrorCode.BAD_PARAM, "只能为已审核且启用的骑手排班");
        }

        Shift s = new Shift();
        s.riderId = d.riderId;
        s.day = d.day;
        s.startTime = d.start;
        s.endTime = d.end;
        m.addShift(s);
        return s.id;
    }
}
