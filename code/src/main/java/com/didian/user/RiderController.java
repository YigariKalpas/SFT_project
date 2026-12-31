package com.didian.user;

import com.didian.common.Result;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 勤工助学与排班接口（03 §2.3(23)(24)(25)）：
 * POST /api/rider/apply、PUT /api/admin/rider/{id}/review、POST /api/shift。
 */
@RestController
@RequestMapping("/api")
public class RiderController {

    private final RiderService svc;

    private final CurrentUser current;

    public RiderController(RiderService svc, CurrentUser current) {
        this.current = current;
        this.svc = svc;
    }

    /** (23) 提交勤工助学申请 → { applicationId, status } */
    @PostMapping("/rider/apply")
    public Result<Map<String, Object>> apply(@Valid @RequestBody ApplyDTO b) {
        Long id = svc.apply(current.require("STUDENT"), b.studentNo);
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("applicationId", id);
        m.put("status", "PENDING");
        return Result.ok(m);
    }

    /** (24) 站长单级审核 → { role: RIDER } */
    @PutMapping("/admin/rider/{id}/review")
    public Result<Map<String, Object>> review(@PathVariable long id, @Valid @RequestBody ReviewDTO b) {
        boolean approved = "APPROVED".equals(b.result);
        svc.review(id, approved, b.reason, current.require("STATION", "ADMIN"));
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("role", approved ? "RIDER" : "STUDENT");
        return Result.ok(m);
    }

    /** (25) 排班 → { shiftId } */
    @PostMapping("/shift")
    public Result<Map<String, Object>> shift(@Valid @RequestBody ShiftDTO b) {
        current.require("STATION", "ADMIN");
        Long id = svc.addShift(b);
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("shiftId", id);
        return Result.ok(m);
    }
}
