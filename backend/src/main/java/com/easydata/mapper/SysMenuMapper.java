package com.easydata.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.easydata.entity.SysMenu;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 菜单与按钮权限 Mapper
 *
 * @author wzq
 * @date 2026-12-20
 */
@Mapper
public interface SysMenuMapper extends BaseMapper<SysMenu> {

    /**
     * 查询指定用户已授权的全部启用菜单与按钮（多表关联，XML 实现）
     *
     * @param userId 用户ID
     * @return 菜单与按钮实体列表
     */
    List<SysMenu> selectActiveMenusByUserId(@Param("userId") Long userId);
}
