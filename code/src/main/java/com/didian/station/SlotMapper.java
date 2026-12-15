package com.didian.station;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface SlotMapper {
    @Select("select * from slot where station_id=#{stationId} and status='FREE' order by id")
    List<Slot> listFree(long stationId);

    @Select("select * from slot where station_id=#{stationId} and status='FREE' order by id limit 1")
    Slot findFree(long stationId);

    @Select("select * from slot where id=#{id}")
    Slot byId(long id);

    @Select("select * from slot where station_id=#{stationId} order by shelf_no, layer_no, position_no")
    List<Slot> listByStation(long stationId);
}
