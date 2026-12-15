package com.didian.station;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface StationMapper {
    @Select("select * from station order by id")
    List<Station> listAll();

    @Select("select * from station where id=#{id}")
    Station byId(long id);
}
