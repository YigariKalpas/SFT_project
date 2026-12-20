package com.didian.task;
public class TaskOrder { public Long id, studentId, riderId, stationId, batchId, parcelId; public String building, room, sizeTier, status;
 public java.math.BigDecimal price; public int version, reassignCount; public java.time.LocalDateTime ackDeadline, createdAt;
 public java.time.LocalDateTime dispatchedAt, acceptedAt, deliveredAt, confirmedAt; }
