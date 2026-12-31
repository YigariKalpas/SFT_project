package com.didian.billing;

import org.apache.ibatis.binding.BindingException;
import org.apache.ibatis.reflection.ReflectionException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.NestedExceptionUtils;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.dao.InvalidDataAccessResourceUsageException;
import org.springframework.dao.PermissionDeniedDataAccessException;
import org.springframework.dao.TransientDataAccessResourceException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.TransactionSystemException;
import org.springframework.transaction.CannotCreateTransactionException;
import org.springframework.transaction.support.TransactionTemplate;

import java.sql.SQLException;
import java.sql.SQLInvalidAuthorizationSpecException;
import java.sql.SQLNonTransientConnectionException;
import java.sql.SQLRecoverableException;
import java.sql.SQLTransientConnectionException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;

@Service
public class WorkdayBatchService {
    private static final Logger log = LoggerFactory.getLogger(WorkdayBatchService.class);
    private final WorkdayService workdays;
    private final TransactionTemplate perRider;

    public WorkdayBatchService(WorkdayService workdays, PlatformTransactionManager manager) {
        this.workdays = workdays;
        perRider = new TransactionTemplate(manager);
        perRider.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    }

    public record Failure(long riderId, String reason) {}

    /** 返回需要重试的骑手。未达标属于正常结果，系统故障则记录后向调用方抛出。 */
    public List<Failure> judgeBatch(Collection<Long> riderIds, LocalDate day) {
        Objects.requireNonNull(day, "day");
        var riders = new LinkedHashSet<>(List.copyOf(riderIds));
        var failures = new ArrayList<Failure>();
        for (long riderId : riders) {
            try {
                // 在事务外捕获异常，确保当前骑手已完成提交或回滚。
                perRider.executeWithoutResult(tx -> workdays.judge(riderId, day));
            } catch (RuntimeException ex) {
                Throwable cause = NestedExceptionUtils.getMostSpecificCause(ex);
                String reason = cause.toString();
                if (isSystemFailure(ex)) {
                    log.error("有效日批量核定中止 day={} riderId={}", day, riderId, ex);
                    throw ex;
                }
                log.warn("有效日核定失败 day={} riderId={} reason={}", day, riderId, reason);
                failures.add(new Failure(riderId, reason));
            }
        }
        return List.copyOf(failures);
    }

    private static boolean isSystemFailure(Throwable error) {
        for (Throwable cause = error; cause != null; cause = cause.getCause()) {
            if (cause instanceof CannotCreateTransactionException
                    || cause instanceof TransactionSystemException
                    || cause instanceof DataAccessResourceFailureException
                    || cause instanceof TransientDataAccessResourceException
                    || cause instanceof InvalidDataAccessResourceUsageException
                    || cause instanceof BindingException
                    || cause instanceof ReflectionException
                    || cause instanceof PermissionDeniedDataAccessException
                    || cause instanceof SQLInvalidAuthorizationSpecException
                    || cause instanceof SQLTransientConnectionException
                    || cause instanceof SQLNonTransientConnectionException
                    || cause instanceof SQLRecoverableException
                    || cause instanceof SQLException sql && isConnectionOrPermissionFailure(sql)) {
                return true;
            }
        }
        return false;
    }

    private static boolean isConnectionOrPermissionFailure(SQLException sql) {
        String state = sql.getSQLState();
        if (state == null) return false;
        // MySQL 的 42000 也用于语法错误，仅按明确的权限错误码识别。
        return state.startsWith("08") || state.startsWith("28") || state.equals("42501")
                || state.equals("42000") && switch (sql.getErrorCode()) {
                    case 1044, 1142, 1143, 1227 -> true;
                    default -> false;
                };
    }
}
