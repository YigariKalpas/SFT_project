package com.didian.task;
import com.didian.common.Result; import org.springframework.web.bind.annotation.*; import java.util.*;
@RestController @RequestMapping("/api/task") public class TaskController {
 private final DispatchService d; public TaskController(DispatchService d){this.d=d;}
 @PostMapping("/{id}/ack") public Result<Boolean> ack(@PathVariable long id,@RequestParam long riderId){ return Result.ok(d.ack(id,riderId)); }
 @PostMapping("/{id}/reject") public Result<Void> reject(@PathVariable long id){ d.reject(id); return Result.ok(null); }
 @PostMapping("/batch/run") public Result<Object> run(@RequestParam long stationId){ return Result.ok(d.run(stationId, java.time.LocalDateTime.now().withSecond(0).withNano(0))); }
}
