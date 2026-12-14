package com.didian.station;
import org.apache.ibatis.annotations.*; import java.time.*;
@Mapper public interface ParcelMapper {
 @Insert("insert into parcel(waybill_no,station_id,receiver_tail,size_tier,weight_kg,dimension_cm,fragile,protect_level,status) values(#{waybillNo},#{stationId},#{receiverTail},#{sizeTier},#{weightKg},#{dimensionCm},#{fragile},#{protectLevel},'INBOUND')")
 @Options(useGeneratedKeys=true,keyProperty="id") int inbound(Parcel p);
 @Update("update slot set status='OCCUPIED', parcel_id=#{parcelId}, occupied_at=now() where id=#{slotId} and status='FREE'")
 int occupySlot(@Param("slotId") long slotId,@Param("parcelId") long parcelId);
 @Update("update parcel set status='SHELVED', slot_id=#{slotId}, pickup_code_hash=#{hash} where id=#{id} and status='INBOUND'")
 int shelved(@Param("id") long id,@Param("slotId") long slotId,@Param("hash") String hash);
 @Update("update parcel set status='PICKED', picked_at=now() where id=#{id} and status='WAITING'") int picked(long id);
 @Update("update parcel set status='OVERDUE' where status='WAITING' and inbound_at < date_sub(now(), interval 3 day)") int markOverdue();
 @Update("update parcel set status='RETURNED' where id=#{id} and status='OVERDUE'") int returned(long id);
}
