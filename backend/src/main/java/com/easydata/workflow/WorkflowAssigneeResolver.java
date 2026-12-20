package com.easydata.workflow;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.easydata.common.ResultCode;
import com.easydata.entity.DsDatasource;
import com.easydata.entity.SysDept;
import com.easydata.entity.SysRole;
import com.easydata.entity.SysUser;
import com.easydata.entity.SysUserRole;
import com.easydata.entity.WfVersion;
import com.easydata.exception.BusinessException;
import com.easydata.mapper.DsDatasourceMapper;
import com.easydata.mapper.SysDeptMapper;
import com.easydata.mapper.SysRoleMapper;
import com.easydata.mapper.SysUserMapper;
import com.easydata.mapper.SysUserRoleMapper;
import com.easydata.security.DataScopeService;
import com.easydata.vo.WfPreviewNodeVO;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 审批流候选人与执行人解析器（支持自选范围校验、角色/科室/主管/数据源负责人解析）
 *
 * @author wzq
 * @date 2026-12-20
 */
@Component
public class WorkflowAssigneeResolver {

    private final SysUserMapper sysUserMapper;
    private final SysUserRoleMapper sysUserRoleMapper;
    private final SysRoleMapper sysRoleMapper;
    private final SysDeptMapper sysDeptMapper;
    private final DsDatasourceMapper dsDatasourceMapper;
    private final DataScopeService dataScopeService;
    private final ObjectMapper objectMapper;

    public WorkflowAssigneeResolver(SysUserMapper sysUserMapper,
                                    SysUserRoleMapper sysUserRoleMapper,
                                    SysRoleMapper sysRoleMapper,
                                    SysDeptMapper sysDeptMapper,
                                    DsDatasourceMapper dsDatasourceMapper,
                                    DataScopeService dataScopeService,
                                    ObjectMapper objectMapper) {
        this.sysUserMapper = sysUserMapper;
        this.sysUserRoleMapper = sysUserRoleMapper;
        this.sysRoleMapper = sysRoleMapper;
        this.sysDeptMapper = sysDeptMapper;
        this.dsDatasourceMapper = dsDatasourceMapper;
        this.dataScopeService = dataScopeService;
        this.objectMapper = objectMapper;
    }

    /**
     * 解析 candidateScope 下的所有启用状态候选用户
     */
    public List<SysUser> resolveCandidates(Map<String, Object> scope) {
        if (scope == null || scope.isEmpty()) {
            return Collections.emptyList();
        }
        String scopeType = scope.get("scopeType") == null ? "ALL"
                : String.valueOf(scope.get("scopeType")).trim().toUpperCase();
        return switch (scopeType) {
            case "ALL" -> sysUserMapper.selectList(new LambdaQueryWrapper<SysUser>()
                    .eq(SysUser::getStatus, 1)
                    .orderByAsc(SysUser::getId));
            case "USERS" -> loadActiveUsersByIds(FlowNode.extractLongList(scope.get("userIds")));
            case "ROLE" -> loadActiveUsersByRoleIds(FlowNode.extractLongList(scope.get("roleIds")));
            case "DEPT" -> {
                List<Long> deptIds = FlowNode.extractLongList(scope.get("deptIds"));
                boolean includeSub = Boolean.TRUE.equals(scope.get("includeSubDept"));
                yield loadActiveUsersByDeptIds(deptIds, includeSub);
            }
            default -> Collections.emptyList();
        };
    }

    /**
     * 校验提交时传入的 selectedAssignees 对命中路径上所有 INITIATOR_SELECT 节点是否合法
     */
    public void validateInitiatorSelections(WfVersion version,
                                            Map<String, Object> formValues,
                                            Map<String, List<Long>> selectedAssignees) {
        FlowNode root = WorkflowTreeUtils.parse(version.getFlowJson(), objectMapper);
        List<FlowNode> path = WorkflowTreeUtils.simulatePath(root, formValues);
        Map<String, List<Long>> safeSelected = selectedAssignees != null ? selectedAssignees : Collections.emptyMap();

        for (FlowNode node : path) {
            boolean isApproverSelect = FlowNode.TYPE_APPROVER.equalsIgnoreCase(node.getNodeType())
                    && "INITIATOR_SELECT".equalsIgnoreCase(node.configString("assigneeType", ""));
            boolean isExportSelect = FlowNode.TYPE_EXPORT.equalsIgnoreCase(node.getNodeType())
                    && "INITIATOR_SELECT".equalsIgnoreCase(node.configString("dispatchMode", ""));
            if (!isApproverSelect && !isExportSelect) {
                continue;
            }

            String nodeName = StringUtils.hasText(node.getNodeName()) ? node.getNodeName() : node.getNodeId();
            boolean required = node.configBoolean("selectRequired", true);
            String selectMode = node.configString("selectMode", "SINGLE").toUpperCase();
            List<Long> chosen = safeSelected.getOrDefault(node.getNodeId(), Collections.emptyList()).stream()
                    .filter(Objects::nonNull)
                    .distinct()
                    .toList();

            if (chosen.isEmpty()) {
                if (required) {
                    throw new BusinessException(ResultCode.PARAM_ERROR,
                            "请为节点【" + nodeName + "】指定处理人");
                }
                continue;
            }
            if ("SINGLE".equals(selectMode) && chosen.size() > 1) {
                throw new BusinessException(ResultCode.PARAM_ERROR,
                        "节点【" + nodeName + "】仅允许单选 1 名处理人");
            }

            List<SysUser> allowedCandidates = resolveCandidates(node.configMap("candidateScope"));
            Set<Long> allowedIds = allowedCandidates.stream().map(SysUser::getId).collect(Collectors.toSet());
            for (Long uid : chosen) {
                if (!allowedIds.contains(uid)) {
                    throw new BusinessException(ResultCode.PARAM_ERROR,
                            "节点【" + nodeName + "】所选人员（ID=" + uid + "）不在允许的候选范围或已停用");
                }
            }
        }
    }

    /**
     * 解析 APPROVER 节点最终执行人ID列表（去重保序，仅保留启用状态用户）
     */
    public List<Long> resolveApproverIds(FlowNode node,
                                         Long starterId,
                                         Long starterDeptId,
                                         Map<String, Object> formValues,
                                         Map<String, List<Long>> selectedAssignees) {
        String type = node.configString("assigneeType", "").toUpperCase();
        List<Long> rawIds = switch (type) {
            case "USERS" -> node.configLongList("userIds");
            case "ROLE" -> extractIds(loadActiveUsersByRoleIds(node.configLongList("roleIds")));
            case "DEPT" -> extractIds(loadActiveUsersByDeptIds(node.configLongList("deptIds"),
                    node.configBoolean("includeSubDept", false)));
            case "DEPT_LEADER", "DIRECT_LEADER" -> resolveDeptLeaderIds(starterDeptId, starterId);
            case "DATASOURCE_OWNER" -> resolveDatasourceOwnerIds(formValues);
            case "INITIATOR_SELECT" -> selectedAssignees != null
                    ? selectedAssignees.getOrDefault(node.getNodeId(), Collections.emptyList())
                    : Collections.emptyList();
            default -> Collections.emptyList();
        };
        return filterActiveUserIds(rawIds);
    }

    /**
     * 解析非 CLAIM_POOL 模式的 EXPORT 节点执行人ID列表
     */
    public List<Long> resolveExportAssigneeIds(FlowNode node,
                                               Map<String, Object> formValues,
                                               Map<String, List<Long>> selectedAssignees) {
        String mode = node.configString("dispatchMode", "").toUpperCase();
        List<Long> rawIds = switch (mode) {
            case "ASSIGNED" -> node.configLongList("userIds");
            case "DATASOURCE_OWNER" -> resolveDatasourceOwnerIds(formValues);
            case "INITIATOR_SELECT" -> selectedAssignees != null
                    ? selectedAssignees.getOrDefault(node.getNodeId(), Collections.emptyList())
                    : Collections.emptyList();
            default -> Collections.emptyList();
        };
        return filterActiveUserIds(rawIds);
    }

    /**
     * 解析 CC 节点抄送用户ID列表
     */
    public List<Long> resolveCcUserIds(FlowNode node, Long starterId, Long starterDeptId) {
        String ccType = node.configString("ccType", "USERS").toUpperCase();
        List<Long> rawIds = switch (ccType) {
            case "USERS" -> node.configLongList("userIds");
            case "ROLE" -> extractIds(loadActiveUsersByRoleIds(node.configLongList("roleIds")));
            case "DEPT" -> extractIds(loadActiveUsersByDeptIds(node.configLongList("deptIds"),
                    node.configBoolean("includeSubDept", false)));
            case "STARTER" -> starterId != null ? List.of(starterId) : Collections.emptyList();
            case "DEPT_LEADER" -> resolveDeptLeaderIds(starterDeptId, starterId);
            default -> Collections.emptyList();
        };
        return filterActiveUserIds(rawIds);
    }

    /**
     * 过滤并返回启用状态的用户ID集合（去重保序）
     */
    public List<Long> filterActiveUserIds(Collection<Long> rawIds) {
        if (rawIds == null || rawIds.isEmpty()) {
            return Collections.emptyList();
        }
        Set<Long> uniqueIds = new LinkedHashSet<>();
        for (Long id : rawIds) {
            if (id != null && id > 0) {
                uniqueIds.add(id);
            }
        }
        if (uniqueIds.isEmpty()) {
            return Collections.emptyList();
        }
        List<SysUser> activeUsers = sysUserMapper.selectList(new LambdaQueryWrapper<SysUser>()
                .in(SysUser::getId, uniqueIds)
                .eq(SysUser::getStatus, 1));
        Set<Long> activeSet = activeUsers.stream().map(SysUser::getId).collect(Collectors.toSet());
        List<Long> ordered = new ArrayList<>();
        for (Long id : uniqueIds) {
            if (activeSet.contains(id)) {
                ordered.add(id);
            }
        }
        return ordered;
    }

    /**
     * 根据角色ID列表查询所有启用用户ID（用于认领池通知）
     */
    public List<Long> findActiveUserIdsByRoleIds(Collection<Long> roleIds) {
        return extractIds(loadActiveUsersByRoleIds(roleIds));
    }

    /**
     * 构建路径节点预览视图
     */
    public List<WfPreviewNodeVO> buildPreviewNodes(List<FlowNode> path,
                                                   Long starterId,
                                                   Long starterDeptId,
                                                   Map<String, Object> formValues) {
        Map<Long, String> deptNameMap = sysDeptMapper.selectList(null).stream()
                .collect(Collectors.toMap(SysDept::getId, SysDept::getName, (a, b) -> a));

        List<WfPreviewNodeVO> result = new ArrayList<>(path.size());
        for (FlowNode node : path) {
            WfPreviewNodeVO vo = new WfPreviewNodeVO();
            vo.setNodeId(node.getNodeId());
            vo.setNodeType(node.getNodeType());
            vo.setNodeName(node.getNodeName());

            String type = node.getNodeType() == null ? "" : node.getNodeType().toUpperCase();
            switch (type) {
                case FlowNode.TYPE_START -> {
                    vo.setResolvedUsers(toBriefList(loadActiveUsersByIds(
                            starterId != null ? List.of(starterId) : Collections.emptyList()), deptNameMap));
                    vo.setSummary("发起申请");
                }
                case FlowNode.TYPE_APPROVER -> {
                    String assigneeType = node.configString("assigneeType", "").toUpperCase();
                    vo.setAssigneeType(assigneeType);
                    vo.setMultiMode(node.configString("multiMode", "OR").toUpperCase());
                    vo.setEmptyPolicy(node.configString("emptyPolicy", "BLOCK").toUpperCase());
                    if ("INITIATOR_SELECT".equals(assigneeType)) {
                        vo.setInitiatorSelect(true);
                        vo.setSelectMode(node.configString("selectMode", "SINGLE").toUpperCase());
                        vo.setSelectRequired(node.configBoolean("selectRequired", true));
                        List<SysUser> candidates = resolveCandidates(node.configMap("candidateScope"));
                        vo.setCandidates(toBriefList(candidates, deptNameMap));
                        vo.setSummary("发起人自选（" + ("MULTIPLE".equals(vo.getSelectMode()) ? "多选" : "单选") + "）");
                    } else {
                        List<Long> ids = resolveApproverIds(node, starterId, starterDeptId, formValues, Collections.emptyMap());
                        List<SysUser> users = loadActiveUsersByIds(ids);
                        vo.setResolvedUsers(toBriefList(users, deptNameMap));
                        vo.setSummary(users.isEmpty()
                                ? "未匹配人员（兜底：" + vo.getEmptyPolicy() + "）"
                                : users.stream().map(this::displayName).collect(Collectors.joining("、")));
                    }
                }
                case FlowNode.TYPE_EXPORT -> {
                    String dispatchMode = node.configString("dispatchMode", "CLAIM_POOL").toUpperCase();
                    vo.setDispatchMode(dispatchMode);
                    vo.setReleaseTiming(node.configString("releaseTiming", "ON_NODE_COMPLETE").toUpperCase());
                    vo.setEmptyPolicy(node.configString("emptyPolicy", "TRANSFER_ADMIN").toUpperCase());
                    if ("CLAIM_POOL".equals(dispatchMode)) {
                        List<Long> roleIds = node.configLongList("roleIds");
                        List<String> roleNames = loadRoleNames(roleIds);
                        vo.setCandidateRoleNames(roleNames);
                        vo.setResolvedUsers(toBriefList(loadActiveUsersByRoleIds(roleIds), deptNameMap));
                        vo.setSummary("认领池：" + (roleNames.isEmpty() ? "未指定角色" : String.join("、", roleNames)));
                    } else if ("INITIATOR_SELECT".equals(dispatchMode)) {
                        vo.setInitiatorSelect(true);
                        vo.setSelectMode(node.configString("selectMode", "SINGLE").toUpperCase());
                        vo.setSelectRequired(node.configBoolean("selectRequired", true));
                        vo.setCandidates(toBriefList(resolveCandidates(node.configMap("candidateScope")), deptNameMap));
                        vo.setSummary("发起人自选导出执行人");
                    } else {
                        List<Long> ids = resolveExportAssigneeIds(node, formValues, Collections.emptyMap());
                        List<SysUser> users = loadActiveUsersByIds(ids);
                        vo.setResolvedUsers(toBriefList(users, deptNameMap));
                        vo.setSummary(users.isEmpty()
                                ? "待兜底指派导出人"
                                : users.stream().map(this::displayName).collect(Collectors.joining("、")));
                    }
                }
                case FlowNode.TYPE_CC -> {
                    List<Long> ccIds = resolveCcUserIds(node, starterId, starterDeptId);
                    List<SysUser> users = loadActiveUsersByIds(ccIds);
                    vo.setResolvedUsers(toBriefList(users, deptNameMap));
                    vo.setSummary("抄送：" + (users.isEmpty() ? "无" : users.stream().map(this::displayName).collect(Collectors.joining("、"))));
                }
                default -> {
                }
            }
            result.add(vo);
        }
        return result;
    }

    private List<Long> resolveDeptLeaderIds(Long deptId, Long starterId) {
        if (deptId == null) {
            return Collections.emptyList();
        }
        SysDept dept = sysDeptMapper.selectById(deptId);
        if (dept == null) {
            return Collections.emptyList();
        }
        if (dept.getLeaderId() != null && !Objects.equals(dept.getLeaderId(), starterId)) {
            return List.of(dept.getLeaderId());
        }
        // 若发起人本人即本科室负责人，向上寻找父科室负责人
        if (dept.getParentId() != null && dept.getParentId() > 0) {
            SysDept parent = sysDeptMapper.selectById(dept.getParentId());
            if (parent != null && parent.getLeaderId() != null) {
                return List.of(parent.getLeaderId());
            }
        }
        return dept.getLeaderId() != null ? List.of(dept.getLeaderId()) : Collections.emptyList();
    }

    private List<Long> resolveDatasourceOwnerIds(Map<String, Object> formValues) {
        if (formValues == null) {
            return Collections.emptyList();
        }
        Object dsObj = formValues.get("datasourceId");
        if (dsObj == null) {
            return Collections.emptyList();
        }
        Long dsId;
        try {
            dsId = dsObj instanceof Number n ? n.longValue() : Long.parseLong(String.valueOf(dsObj).trim());
        } catch (NumberFormatException e) {
            return Collections.emptyList();
        }
        DsDatasource ds = dsDatasourceMapper.selectById(dsId);
        if (ds != null && ds.getOwnerUserId() != null) {
            return List.of(ds.getOwnerUserId());
        }
        return Collections.emptyList();
    }

    private List<SysUser> loadActiveUsersByIds(Collection<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return Collections.emptyList();
        }
        List<Long> valid = ids.stream().filter(id -> id != null && id > 0).distinct().toList();
        if (valid.isEmpty()) {
            return Collections.emptyList();
        }
        List<SysUser> list = sysUserMapper.selectList(new LambdaQueryWrapper<SysUser>()
                .in(SysUser::getId, valid)
                .eq(SysUser::getStatus, 1));
        Map<Long, SysUser> byId = new HashMap<>();
        for (SysUser u : list) {
            byId.put(u.getId(), u);
        }
        List<SysUser> ordered = new ArrayList<>();
        for (Long id : valid) {
            SysUser u = byId.get(id);
            if (u != null) {
                ordered.add(u);
            }
        }
        return ordered;
    }

    private List<SysUser> loadActiveUsersByRoleIds(Collection<Long> roleIds) {
        if (roleIds == null || roleIds.isEmpty()) {
            return Collections.emptyList();
        }
        List<SysUserRole> binds = sysUserRoleMapper.selectList(new LambdaQueryWrapper<SysUserRole>()
                .in(SysUserRole::getRoleId, roleIds));
        if (binds.isEmpty()) {
            return Collections.emptyList();
        }
        List<Long> userIds = binds.stream().map(SysUserRole::getUserId).distinct().toList();
        return loadActiveUsersByIds(userIds);
    }

    private List<SysUser> loadActiveUsersByDeptIds(Collection<Long> deptIds, boolean includeSub) {
        if (deptIds == null || deptIds.isEmpty()) {
            return Collections.emptyList();
        }
        Set<Long> targetDepts = new LinkedHashSet<>();
        for (Long d : deptIds) {
            if (d == null) {
                continue;
            }
            if (includeSub) {
                targetDepts.addAll(dataScopeService.resolveDeptAndDescendantIds(d));
            } else {
                targetDepts.add(d);
            }
        }
        if (targetDepts.isEmpty()) {
            return Collections.emptyList();
        }
        return sysUserMapper.selectList(new LambdaQueryWrapper<SysUser>()
                .in(SysUser::getDeptId, targetDepts)
                .eq(SysUser::getStatus, 1)
                .orderByAsc(SysUser::getId));
    }

    private List<String> loadRoleNames(Collection<Long> roleIds) {
        if (roleIds == null || roleIds.isEmpty()) {
            return Collections.emptyList();
        }
        return sysRoleMapper.selectBatchIds(roleIds).stream()
                .map(SysRole::getName)
                .filter(StringUtils::hasText)
                .toList();
    }

    private List<Long> extractIds(List<SysUser> users) {
        return users.stream().map(SysUser::getId).toList();
    }

    private List<WfPreviewNodeVO.UserBriefVO> toBriefList(List<SysUser> users, Map<Long, String> deptNameMap) {
        List<WfPreviewNodeVO.UserBriefVO> out = new ArrayList<>(users.size());
        for (SysUser u : users) {
            out.add(new WfPreviewNodeVO.UserBriefVO(
                    u.getId(),
                    u.getUsername(),
                    displayName(u),
                    u.getDeptId() != null ? deptNameMap.getOrDefault(u.getDeptId(), "") : ""
            ));
        }
        return out;
    }

    private String displayName(SysUser u) {
        return StringUtils.hasText(u.getRealName()) ? u.getRealName() : u.getUsername();
    }
}
