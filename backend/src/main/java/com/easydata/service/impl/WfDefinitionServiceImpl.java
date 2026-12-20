package com.easydata.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.easydata.common.ResultCode;
import com.easydata.dto.WfDefinitionCreateDTO;
import com.easydata.dto.WfDraftSaveDTO;
import com.easydata.entity.SysRole;
import com.easydata.entity.SysUser;
import com.easydata.entity.WfDefinition;
import com.easydata.entity.WfVersion;
import com.easydata.exception.BusinessException;
import com.easydata.mapper.SysRoleMapper;
import com.easydata.mapper.SysUserMapper;
import com.easydata.mapper.WfDefinitionMapper;
import com.easydata.mapper.WfVersionMapper;
import com.easydata.security.DataScopeService;
import com.easydata.security.LoginUser;
import com.easydata.security.SecurityUtils;
import com.easydata.service.SysAuditLogService;
import com.easydata.service.WfDefinitionService;
import com.easydata.vo.WfDefinitionVO;
import com.easydata.vo.WfValidateResultVO;
import com.easydata.vo.WfVersionVO;
import com.easydata.workflow.FlowNode;
import com.easydata.workflow.WorkflowTreeUtils;
import com.easydata.workflow.WorkflowValidator;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 审批流定义与不可变版本快照管理服务实现
 *
 * @author wzq
 * @date 2026-12-20
 */
@Service
public class WfDefinitionServiceImpl extends ServiceImpl<WfDefinitionMapper, WfDefinition> implements WfDefinitionService {

    private static final String DEFAULT_STARTER_SCOPE = "{\"scopeType\":\"ALL\",\"deptIds\":[],\"roleIds\":[],\"userIds\":[]}";

    private final WfVersionMapper wfVersionMapper;
    private final SysRoleMapper sysRoleMapper;
    private final SysUserMapper sysUserMapper;
    private final DataScopeService dataScopeService;
    private final WorkflowValidator workflowValidator;
    private final SysAuditLogService sysAuditLogService;
    private final ObjectMapper objectMapper;

    public WfDefinitionServiceImpl(WfVersionMapper wfVersionMapper,
                                   SysRoleMapper sysRoleMapper,
                                   SysUserMapper sysUserMapper,
                                   DataScopeService dataScopeService,
                                   WorkflowValidator workflowValidator,
                                   SysAuditLogService sysAuditLogService,
                                   ObjectMapper objectMapper) {
        this.wfVersionMapper = wfVersionMapper;
        this.sysRoleMapper = sysRoleMapper;
        this.sysUserMapper = sysUserMapper;
        this.dataScopeService = dataScopeService;
        this.workflowValidator = workflowValidator;
        this.sysAuditLogService = sysAuditLogService;
        this.objectMapper = objectMapper;
    }

    @Override
    public IPage<WfDefinitionVO> pageDefinitions(Page<WfDefinition> page, String keyword, String groupName, Integer status) {
        LambdaQueryWrapper<WfDefinition> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(keyword)) {
            wrapper.and(w -> w.like(WfDefinition::getName, keyword.trim())
                    .or().like(WfDefinition::getCode, keyword.trim())
                    .or().like(WfDefinition::getDescription, keyword.trim()));
        }
        if (StringUtils.hasText(groupName)) {
            wrapper.eq(WfDefinition::getGroupName, groupName.trim());
        }
        if (status != null) {
            wrapper.eq(WfDefinition::getStatus, status);
        }
        wrapper.orderByDesc(WfDefinition::getUpdateTime);

        Page<WfDefinition> entityPage = this.page(page, wrapper);
        List<WfDefinition> records = entityPage.getRecords();
        if (records.isEmpty()) {
            return new Page<>(entityPage.getCurrent(), entityPage.getSize(), entityPage.getTotal());
        }

        List<Long> defIds = records.stream().map(WfDefinition::getId).toList();
        List<WfVersion> allVersions = wfVersionMapper.selectList(
                new LambdaQueryWrapper<WfVersion>()
                        .in(WfVersion::getDefinitionId, defIds)
                        .orderByDesc(WfVersion::getVersionNo));
        Map<Long, List<WfVersion>> versionsByDef = allVersions.stream()
                .collect(Collectors.groupingBy(WfVersion::getDefinitionId));

        List<WfDefinitionVO> vos = new ArrayList<>(records.size());
        for (WfDefinition def : records) {
            vos.add(toVO(def, versionsByDef.getOrDefault(def.getId(), Collections.emptyList()), false));
        }

        Page<WfDefinitionVO> result = new Page<>(entityPage.getCurrent(), entityPage.getSize(), entityPage.getTotal());
        result.setRecords(vos);
        return result;
    }

    @Override
    public List<WfDefinitionVO> listAvailableDefinitions() {
        LoginUser loginUser = SecurityUtils.requireLoginUser();
        Set<Long> roleIds = sysRoleMapper.selectActiveRolesByUserId(loginUser.getUserId()).stream()
                .map(SysRole::getId)
                .collect(Collectors.toSet());

        List<WfDefinition> defs = this.list(new LambdaQueryWrapper<WfDefinition>()
                .eq(WfDefinition::getStatus, 1)
                .isNotNull(WfDefinition::getPublishedVersionId)
                .orderByAsc(WfDefinition::getGroupName)
                .orderByAsc(WfDefinition::getId));

        if (defs.isEmpty()) {
            return Collections.emptyList();
        }

        Set<Long> pubVerIds = defs.stream()
                .map(WfDefinition::getPublishedVersionId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        Map<Long, WfVersion> pubVersions = pubVerIds.isEmpty() ? Collections.emptyMap() :
                wfVersionMapper.selectBatchIds(pubVerIds).stream()
                        .collect(Collectors.toMap(WfVersion::getId, v -> v));

        List<WfDefinitionVO> available = new ArrayList<>();
        for (WfDefinition def : defs) {
            if (!isUserInStarterScope(def.getStarterScopeJson(), loginUser.getUserId(),
                    loginUser.getDeptId(), roleIds, loginUser.isSuperAdmin())) {
                continue;
            }
            WfVersion pubVer = pubVersions.get(def.getPublishedVersionId());
            if (pubVer == null) {
                continue;
            }
            WfDefinitionVO vo = toVO(def, List.of(pubVer), false);
            vo.setFormJson(pubVer.getFormJson());
            vo.setBaseConfigJson(pubVer.getBaseConfigJson());
            vo.setAdvancedConfigJson(pubVer.getAdvancedConfigJson());
            available.add(vo);
        }
        return available;
    }

    @Override
    public WfDefinitionVO getDefinitionDetail(Long id) {
        WfDefinition def = requireDefinition(id);
        List<WfVersion> versions = wfVersionMapper.selectList(
                new LambdaQueryWrapper<WfVersion>()
                        .eq(WfVersion::getDefinitionId, id)
                        .orderByDesc(WfVersion::getVersionNo));
        return toVO(def, versions, true);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public WfDefinitionVO createDefinition(WfDefinitionCreateDTO dto) {
        String code = dto.getCode().trim();
        long exists = this.count(new LambdaQueryWrapper<WfDefinition>().eq(WfDefinition::getCode, code));
        if (exists > 0) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "流程编码已存在：" + code);
        }

        WfDefinition def = new WfDefinition();
        def.setCode(code);
        def.setName(dto.getName().trim());
        def.setGroupName(StringUtils.hasText(dto.getGroupName()) ? dto.getGroupName().trim() : "数据中心提数");
        def.setIcon(StringUtils.hasText(dto.getIcon()) ? dto.getIcon().trim() : "Database");
        def.setDescription(dto.getDescription());
        def.setStarterScopeJson(toJsonStringOrDefault(dto.getStarterScope(), DEFAULT_STARTER_SCOPE));
        def.setAdminUserIds(toJsonStringOrDefault(dto.getAdminUserIds(), "[]"));
        def.setStatus(1);
        this.save(def);

        WfVersion v1 = new WfVersion();
        v1.setDefinitionId(def.getId());
        v1.setVersionNo(1);
        v1.setBaseConfigJson(toJsonStringOrDefault(dto.getBaseConfig(), "{}"));
        v1.setFormJson(toJsonStringOrDefault(dto.getFormJson(), "[]"));
        v1.setFlowJson(toJsonStringOrDefault(dto.getFlowJson(), WorkflowTreeUtils.defaultFlowJson()));
        v1.setAdvancedConfigJson(toJsonStringOrDefault(dto.getAdvancedConfig(), "{}"));
        v1.setStatus(0);
        wfVersionMapper.insert(v1);

        sysAuditLogService.record("workflow", "CREATE_DEF", "wf_definition", String.valueOf(def.getId()),
                "新建流程定义：" + def.getName() + " (" + def.getCode() + ")", "SUCCESS", null);

        return toVO(def, List.of(v1), true);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public WfDefinitionVO saveDraft(Long id, WfDraftSaveDTO dto) {
        WfDefinition def = requireDefinition(id);
        if (StringUtils.hasText(dto.getName())) {
            def.setName(dto.getName().trim());
        }
        if (StringUtils.hasText(dto.getGroupName())) {
            def.setGroupName(dto.getGroupName().trim());
        }
        if (StringUtils.hasText(dto.getIcon())) {
            def.setIcon(dto.getIcon().trim());
        }
        if (dto.getDescription() != null) {
            def.setDescription(dto.getDescription());
        }
        if (dto.getStarterScope() != null && !dto.getStarterScope().isNull()) {
            def.setStarterScopeJson(toJsonStringOrDefault(dto.getStarterScope(), DEFAULT_STARTER_SCOPE));
        }
        if (dto.getAdminUserIds() != null && !dto.getAdminUserIds().isNull()) {
            def.setAdminUserIds(toJsonStringOrDefault(dto.getAdminUserIds(), "[]"));
        }
        this.updateById(def);

        WfVersion latest = findLatestVersion(id);
        WfVersion draft;
        if (latest != null && Integer.valueOf(0).equals(latest.getStatus())) {
            draft = latest;
            if (dto.getBaseConfig() != null && !dto.getBaseConfig().isNull()) {
                draft.setBaseConfigJson(toJsonStringOrDefault(dto.getBaseConfig(), "{}"));
            }
            if (dto.getFormJson() != null && !dto.getFormJson().isNull()) {
                draft.setFormJson(toJsonStringOrDefault(dto.getFormJson(), "[]"));
            }
            if (dto.getFlowJson() != null && !dto.getFlowJson().isNull()) {
                draft.setFlowJson(toJsonStringOrDefault(dto.getFlowJson(), WorkflowTreeUtils.defaultFlowJson()));
            }
            if (dto.getAdvancedConfig() != null && !dto.getAdvancedConfig().isNull()) {
                draft.setAdvancedConfigJson(toJsonStringOrDefault(dto.getAdvancedConfig(), "{}"));
            }
            wfVersionMapper.updateById(draft);
        } else {
            // 已发布版本不可变：派生新草稿版本号 + 1
            int nextNo = latest == null ? 1 : latest.getVersionNo() + 1;
            draft = new WfVersion();
            draft.setDefinitionId(id);
            draft.setVersionNo(nextNo);
            draft.setBaseConfigJson(dto.getBaseConfig() != null && !dto.getBaseConfig().isNull()
                    ? toJsonStringOrDefault(dto.getBaseConfig(), "{}")
                    : (latest != null ? latest.getBaseConfigJson() : "{}"));
            draft.setFormJson(dto.getFormJson() != null && !dto.getFormJson().isNull()
                    ? toJsonStringOrDefault(dto.getFormJson(), "[]")
                    : (latest != null ? latest.getFormJson() : "[]"));
            draft.setFlowJson(dto.getFlowJson() != null && !dto.getFlowJson().isNull()
                    ? toJsonStringOrDefault(dto.getFlowJson(), WorkflowTreeUtils.defaultFlowJson())
                    : (latest != null ? latest.getFlowJson() : WorkflowTreeUtils.defaultFlowJson()));
            draft.setAdvancedConfigJson(dto.getAdvancedConfig() != null && !dto.getAdvancedConfig().isNull()
                    ? toJsonStringOrDefault(dto.getAdvancedConfig(), "{}")
                    : (latest != null ? latest.getAdvancedConfigJson() : "{}"));
            draft.setStatus(0);
            wfVersionMapper.insert(draft);
        }

        List<WfVersion> versions = wfVersionMapper.selectList(
                new LambdaQueryWrapper<WfVersion>()
                        .eq(WfVersion::getDefinitionId, id)
                        .orderByDesc(WfVersion::getVersionNo));
        return toVO(def, versions, true);
    }

    @Override
    public WfValidateResultVO validateDefinition(Long id) {
        requireDefinition(id);
        WfVersion target = findLatestVersion(id);
        if (target == null || !StringUtils.hasText(target.getFlowJson())) {
            return WfValidateResultVO.of(List.of(new WfValidateResultVO.ValidationError("root", "流程尚未配置节点树")));
        }
        FlowNode root;
        try {
            root = WorkflowTreeUtils.parse(target.getFlowJson(), objectMapper);
        } catch (BusinessException e) {
            return WfValidateResultVO.of(List.of(new WfValidateResultVO.ValidationError("root", e.getMessage())));
        }
        return workflowValidator.validate(root);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public WfVersionVO publishDefinition(Long id) {
        WfDefinition def = requireDefinition(id);
        WfVersion latest = findLatestVersion(id);
        if (latest == null) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "当前流程无任何可发布的版本草稿");
        }
        FlowNode root = WorkflowTreeUtils.parse(latest.getFlowJson(), objectMapper);
        WfValidateResultVO validation = workflowValidator.validate(root);
        if (!validation.isValid()) {
            String summary = validation.getErrors().stream()
                    .limit(3)
                    .map(WfValidateResultVO.ValidationError::getMessage)
                    .collect(Collectors.joining("；"));
            throw new BusinessException(ResultCode.PARAM_ERROR, "发布前静态校验未通过：" + summary);
        }

        // 若最新版本本身已经是已发布版本，则直接幂等返回
        if (Integer.valueOf(1).equals(latest.getStatus())) {
            return toVersionVO(latest, resolveUserNames(Set.of(latest.getPublisherId() == null ? 0L : latest.getPublisherId())));
        }

        // 将旧已发布版本归档为历史版本(status=2)，不改动任何在途工单绑定的 version_id
        wfVersionMapper.update(null, new LambdaUpdateWrapper<WfVersion>()
                .eq(WfVersion::getDefinitionId, id)
                .eq(WfVersion::getStatus, 1)
                .set(WfVersion::getStatus, 2));

        Long publisherId = SecurityUtils.getCurrentUserId();
        latest.setStatus(1);
        latest.setPublishTime(LocalDateTime.now());
        latest.setPublisherId(publisherId);
        wfVersionMapper.updateById(latest);

        def.setPublishedVersionId(latest.getId());
        this.updateById(def);

        sysAuditLogService.record("workflow", "PUBLISH_DEF", "wf_definition", String.valueOf(id),
                "发布流程【" + def.getName() + "】版本 v" + latest.getVersionNo(), "SUCCESS", null);

        return toVersionVO(latest, resolveUserNames(Set.of(publisherId)));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public WfDefinitionVO copyDefinition(Long id) {
        WfDefinition src = requireDefinition(id);
        WfVersion srcVer = findLatestVersion(id);

        String newCode = src.getCode() + "_copy_" + (System.currentTimeMillis() % 100000);
        if (newCode.length() > 64) {
            newCode = newCode.substring(0, 64);
        }

        WfDefinition copy = new WfDefinition();
        copy.setCode(newCode);
        copy.setName(src.getName() + " (副本)");
        copy.setGroupName(src.getGroupName());
        copy.setIcon(src.getIcon());
        copy.setDescription(src.getDescription());
        copy.setStarterScopeJson(src.getStarterScopeJson());
        copy.setAdminUserIds(src.getAdminUserIds());
        copy.setStatus(1);
        this.save(copy);

        WfVersion v1 = new WfVersion();
        v1.setDefinitionId(copy.getId());
        v1.setVersionNo(1);
        v1.setBaseConfigJson(srcVer != null ? srcVer.getBaseConfigJson() : "{}");
        v1.setFormJson(srcVer != null ? srcVer.getFormJson() : "[]");
        v1.setFlowJson(srcVer != null ? srcVer.getFlowJson() : WorkflowTreeUtils.defaultFlowJson());
        v1.setAdvancedConfigJson(srcVer != null ? srcVer.getAdvancedConfigJson() : "{}");
        v1.setStatus(0);
        wfVersionMapper.insert(v1);

        return toVO(copy, List.of(v1), true);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateStatus(Long id, Integer status) {
        WfDefinition def = requireDefinition(id);
        def.setStatus(status);
        this.updateById(def);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void removeDefinition(Long id) {
        requireDefinition(id);
        this.removeById(id);
    }

    @Override
    public List<WfVersionVO> listVersions(Long id) {
        requireDefinition(id);
        List<WfVersion> versions = wfVersionMapper.selectList(
                new LambdaQueryWrapper<WfVersion>()
                        .eq(WfVersion::getDefinitionId, id)
                        .orderByDesc(WfVersion::getVersionNo));
        Set<Long> pubIds = versions.stream()
                .map(WfVersion::getPublisherId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        Map<Long, String> userNames = resolveUserNames(pubIds);
        return versions.stream().map(v -> toVersionVO(v, userNames)).toList();
    }

    @Override
    @SuppressWarnings("unchecked")
    public boolean isUserInStarterScope(String starterScopeJson, Long userId, Long deptId, Set<Long> roleIds, boolean superAdmin) {
        if (superAdmin) {
            return true;
        }
        if (!StringUtils.hasText(starterScopeJson)) {
            return true;
        }
        try {
            Map<String, Object> scope = objectMapper.readValue(starterScopeJson, Map.class);
            String scopeType = scope.get("scopeType") == null ? "ALL" : String.valueOf(scope.get("scopeType")).trim().toUpperCase();
            if ("ALL".equals(scopeType)) {
                return true;
            }
            if ("USERS".equals(scopeType)) {
                List<Long> userIds = FlowNode.extractLongList(scope.get("userIds"));
                if (userIds.isEmpty()) {
                    userIds = FlowNode.extractLongList(scope.get("scopeIds"));
                }
                return userId != null && userIds.contains(userId);
            }
            if ("ROLE".equals(scopeType)) {
                List<Long> allowedRoles = FlowNode.extractLongList(scope.get("roleIds"));
                if (allowedRoles.isEmpty()) {
                    allowedRoles = FlowNode.extractLongList(scope.get("scopeIds"));
                }
                if (roleIds == null || roleIds.isEmpty()) {
                    return false;
                }
                for (Long r : allowedRoles) {
                    if (roleIds.contains(r)) {
                        return true;
                    }
                }
                return false;
            }
            if ("DEPT".equals(scopeType)) {
                List<Long> allowedDepts = FlowNode.extractLongList(scope.get("deptIds"));
                if (allowedDepts.isEmpty()) {
                    allowedDepts = FlowNode.extractLongList(scope.get("scopeIds"));
                }
                if (deptId == null || allowedDepts.isEmpty()) {
                    return false;
                }
                boolean includeSub = Boolean.TRUE.equals(scope.get("includeSubDept"));
                if (!includeSub) {
                    return allowedDepts.contains(deptId);
                }
                Set<Long> expanded = new HashSet<>();
                for (Long d : allowedDepts) {
                    expanded.addAll(dataScopeService.resolveDeptAndDescendantIds(d));
                }
                return expanded.contains(deptId);
            }
            return false;
        } catch (Exception e) {
            return false;
        }
    }

    private WfDefinition requireDefinition(Long id) {
        WfDefinition def = this.getById(id);
        if (def == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "流程定义不存在：" + id);
        }
        return def;
    }

    private WfVersion findLatestVersion(Long definitionId) {
        return wfVersionMapper.selectOne(new LambdaQueryWrapper<WfVersion>()
                .eq(WfVersion::getDefinitionId, definitionId)
                .orderByDesc(WfVersion::getVersionNo)
                .last("LIMIT 1"));
    }

    private String toJsonStringOrDefault(JsonNode node, String defaultJson) {
        if (node == null || node.isNull()) {
            return defaultJson;
        }
        if (node.isTextual()) {
            String text = node.asText();
            return StringUtils.hasText(text) ? text : defaultJson;
        }
        try {
            return objectMapper.writeValueAsString(node);
        } catch (Exception e) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "JSON 序列化失败：" + e.getMessage());
        }
    }

    private WfDefinitionVO toVO(WfDefinition def, List<WfVersion> versions, boolean includeJson) {
        WfDefinitionVO vo = new WfDefinitionVO();
        vo.setId(def.getId());
        vo.setCode(def.getCode());
        vo.setName(def.getName());
        vo.setGroupName(def.getGroupName());
        vo.setIcon(def.getIcon());
        vo.setDescription(def.getDescription());
        vo.setStarterScopeJson(def.getStarterScopeJson());
        vo.setAdminUserIds(def.getAdminUserIds());
        vo.setPublishedVersionId(def.getPublishedVersionId());
        vo.setStatus(def.getStatus());
        vo.setCreateTime(def.getCreateTime());
        vo.setUpdateTime(def.getUpdateTime());

        WfVersion latest = versions.isEmpty() ? null : versions.get(0);
        WfVersion published = versions.stream()
                .filter(v -> Objects.equals(v.getId(), def.getPublishedVersionId()))
                .findFirst()
                .orElse(null);

        if (published != null) {
            vo.setPublishedVersionNo(published.getVersionNo());
        }
        if (latest != null) {
            vo.setLatestVersionNo(latest.getVersionNo());
            if (Integer.valueOf(0).equals(latest.getStatus())) {
                vo.setDraftVersionId(latest.getId());
                vo.setHasUnpublishedChanges(true);
            } else {
                vo.setHasUnpublishedChanges(false);
            }
            if (includeJson) {
                vo.setBaseConfigJson(latest.getBaseConfigJson());
                vo.setFormJson(latest.getFormJson());
                vo.setFlowJson(latest.getFlowJson());
                vo.setAdvancedConfigJson(latest.getAdvancedConfigJson());
            }
        } else {
            vo.setHasUnpublishedChanges(false);
        }
        return vo;
    }

    private WfVersionVO toVersionVO(WfVersion v, Map<Long, String> userNames) {
        WfVersionVO vo = new WfVersionVO();
        vo.setId(v.getId());
        vo.setDefinitionId(v.getDefinitionId());
        vo.setVersionNo(v.getVersionNo());
        vo.setBaseConfigJson(v.getBaseConfigJson());
        vo.setFormJson(v.getFormJson());
        vo.setFlowJson(v.getFlowJson());
        vo.setAdvancedConfigJson(v.getAdvancedConfigJson());
        vo.setStatus(v.getStatus());
        vo.setPublishTime(v.getPublishTime());
        vo.setPublisherId(v.getPublisherId());
        if (v.getPublisherId() != null) {
            vo.setPublisherName(userNames.getOrDefault(v.getPublisherId(), "用户#" + v.getPublisherId()));
        }
        vo.setCreateTime(v.getCreateTime());
        return vo;
    }

    private Map<Long, String> resolveUserNames(Set<Long> userIds) {
        if (userIds == null || userIds.isEmpty()) {
            return Collections.emptyMap();
        }
        List<Long> validIds = userIds.stream().filter(id -> id != null && id > 0).toList();
        if (validIds.isEmpty()) {
            return Collections.emptyMap();
        }
        Map<Long, String> map = new HashMap<>();
        for (SysUser u : sysUserMapper.selectBatchIds(validIds)) {
            map.put(u.getId(), StringUtils.hasText(u.getRealName()) ? u.getRealName() : u.getUsername());
        }
        return map;
    }
}
