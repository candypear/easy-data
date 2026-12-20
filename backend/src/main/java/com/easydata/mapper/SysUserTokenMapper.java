package com.easydata.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.easydata.entity.SysUserToken;
import org.apache.ibatis.annotations.Mapper;

/**
 * 用户 Refresh Token 会话 Mapper
 *
 * @author wzq
 * @date 2026-12-20
 */
@Mapper
public interface SysUserTokenMapper extends BaseMapper<SysUserToken> {
}
