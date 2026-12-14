package com.didian.user;
import com.didian.common.Result; import org.springframework.web.bind.annotation.*; import java.util.Map;
@RestController @RequestMapping("/api") public class RiderController { private final RiderService svc;
 public RiderController(RiderService s){this.svc=s;}
 @PostMapping("/rider/apply") public Result<Long> apply(@RequestBody Map<String,Object> b){ return Result.ok(svc.apply(((Number)b.get("userId")).longValue(),(String)b.get("studentNo"))); }
 @PutMapping("/admin/rider/{id}/review") public Result<Void> review(@PathVariable long id,@RequestBody Map<String,Object> b){ svc.review(id,"APPROVED".equals(b.get("result")),(String)b.getOrDefault("reason",null)); return Result.ok(null); }
 @PostMapping("/shift") public Result<Long> shift(@RequestBody Shift s){ return Result.ok(svc.addShift(s)); }
}
