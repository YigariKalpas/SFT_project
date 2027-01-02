package com.didian.common;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * 越权/拒绝对审计的最小公共实现（I-04 公共审计落地前的统一写入口）。
 * 使用 REQUIRES_NEW 独立事务，确保业务事务因 1002/2002 回滚后审计仍然保留。
 */
@Service
public class AuditService {

    private final JdbcTemplate jdbc;

    public AuditService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void denied(String bizType, long bizId, long operatorId, String reason) {
        jdbc.update("insert into status_flow(biz_type,biz_id,from_status,to_status,operator,reason) "
                        + "values(?, ?, null, 'DENIED', ?, ?)",
                bizType, bizId, Long.toString(operatorId), reason);
    }

    /** 成功状态迁移流水：加入调用方事务，业务回滚时流水一并回滚（I-24 最小核销实现使用）。 */
    @Transactional(propagation = Propagation.REQUIRED)
    public void flow(String bizType, long bizId, String fromStatus, String toStatus, long operatorId, String reason) {
        jdbc.update("insert into status_flow(biz_type,biz_id,from_status,to_status,operator,reason) "
                        + "values(?, ?, ?, ?, ?, ?)",
                bizType, bizId, fromStatus, toStatus, Long.toString(operatorId), reason);
    }
}
