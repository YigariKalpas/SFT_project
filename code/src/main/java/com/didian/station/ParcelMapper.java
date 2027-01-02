package com.didian.station;
import org.apache.ibatis.annotations.*; import java.time.*;
@Mapper public interface ParcelMapper {
 @Insert("insert into parcel(waybill_no,station_id,receiver_tail,size_tier,weight_kg,dimension_cm,fragile,protect_level,status) values(#{waybillNo},#{stationId},#{receiverTail},#{sizeTier},#{weightKg},#{dimensionCm},#{fragile},#{protectLevel},'INBOUND')")
 @Options(useGeneratedKeys=true,keyProperty="id") int inbound(Parcel p);
 @Update("update slot set status='OCCUPIED', parcel_id=#{parcelId}, occupied_at=now() where id=#{slotId} and status='FREE'")
 int occupySlot(@Param("slotId") long slotId,@Param("parcelId") long parcelId);
 @Update("update parcel set status='SHELVED', slot_id=#{slotId}, pickup_code_hash=#{hash} where id=#{id} and status='INBOUND'")
 int shelved(@Param("id") long id,@Param("slotId") long slotId,@Param("hash") String hash);
 @Select("select * from parcel where waybill_no=#{waybillNo}") Parcel byWaybillNo(String waybillNo);
 @Select("select * from parcel where station_id=#{stationId} and pickup_code_hash=#{hash} and status in ('SHELVED','WAITING') order by id limit 1")
 Parcel findPickableByCodeHash(@Param("stationId") long stationId, @Param("hash") String hash);
 @Select("select * from parcel where station_id=#{stationId} and waybill_no like concat('%', #{waybillTail}) and receiver_tail=#{phoneTail} order by id limit 1")
 Parcel findByTails(@Param("stationId") long stationId, @Param("waybillTail") String waybillTail, @Param("phoneTail") String phoneTail);
 @Update("update parcel set status='PICKED', picked_at=now() where id=#{id} and status=#{status} and status in ('SHELVED','WAITING')")
 int pickup(@Param("id") long id, @Param("status") String status);
 @Update("update slot set status='CLEANING', parcel_id=null where id=#{slotId} and parcel_id=#{parcelId} and status='OCCUPIED'")
 int releaseSlot(@Param("slotId") long slotId, @Param("parcelId") long parcelId);
 @Update("update parcel set status='OVERDUE' where status='WAITING' and inbound_at < date_sub(now(), interval 3 day)") int markOverdue();
 @Update("update parcel set status='RETURNED' where id=#{id} and status='OVERDUE'") int returned(long id);
}
