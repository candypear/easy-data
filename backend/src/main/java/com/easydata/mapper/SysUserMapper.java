package com.easydata.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.easydata.entity.SysUser;
import org.apache.ibatis.annotations.Mapper;

/**
 * 系统用户 Mapper
 *
 * @author wzq
 * @date 2026-12-20
 */
@Mapper
public interface SysUserMapper extends BaseMapper<SysUser> {
}
