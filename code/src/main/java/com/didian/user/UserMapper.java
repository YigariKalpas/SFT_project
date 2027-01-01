package com.didian.user;
import org.apache.ibatis.annotations.*;
@Mapper public interface UserMapper {
 @Select("select * from user where username=#{username}") User byName(String username);
 @Select("select * from user where id=#{id}") User byId(long id);
 @Select("select * from user where id=#{id} for update") User lockById(long id);
 @Insert("insert into status_flow(biz_type,biz_id,from_status,to_status,operator) values('USER',#{id},null,'LOGIN_SUCCESS',#{actor})")
 int auditLogin(@Param("id") long id, @Param("actor") String actor);
 @Insert("insert into status_flow(biz_type,biz_id,from_status,to_status,operator) values('USER',#{id},#{before},#{after},#{actor})")
 int auditRole(@Param("id") long id, @Param("before") String before, @Param("after") String after, @Param("actor") String actor);
 @Insert("insert into user(username,password_hash,role,nick_name,phone_masked) values(#{username},#{passwordHash},#{role},#{nickName},#{phoneMasked})")
 @Options(useGeneratedKeys=true,keyProperty="id") int insert(User u);
 @Update("update user set nick_name=#{nickName}, phone_masked=#{phoneMasked} where id=#{id}") int update(User u);
 @Update("update user set role=#{role} where id=#{id}") int role(@Param("id") long id,@Param("role") String role);

 // 空地址簿也需要稳定的加锁对象，只读取所属用户的主键。
 @Select("select id from user where id=#{userId} for update")
 Long lockAddressOwner(@Param("userId") long userId);
}
