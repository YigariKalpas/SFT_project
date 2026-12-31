package com.didian.user;

import java.time.Clock;
import java.util.HashMap;
import java.util.Map;

/** TC-U-04 单实例计数。按数据库主键隔离，避免用户名大小写绕过锁定。 */
final class LoginAttempts {
    private record State(int failures, long until) {}
    private final Map<Long, State> states = new HashMap<>();
    private final Clock clock;

    LoginAttempts() { this(Clock.systemUTC()); }
    LoginAttempts(Clock clock) { this.clock = clock; }

    synchronized void check(long id) {
        State state = states.get(id);
        if (state == null || state.until == 0) return;
        long remaining = state.until - clock.millis();
        if (remaining > 0) throw new Locked((remaining + 999) / 1000);
        states.remove(id);
    }

    synchronized void record(long id, boolean success) {
        check(id);
        if (success) {
            states.remove(id);
            return;
        }
        int failures = states.getOrDefault(id, new State(0, 0)).failures + 1;
        if (failures >= 5) {
            states.put(id, new State(5, clock.millis() + 600_000));
            throw new Locked(600);
        }
        states.put(id, new State(failures, 0));
    }

    static final class Locked extends RuntimeException {
        final long seconds;
        Locked(long seconds) { this.seconds = seconds; }
    }
}
