package com.didian.notify;

import com.didian.common.PageResult;
import org.springframework.stereotype.Service;

import java.util.List;

/** 站内信服务（notify 模块）：send 独立事务（骨架同步写入），失败只记日志不影响主流程（03 §2.3(二)）。 */
@Service
public class MessageService {

    private final MessageMapper m;

    public MessageService(MessageMapper m) {
        this.m = m;
    }

    public void send(long userId, String type, String content) {
        Message msg = new Message();
        msg.userId = userId;
        msg.type = type;
        msg.content = content;
        msg.isRead = false;
        m.insert(msg);
    }

    public PageResult<Message> list(long userId, boolean unreadOnly) {
        List<Message> list = unreadOnly ? m.listUnread(userId) : m.listByUser(userId);
        return PageResult.of(list.size(), list);
    }

    public boolean markRead(long id, long userId) {
        return m.markRead(id, userId) > 0;
    }
}
