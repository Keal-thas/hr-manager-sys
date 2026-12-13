package com.hrmanager.user.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.hrmanager.user.entity.SysUser;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface SysUserMapper extends BaseMapper<SysUser> {

    /** 账号仍启用且会话版本没变时返回 1. 每个登录请求查一次. */
    @Select("SELECT COUNT(*) FROM sys_user WHERE id = #{id} AND status = 'ACTIVE' AND session_version = #{version}")
    int countValidSession(@Param("id") Long id, @Param("version") int version);

    /** 让该用户已登录的会话全部失效. */
    @Update("UPDATE sys_user SET session_version = session_version + 1, updated_at = NOW() WHERE id = #{id}")
    void revokeSessions(@Param("id") Long id);
}
