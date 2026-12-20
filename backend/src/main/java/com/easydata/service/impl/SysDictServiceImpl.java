package com.easydata.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.easydata.common.ResultCode;
import com.easydata.dto.DictItemSaveDTO;
import com.easydata.dto.DictTypeSaveDTO;
import com.easydata.entity.SysDictItem;
import com.easydata.entity.SysDictType;
import com.easydata.exception.BusinessException;
import com.easydata.mapper.SysDictItemMapper;
import com.easydata.mapper.SysDictTypeMapper;
import com.easydata.service.SysAuditLogService;
import com.easydata.service.SysDictService;
import com.easydata.vo.DictItemVO;
import com.easydata.vo.DictTypeVO;
import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.Duration;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 数据字典服务实现类（Caffeine 缓存 + 写操作自动失效）
 *
 * @author wzq
 * @date 2026-12-20
 */
@Service
public class SysDictServiceImpl extends ServiceImpl<SysDictTypeMapper, SysDictType> implements SysDictService {

    private final SysDictItemMapper sysDictItemMapper;
    private final SysAuditLogService sysAuditLogService;

    private final Cache<String, List<DictItemVO>> dictItemsCache = Caffeine.newBuilder()
            .maximumSize(1_000)
            .expireAfterWrite(Duration.ofHours(2))
            .build();

    public SysDictServiceImpl(SysDictItemMapper sysDictItemMapper,
                              SysAuditLogService sysAuditLogService) {
        this.sysDictItemMapper = sysDictItemMapper;
        this.sysAuditLogService = sysAuditLogService;
    }

    @Override
    public List<DictTypeVO> listDictTypes(String keyword) {
        LambdaQueryWrapper<SysDictType> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(keyword)) {
            String kw = keyword.trim();
            wrapper.and(w -> w.like(SysDictType::getName, kw).or().like(SysDictType::getCode, kw));
        }
        wrapper.orderByAsc(SysDictType::getId);
        List<DictTypeVO> result = new ArrayList<>();
        for (SysDictType entity : list(wrapper)) {
            result.add(toTypeVO(entity));
        }
        return result;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public DictTypeVO saveDictType(DictTypeSaveDTO dto) {
        String code = dto.getCode().trim();
        boolean exists = count(new LambdaQueryWrapper<SysDictType>().eq(SysDictType::getCode, code)) > 0;
        if (exists) {
            throw new BusinessException("字典编码已存在：" + code);
        }
        SysDictType entity = new SysDictType();
        entity.setCode(code);
        entity.setName(dto.getName().trim());
        entity.setIsBuiltin(0);
        entity.setStatus(dto.getStatus() == null ? 1 : dto.getStatus());
        entity.setRemark(dto.getRemark());
        save(entity);
        return toTypeVO(entity);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public DictTypeVO updateDictType(Long id, DictTypeSaveDTO dto) {
        SysDictType existing = getById(id);
        if (existing == null) {
            throw new BusinessException(ResultCode.NOT_FOUND.getCode(), "字典类型不存在");
        }
        String oldCode = existing.getCode();
        if (StringUtils.hasText(dto.getCode())) {
            String newCode = dto.getCode().trim();
            if (!oldCode.equals(newCode)) {
                if (Integer.valueOf(1).equals(existing.getIsBuiltin())) {
                    throw new BusinessException("系统内置字典编码已锁定，不可修改");
                }
                boolean dup = count(new LambdaQueryWrapper<SysDictType>()
                        .eq(SysDictType::getCode, newCode)
                        .ne(SysDictType::getId, id)) > 0;
                if (dup) {
                    throw new BusinessException("字典编码已存在：" + newCode);
                }
                existing.setCode(newCode);
                sysDictItemMapper.update(null, new LambdaUpdateWrapper<SysDictItem>()
                        .eq(SysDictItem::getDictCode, oldCode)
                        .set(SysDictItem::getDictCode, newCode));
                dictItemsCache.invalidate(oldCode);
            }
        }
        if (StringUtils.hasText(dto.getName())) {
            existing.setName(dto.getName().trim());
        }
        if (dto.getStatus() != null) {
            existing.setStatus(dto.getStatus());
        }
        if (dto.getRemark() != null) {
            existing.setRemark(dto.getRemark());
        }
        updateById(existing);
        dictItemsCache.invalidate(existing.getCode());
        return toTypeVO(existing);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void removeDictType(Long id) {
        SysDictType existing = getById(id);
        if (existing == null) {
            return;
        }
        if (Integer.valueOf(1).equals(existing.getIsBuiltin())) {
            throw new BusinessException("系统内置字典类型禁止删除");
        }
        sysDictItemMapper.delete(new LambdaQueryWrapper<SysDictItem>()
                .eq(SysDictItem::getDictCode, existing.getCode()));
        removeById(id);
        dictItemsCache.invalidate(existing.getCode());
    }

    @Override
    public List<DictItemVO> listDictItems(String dictCode, String keyword, Integer status) {
        LambdaQueryWrapper<SysDictItem> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(dictCode)) {
            wrapper.eq(SysDictItem::getDictCode, dictCode.trim());
        }
        if (StringUtils.hasText(keyword)) {
            String kw = keyword.trim();
            wrapper.and(w -> w.like(SysDictItem::getLabel, kw).or().like(SysDictItem::getValue, kw));
        }
        if (status != null) {
            wrapper.eq(SysDictItem::getStatus, status);
        }
        wrapper.orderByAsc(SysDictItem::getSortNo).orderByAsc(SysDictItem::getId);
        List<DictItemVO> result = new ArrayList<>();
        for (SysDictItem item : sysDictItemMapper.selectList(wrapper)) {
            result.add(toItemVO(item));
        }
        return result;
    }

    @Override
    public List<DictItemVO> listEnabledItemsByCode(String code) {
        if (!StringUtils.hasText(code)) {
            return new ArrayList<>();
        }
        String key = code.trim();
        return dictItemsCache.get(key, k -> {
            List<SysDictItem> items = sysDictItemMapper.selectList(new LambdaQueryWrapper<SysDictItem>()
                    .eq(SysDictItem::getDictCode, k)
                    .eq(SysDictItem::getStatus, 1)
                    .orderByAsc(SysDictItem::getSortNo)
                    .orderByAsc(SysDictItem::getId));
            List<DictItemVO> list = new ArrayList<>();
            for (SysDictItem item : items) {
                list.add(toItemVO(item));
            }
            return list;
        });
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public DictItemVO saveDictItem(DictItemSaveDTO dto) {
        SysDictItem item = new SysDictItem();
        item.setDictCode(dto.getDictCode().trim());
        item.setLabel(dto.getLabel().trim());
        item.setValue(dto.getValue().trim());
        item.setTone(StringUtils.hasText(dto.getTone()) ? dto.getTone().trim() : "default");
        item.setSortNo(dto.getSort() == null ? 0 : dto.getSort());
        item.setStatus(dto.getStatus() == null ? 1 : dto.getStatus());
        item.setRemark(dto.getRemark());
        sysDictItemMapper.insert(item);
        dictItemsCache.invalidate(item.getDictCode());
        return toItemVO(item);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public DictItemVO updateDictItem(Long id, DictItemSaveDTO dto) {
        SysDictItem existing = sysDictItemMapper.selectById(id);
        if (existing == null) {
            throw new BusinessException(ResultCode.NOT_FOUND.getCode(), "字典项不存在");
        }
        String oldCode = existing.getDictCode();
        if (StringUtils.hasText(dto.getDictCode())) {
            existing.setDictCode(dto.getDictCode().trim());
        }
        if (StringUtils.hasText(dto.getLabel())) {
            existing.setLabel(dto.getLabel().trim());
        }
        if (StringUtils.hasText(dto.getValue())) {
            existing.setValue(dto.getValue().trim());
        }
        if (StringUtils.hasText(dto.getTone())) {
            existing.setTone(dto.getTone().trim());
        }
        if (dto.getSort() != null) {
            existing.setSortNo(dto.getSort());
        }
        if (dto.getStatus() != null) {
            existing.setStatus(dto.getStatus());
        }
        if (dto.getRemark() != null) {
            existing.setRemark(dto.getRemark());
        }
        sysDictItemMapper.updateById(existing);
        dictItemsCache.invalidate(oldCode);
        dictItemsCache.invalidate(existing.getDictCode());
        return toItemVO(existing);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void reorderDictItems(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return;
        }
        Set<String> affectedCodes = new HashSet<>();
        for (int i = 0; i < ids.size(); i++) {
            SysDictItem item = sysDictItemMapper.selectById(ids.get(i));
            if (item != null) {
                item.setSortNo(i + 1);
                sysDictItemMapper.updateById(item);
                affectedCodes.add(item.getDictCode());
            }
        }
        for (String code : affectedCodes) {
            dictItemsCache.invalidate(code);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void removeDictItem(Long id) {
        SysDictItem existing = sysDictItemMapper.selectById(id);
        if (existing == null) {
            return;
        }
        sysDictItemMapper.deleteById(id);
        dictItemsCache.invalidate(existing.getDictCode());
    }

    @Override
    public void refreshCache() {
        dictItemsCache.invalidateAll();
        List<SysDictType> enabledTypes = list(new LambdaQueryWrapper<SysDictType>().eq(SysDictType::getStatus, 1));
        for (SysDictType type : enabledTypes) {
            listEnabledItemsByCode(type.getCode());
        }
        sysAuditLogService.record("DICT", "REFRESH_CACHE", "DICT", "ALL",
                Map.of("cachedTypes", enabledTypes.size()), "SUCCESS", null);
    }

    private DictTypeVO toTypeVO(SysDictType entity) {
        DictTypeVO vo = new DictTypeVO();
        vo.setId(entity.getId());
        vo.setName(entity.getName());
        vo.setCode(entity.getCode());
        vo.setIsBuiltIn(Integer.valueOf(1).equals(entity.getIsBuiltin()));
        vo.setStatus(entity.getStatus());
        vo.setRemark(entity.getRemark());
        return vo;
    }

    private DictItemVO toItemVO(SysDictItem entity) {
        DictItemVO vo = new DictItemVO();
        vo.setId(entity.getId());
        vo.setDictCode(entity.getDictCode());
        vo.setLabel(entity.getLabel());
        vo.setValue(entity.getValue());
        vo.setTone(entity.getTone());
        vo.setSort(entity.getSortNo() == null ? 0 : entity.getSortNo());
        vo.setStatus(entity.getStatus());
        vo.setRemark(entity.getRemark());
        return vo;
    }
}
