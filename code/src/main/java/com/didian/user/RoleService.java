package com.didian.user;

import com.didian.common.BizException;
import com.didian.common.ErrorCode;
import com.didian.task.TaskMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RoleService {
    private final UserMapper users;
    private final RiderMapper riders;
    private final TaskMapper tasks;

    public RoleService(UserMapper users, RiderMapper riders, TaskMapper tasks) {
        this.users = users;
        this.riders = riders;
        this.tasks = tasks;
    }

    @Transactional
    public void change(long id, String role, long actor) {
        User user = users.lockById(id);
        if (user == null) throw new BizException(ErrorCode.BAD_PARAM, "用户不存在");
        if ("RIDER".equals(role) && !"STUDENT".equals(user.role)) {
            throw new BizException(ErrorCode.STATE_NOT_ALLOWED, "申请人已不是学生");
        }
        if (role.equals(user.role)) return;
        if ("RIDER".equals(user.role) && "STUDENT".equals(role)) {
            for (long profileId : riders.profileIdsByUser(id)) {
                if (tasks.inTransit(profileId) > 0) {
                    throw new BizException(ErrorCode.STATE_NOT_ALLOWED, "请先完成或改派在途任务");
                }
            }
        }
        users.role(id, role);
        users.auditRole(id, user.role, role, Long.toString(actor));
    }
}
