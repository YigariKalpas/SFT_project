package com.didian.notify;

import java.time.LocalDateTime;

public class Message {
    public Long id, userId;
    public String type, content;
    public boolean isRead;
    public LocalDateTime createdAt;
}
