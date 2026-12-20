package com.easydata.service;

import com.baomidou.mybatisplus.spring.service.IService;
import com.easydata.dto.DeptSaveDTO;
import com.easydata.entity.SysDept;
import com.easydata.vo.DeptVO;
import com.easydata.vo.QuickSearchVO;

import java.util.List;

/**
 * 科室/组织架构服务接口
 *
 * @author wzq
 * @date 2026-12-20
 */
public interface SysDeptService extends IService<SysDept> {

    /**
     * 获取全量科室列表（含负责人姓名与下级递归成员数）
     *
     * @return 科室视图列表
     */
    List<DeptVO> listAllDepts();

    /**
     * Ctrl+K 快捷检索科室
     *
     * @param keyword 关键词
     * @return 匹配结果列表
     */
    List<QuickSearchVO> quickSearch(String keyword);

    /**
     * 新增科室并计算祖级路径
     *
     * @param dto 新增入参
     * @return 新增后的科室视图
     */
    DeptVO saveDept(DeptSaveDTO dto);

    /**
     * 编辑科室（含上级迁移与祖级路径级联更新）
     *
     * @param id  科室ID
     * @param dto 编辑入参
     * @return 更新后的科室视图
     */
    DeptVO updateDept(Long id, DeptSaveDTO dto);

    /**
     * 删除科室（存在子科室或人员时阻断）
     *
     * @param id 科室ID
     */
    void removeDept(Long id);
}
