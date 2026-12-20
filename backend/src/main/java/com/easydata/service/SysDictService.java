package com.easydata.service;

import com.baomidou.mybatisplus.spring.service.IService;
import com.easydata.dto.DictItemSaveDTO;
import com.easydata.dto.DictTypeSaveDTO;
import com.easydata.entity.SysDictType;
import com.easydata.vo.DictItemVO;
import com.easydata.vo.DictTypeVO;

import java.util.List;

/**
 * 数据字典服务接口（含 Caffeine 本地缓存管理）
 *
 * @author wzq
 * @date 2026-12-20
 */
public interface SysDictService extends IService<SysDictType> {

    /**
     * 查询字典类型列表
     *
     * @param keyword 关键词，可为空
     * @return 字典类型视图列表
     */
    List<DictTypeVO> listDictTypes(String keyword);

    /**
     * 新增字典类型
     *
     * @param dto 新增入参
     * @return 字典类型视图
     */
    DictTypeVO saveDictType(DictTypeSaveDTO dto);

    /**
     * 编辑字典类型（内置字典锁定编码）
     *
     * @param id  字典类型ID
     * @param dto 编辑入参
     * @return 字典类型视图
     */
    DictTypeVO updateDictType(Long id, DictTypeSaveDTO dto);

    /**
     * 删除字典类型（内置字典禁删）
     *
     * @param id 字典类型ID
     */
    void removeDictType(Long id);

    /**
     * 管理端查询字典项明细
     *
     * @param dictCode 字典编码，可为空
     * @param keyword  关键词，可为空
     * @param status   状态，可为空
     * @return 字典项列表
     */
    List<DictItemVO> listDictItems(String dictCode, String keyword, Integer status);

    /**
     * 按字典编码查询启用字典项（走 Caffeine 缓存）
     *
     * @param code 字典编码
     * @return 启用字典项列表
     */
    List<DictItemVO> listEnabledItemsByCode(String code);

    /**
     * 新增字典项
     *
     * @param dto 新增入参
     * @return 字典项视图
     */
    DictItemVO saveDictItem(DictItemSaveDTO dto);

    /**
     * 编辑字典项
     *
     * @param id  字典项ID
     * @param dto 编辑入参
     * @return 字典项视图
     */
    DictItemVO updateDictItem(Long id, DictItemSaveDTO dto);

    /**
     * 拖拽重排字典项顺序
     *
     * @param ids 按目标顺序排列的字典项ID列表
     */
    void reorderDictItems(List<Long> ids);

    /**
     * 删除字典项
     *
     * @param id 字典项ID
     */
    void removeDictItem(Long id);

    /**
     * 刷新全量字典 Caffeine 缓存
     */
    void refreshCache();
}
