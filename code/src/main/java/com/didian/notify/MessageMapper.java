package com.didian.notify;

import org.apache.ibatis.annotations.*;

import java.util.List;

@Mapper
public interface MessageMapper {
    @Insert("insert into message(user_id,type,content,is_read) values(#{userId},#{type},#{content},#{isRead})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(Message m);

    @Select("select * from message where user_id=#{userId} order by id desc")
    List<Message> listByUser(long userId);

    @Select("select * from message where user_id=#{userId} and is_read=0 order by id desc")
    List<Message> listUnread(long userId);

    @Update("update message set is_read=1 where id=#{id} and user_id=#{userId}")
    int markRead(@Param("id") long id, @Param("userId") long userId);
}
