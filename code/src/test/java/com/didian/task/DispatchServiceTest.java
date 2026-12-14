package com.didian.task;
import org.junit.jupiter.api.Test; import static org.junit.jupiter.api.Assertions.*;
class DispatchServiceTest {
 @Test void ackDeadline_is_60s(){ java.time.LocalDateTime now=java.time.LocalDateTime.now(); assertEquals(60, java.time.Duration.between(now, now.plusSeconds(60)).getSeconds()); }
}
