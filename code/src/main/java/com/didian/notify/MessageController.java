package com.didian.notify;

import com.didian.common.PageResult;
import com.didian.common.Result;
import org.springframework.web.bind.annotation.*;

/** 站内信接口（03 §2.3(22)）：GET /api/messages?unread=true；骨架 userId 暂由查询参数传入。 */
@RestController
@RequestMapping("/api")
public class MessageController {

    private final MessageService svc;

    public MessageController(MessageService svc) {
        this.svc = svc;
    }

    @GetMapping("/messages")
    public Result<PageResult<Message>> list(@RequestParam(required = false) Long userId,
                                            @RequestParam(required = false, defaultValue = "false") boolean unread) {
        return Result.ok(svc.list(userId == null ? 0L : userId, unread));
    }

    @PostMapping("/messages/{id}/read")
    public Result<Boolean> read(@PathVariable long id, @RequestParam(required = false) Long userId) {
        return Result.ok(svc.markRead(id, userId == null ? 0L : userId));
    }
}
