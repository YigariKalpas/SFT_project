package com.didian.billing;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class WorkdayServiceTest {
    private final WorkdayService svc = new WorkdayService(null, null);

    @Test void exactly_20kg_qualifies() { assertTrue(svc.qualify(20.0, 0)); }

    @Test void nineteen_point_nine_kg_and_9_count_does_not() { assertFalse(svc.qualify(19.9, 9)); }

    @Test void or_rule_10_count_qualifies() { assertTrue(svc.qualify(5.0, 10)); }

    @Test void below_both_does_not() { assertFalse(svc.qualify(19.99, 9)); }
}