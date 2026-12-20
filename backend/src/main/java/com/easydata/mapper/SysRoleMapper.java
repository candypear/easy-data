package com.easydata.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.easydata.entity.SysRole;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 系统角色 Mapper
 *
 * @author wzq
 * @date 2026-12-20
 */
@Mapper
public interface SysRoleMapper extends BaseMapper<SysRole> {

    /**
     * 查询指定用户拥有的全部启用角色（多表关联，XML 实现）
     *
     * @param userId 用户ID
     * @return 角色列表
     */
    List<SysRole> selectActiveRolesByUserId(@Param("userId") Long userId);
}
