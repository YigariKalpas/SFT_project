package com.didian.user;

import org.apache.ibatis.annotations.*;

import java.util.List;

@Mapper
public interface AddressMapper {
    @Select("select id, user_id, is_default from address where id=#{id} for update")
    Address lockById(long id);

    @Select("select * from address where user_id=#{userId} order by is_default desc, id asc")
    List<Address> listByUser(long userId);

    @Insert("insert into address(user_id,building,room,is_default,note) values(#{userId},#{building},#{room},#{isDefault},#{note})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(Address a);

    @Update("update address set building=#{building}, room=#{room}, is_default=#{isDefault}, note=#{note} where id=#{id} and user_id=#{userId}")
    int update(Address a);

    @Delete("delete from address where id=#{id} and user_id=#{userId}")
    int delete(@Param("id") long id, @Param("userId") long userId);

    @Update("update address set is_default=0 where user_id=#{userId} and is_default=1")
    int clearDefault(long userId);
}
