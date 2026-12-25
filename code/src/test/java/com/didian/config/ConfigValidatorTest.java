package com.didian.config;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ConfigValidatorTest {

    private static ConfigValidator valid() {
        return new ConfigValidator(15, 60, 2, 6, 20, 10,
                new BigDecimal("100.00"), 15, 6, 5, 10, 3, 7);
    }

    @Test
    void acceptsDefaultConfiguration() {
        assertDoesNotThrow(ConfigValidatorTest::valid);
    }

    @Test
    void acceptsAlternativeValidConfiguration() {
        assertDoesNotThrow(() -> new ConfigValidator(10, 30, 0, 4, 15, 8,
                new BigDecimal("80.00"), 20, 4, 3, 5, 2, 5));
    }

    @Test
    void rejectsInvalidDispatchValues() {
        assertThrows(IllegalArgumentException.class,
                () -> new ConfigValidator(0, 60, 2, 6, 20, 10,
                        new BigDecimal("100.00"), 15, 6, 5, 10, 3, 7));
        assertThrows(IllegalArgumentException.class,
                () -> new ConfigValidator(15, 0, 2, 6, 20, 10,
                        new BigDecimal("100.00"), 15, 6, 5, 10, 3, 7));
        assertThrows(IllegalArgumentException.class,
                () -> new ConfigValidator(15, 60, -1, 6, 20, 10,
                        new BigDecimal("100.00"), 15, 6, 5, 10, 3, 7));
        assertThrows(IllegalArgumentException.class,
                () -> new ConfigValidator(15, 60, 2, 0, 20, 10,
                        new BigDecimal("100.00"), 15, 6, 5, 10, 3, 7));
    }

    @Test
    void rejectsInvalidBusinessValues() {
        assertThrows(IllegalArgumentException.class,
                () -> new ConfigValidator(15, 60, 2, 6, 0, 10,
                        new BigDecimal("100.00"), 15, 6, 5, 10, 3, 7));
        assertThrows(IllegalArgumentException.class,
                () -> new ConfigValidator(15, 60, 2, 6, 20, 0,
                        new BigDecimal("100.00"), 15, 6, 5, 10, 3, 7));
        assertThrows(IllegalArgumentException.class,
                () -> new ConfigValidator(15, 60, 2, 6, 20, 10,
                        BigDecimal.ZERO, 15, 6, 5, 10, 3, 7));
        assertThrows(IllegalArgumentException.class,
                () -> new ConfigValidator(15, 60, 2, 6, 20, 10,
                        new BigDecimal("100.00"), 0, 6, 5, 10, 3, 7));
    }

    @Test
    void rejectsInvalidPickupAndOverdueValues() {
        assertThrows(IllegalArgumentException.class,
                () -> new ConfigValidator(15, 60, 2, 6, 20, 10,
                        new BigDecimal("100.00"), 15, 0, 5, 10, 3, 7));
        assertThrows(IllegalArgumentException.class,
                () -> new ConfigValidator(15, 60, 2, 6, 20, 10,
                        new BigDecimal("100.00"), 15, 6, 0, 10, 3, 7));
        assertThrows(IllegalArgumentException.class,
                () -> new ConfigValidator(15, 60, 2, 6, 20, 10,
                        new BigDecimal("100.00"), 15, 6, 5, 0, 3, 7));
        assertThrows(IllegalArgumentException.class,
                () -> new ConfigValidator(15, 60, 2, 6, 20, 10,
                        new BigDecimal("100.00"), 15, 6, 5, 10, 0, 7));
        assertThrows(IllegalArgumentException.class,
                () -> new ConfigValidator(15, 60, 2, 6, 20, 10,
                        new BigDecimal("100.00"), 15, 6, 5, 10, 3, 2));
    }
}
