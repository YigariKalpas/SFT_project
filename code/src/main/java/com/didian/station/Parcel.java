package com.didian.station;
public class Parcel { public Long id, stationId, slotId; public String waybillNo, receiverTail, sizeTier, status;
 public java.math.BigDecimal weightKg; public String dimensionCm; public boolean fragile; public int protectLevel;
 public String pickupCodeHash; public java.time.LocalDateTime inboundAt, pickedAt; }
