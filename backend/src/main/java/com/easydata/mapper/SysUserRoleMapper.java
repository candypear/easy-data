package com.easydata.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.easydata.entity.SysUserRole;
import org.apache.ibatis.annotations.Mapper;

/**
 * 用户角色关联 Mapper
 *
 * @author wzq
 * @date 2026-12-20
 */
@Mapper
public interface SysUserRoleMapper extends BaseMapper<SysUserRole> {
}
