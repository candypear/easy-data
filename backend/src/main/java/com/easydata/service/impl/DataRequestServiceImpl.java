package com.easydata.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.easydata.common.ResultCode;
import com.easydata.dto.DataRequestActionDTO;
import com.easydata.dto.DataRequestSaveDTO;
import com.easydata.dto.DataRequestSubmitDTO;
import com.easydata.entity.DataExportRecord;
import com.easydata.entity.DataRequest;
import com.easydata.entity.DataRequestAttach;
import com.easydata.entity.DsDatasource;
import com.easydata.entity.SysDept;
import com.easydata.entity.SysRole;
import com.easydata.entity.SysUser;
import com.easydata.entity.WfCcRecord;
import com.easydata.entity.WfDefinition;
import com.easydata.entity.WfInstance;
import com.easydata.entity.WfTask;
import com.easydata.entity.WfVersion;
import com.easydata.exception.BusinessException;
import com.easydata.mapper.DataExportRecordMapper;
import com.easydata.mapper.DataRequestAttachMapper;
import com.easydata.mapper.DataRequestMapper;
import com.easydata.mapper.DsDatasourceMapper;
import com.easydata.mapper.SysDeptMapper;
import com.easydata.mapper.SysRoleMapper;
import com.easydata.mapper.SysUserMapper;
import com.easydata.mapper.WfCcRecordMapper;
import com.easydata.mapper.WfDefinitionMapper;
import com.easydata.mapper.WfInstanceMapper;
import com.easydata.mapper.WfTaskMapper;
import com.easydata.mapper.WfVersionMapper;
import com.easydata.security.DataScopeService;
import com.easydata.security.LoginUser;
import com.easydata.security.SecurityUtils;
import com.easydata.service.DataRequestService;
import com.easydata.service.SysAuditLogService;
import com.easydata.service.SysMessageService;
import com.easydata.service.WfDefinitionService;
import com.easydata.service.WorkflowEngineService;
import com.easydata.vo.DataRequestVO;
import com.easydata.vo.WfTimelineVO;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

/**
 * 数据查询申请工单服务实现（含 5 档数据权限隔离、流程发起范围与自选审批人校验、防提前下载控制）
 *
 * @author wzq
 * @date 2026-12-20
 */
@Service
public class DataRequestServiceImpl extends ServiceImpl<DataRequestMapper, DataRequest> implements DataRequestService {

    private static final DateTimeFormatter NO_DATE_FMT = DateTimeFormatter.ofPattern("yyyyMMdd");
    private static final Set<String> EDITABLE_STATUSES = Set.of("DRAFT", "RETURNED", "REJECTED", "WITHDRAWN");

    private final Cache<Long, LocalDateTime> urgeCooldownCache = Caffeine.newBuilder()
            .expireAfterWrite(24, TimeUnit.HOURS)
            .maximumSize(10_000)
            .build();

    private final DataRequestAttachMapper attachMapper;
    private final DataExportRecordMapper exportRecordMapper;
    private final WfDefinitionMapper wfDefinitionMapper;
    private final WfVersionMapper wfVersionMapper;
    private final WfInstanceMapper wfInstanceMapper;
    private final WfTaskMapper wfTaskMapper;
    private final WfCcRecordMapper wfCcRecordMapper;
    private final DsDatasourceMapper dsDatasourceMapper;
    private final SysUserMapper sysUserMapper;
    private final SysDeptMapper sysDeptMapper;
    private final SysRoleMapper sysRoleMapper;
    private final DataScopeService dataScopeService;
    private final WfDefinitionService wfDefinitionService;
    private final WorkflowEngineService workflowEngineService;
    private final SysMessageService sysMessageService;
    private final SysAuditLogService sysAuditLogService;
    private final ObjectMapper objectMapper;

    public DataRequestServiceImpl(DataRequestAttachMapper attachMapper,
                                  DataExportRecordMapper exportRecordMapper,
                                  WfDefinitionMapper wfDefinitionMapper,
                                  WfVersionMapper wfVersionMapper,
                                  WfInstanceMapper wfInstanceMapper,
                                  WfTaskMapper wfTaskMapper,
                                  WfCcRecordMapper wfCcRecordMapper,
                                  DsDatasourceMapper dsDatasourceMapper,
                                  SysUserMapper sysUserMapper,
                                  SysDeptMapper sysDeptMapper,
                                  SysRoleMapper sysRoleMapper,
                                  DataScopeService dataScopeService,
                                  WfDefinitionService wfDefinitionService,
                                  WorkflowEngineService workflowEngineService,
                                  SysMessageService sysMessageService,
                                  SysAuditLogService sysAuditLogService,
                                  ObjectMapper objectMapper) {
        this.attachMapper = attachMapper;
        this.exportRecordMapper = exportRecordMapper;
        this.wfDefinitionMapper = wfDefinitionMapper;
        this.wfVersionMapper = wfVersionMapper;
        this.wfInstanceMapper = wfInstanceMapper;
        this.wfTaskMapper = wfTaskMapper;
        this.wfCcRecordMapper = wfCcRecordMapper;
        this.dsDatasourceMapper = dsDatasourceMapper;
        this.sysUserMapper = sysUserMapper;
        this.sysDeptMapper = sysDeptMapper;
        this.sysRoleMapper = sysRoleMapper;
        this.dataScopeService = dataScopeService;
        this.wfDefinitionService = wfDefinitionService;
        this.workflowEngineService = workflowEngineService;
        this.sysMessageService = sysMessageService;
        this.sysAuditLogService = sysAuditLogService;
        this.objectMapper = objectMapper;
    }

    @Override
    public IPage<DataRequestVO> pageRequests(Page<DataRequest> page,
                                             String statusTab,
                                             String status,
                                             String keyword,
                                             Long deptId,
                                             String purposeType) {
        LoginUser loginUser = SecurityUtils.requireLoginUser();
        DataScopeService.DataScope scope = dataScopeService.resolve(loginUser);

        LambdaQueryWrapper<DataRequest> wrapper = new LambdaQueryWrapper<>();
        // 5 档行级数据权限隔离
        if (!scope.isAll()) {
            Set<Long> allowedDepts = scope.getAllowedDeptIds();
            Long selfId = scope.getSelfUserId();
            if (allowedDepts.isEmpty()) {
                wrapper.eq(DataRequest::getApplicantId, selfId);
            } else {
                wrapper.and(w -> w.eq(DataRequest::getApplicantId, selfId)
                        .or().in(DataRequest::getDeptId, allowedDepts));
            }
        }

        if (StringUtils.hasText(statusTab)) {
            switch (statusTab.trim().toUpperCase()) {
                case "MINE" -> wrapper.eq(DataRequest::getApplicantId, loginUser.getUserId());
                case "DRAFT" -> wrapper.eq(DataRequest::getStatus, "DRAFT");
                case "APPROVING" -> wrapper.eq(DataRequest::getStatus, "APPROVING");
                case "EXPORTING" -> wrapper.in(DataRequest::getStatus, List.of("WAIT_EXPORT", "EXPORTING", "EXPORT_FAILED"));
                case "WAIT_DOWNLOAD" -> wrapper.eq(DataRequest::getStatus, "WAIT_DOWNLOAD");
                case "RETURNED" -> wrapper.in(DataRequest::getStatus, List.of("RETURNED", "REJECTED", "WITHDRAWN"));
                case "DONE" -> wrapper.in(DataRequest::getStatus, List.of("COMPLETED", "ARCHIVED", "EXPIRED"));
                default -> {
                    // ALL 不附加状态过滤
                }
            }
        }
        if (StringUtils.hasText(status)) {
            wrapper.eq(DataRequest::getStatus, status.trim().toUpperCase());
        }
        if (deptId != null) {
            wrapper.eq(DataRequest::getDeptId, deptId);
        }
        if (StringUtils.hasText(purposeType)) {
            wrapper.eq(DataRequest::getPurposeType, purposeType.trim());
        }
        if (StringUtils.hasText(keyword)) {
            String kw = keyword.trim();
            wrapper.and(w -> w.like(DataRequest::getTitle, kw)
                    .or().like(DataRequest::getRequestNo, kw)
                    .or().like(DataRequest::getFieldDesc, kw));
        }
        wrapper.orderByDesc(DataRequest::getId);

        Page<DataRequest> rawPage = this.page(page, wrapper);
        List<DataRequestVO> vos = enrichList(rawPage.getRecords());
        Page<DataRequestVO> result = new Page<>(rawPage.getCurrent(), rawPage.getSize(), rawPage.getTotal());
        result.setRecords(vos);
        return result;
    }

    @Override
    public DataRequestVO getRequestDetail(Long id) {
        DataRequest req = requireRequest(id);
        checkReadAccess(req);

        DataRequestVO vo = enrichList(List.of(req)).get(0);

        // 1. 绑定附件
        List<DataRequestAttach> attaches = attachMapper.selectList(
                new LambdaQueryWrapper<DataRequestAttach>()
                        .eq(DataRequestAttach::getRequestId, id)
                        .orderByAsc(DataRequestAttach::getId));
        List<DataRequestVO.AttachItem> attachItems = new ArrayList<>(attaches.size());
        for (DataRequestAttach a : attaches) {
            DataRequestVO.AttachItem item = new DataRequestVO.AttachItem();
            item.setId(a.getId());
            item.setFileName(a.getFileName());
            item.setFileSize(a.getFileSize());
            item.setMimeType(a.getMimeType());
            item.setDownloadUrl("/api/files/" + a.getId() + "/download");
            item.setCreateTime(a.getCreateTime());
            attachItems.add(item);
        }
        vo.setAttachments(attachItems);

        // 2. 导出交付文件（严格遵守：PENDING_REVIEW 不可被申请人提前下载，downloadable = false 且隐藏下载链接）
        List<DataExportRecord> exports = exportRecordMapper.selectList(
                new LambdaQueryWrapper<DataExportRecord>()
                        .eq(DataExportRecord::getRequestId, id)
                        .eq(DataExportRecord::getJobStatus, "SUCCESS")
                        .orderByAsc(DataExportRecord::getId));
        LocalDateTime now = LocalDateTime.now();
        List<DataRequestVO.ExportFileItem> exportItems = new ArrayList<>(exports.size());
        for (DataExportRecord rec : exports) {
            DataRequestVO.ExportFileItem item = new DataRequestVO.ExportFileItem();
            item.setExportRecordId(rec.getId());
            item.setNodeId(rec.getNodeId());
            item.setFileFormat(rec.getFileFormat());
            item.setFileSize(rec.getFileSize());
            item.setFinalRowCount(rec.getFinalRowCount());
            item.setReleaseStatus(rec.getReleaseStatus());
            item.setExpireTime(rec.getExpireTime());
            item.setDownloadCount(rec.getDownloadCount());
            item.setMaxDownloads(rec.getMaxDownloads());
            item.setCreateTime(rec.getCreateTime());

            boolean isReleased = "RELEASED".equalsIgnoreCase(rec.getReleaseStatus());
            boolean notExpired = rec.getExpireTime() == null || rec.getExpireTime().isAfter(now);
            int dlCount = rec.getDownloadCount() == null ? 0 : rec.getDownloadCount();
            int maxDl = rec.getMaxDownloads() == null ? 5 : rec.getMaxDownloads();
            boolean underLimit = maxDl <= 0 || dlCount < maxDl;

            boolean downloadable = isReleased && notExpired && underLimit;
            item.setDownloadable(downloadable);
            item.setDownloadUrl(downloadable ? "/api/archives/" + rec.getId() + "/download" : null);
            exportItems.add(item);
        }
        vo.setExportFiles(exportItems);

        // 3. 流程时间线
        WfTimelineVO timeline = workflowEngineService.getTimelineByRequestId(id);
        vo.setTimeline(timeline);
        if (timeline != null) {
            vo.setInstanceId(timeline.getInstanceId());
            vo.setCurrentNodeId(timeline.getCurrentNodeId());
            vo.setCurrentNodeName(timeline.getCurrentNodeName());
            vo.setRoundNo(timeline.getRoundNo());
        }
        return vo;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public DataRequestVO createRequest(DataRequestSaveDTO dto) {
        LoginUser loginUser = SecurityUtils.requireLoginUser();
        validateDateRange(dto.getDateStart(), dto.getDateEnd());

        WfDefinition def = requireAvailableDefinitionForStarter(dto.getDefinitionId(), loginUser);

        DataRequest req = new DataRequest();
        req.setRequestNo(generateRequestNo());
        req.setTitle(dto.getTitle().trim());
        req.setApplicantId(loginUser.getUserId());
        req.setDeptId(loginUser.getDeptId() != null ? loginUser.getDeptId() : 1L);
        req.setDefinitionId(def.getId());
        req.setPurposeType(dto.getPurposeType().trim());
        req.setDatasourceId(dto.getDatasourceId());
        req.setDateStart(dto.getDateStart());
        req.setDateEnd(dto.getDateEnd());
        req.setObjectDesc(dto.getObjectDesc());
        req.setFieldDesc(dto.getFieldDesc().trim());
        req.setSensitiveLevel(StringUtils.hasText(dto.getSensitiveLevel()) ? dto.getSensitiveLevel().trim().toUpperCase() : "MASKED");
        req.setExportFormat(StringUtils.hasText(dto.getExportFormat()) ? dto.getExportFormat().trim().toUpperCase() : "XLSX");
        req.setExpectDate(dto.getExpectDate());
        req.setExtraFormJson(extractJsonString(dto.getExtraForm()));
        req.setStatus("DRAFT");
        this.save(req);

        bindAttachments(req.getId(), dto.getAttachmentIds(), loginUser.getUserId());

        if (Boolean.TRUE.equals(dto.getSubmit())) {
            DataRequestSubmitDTO submitDto = new DataRequestSubmitDTO();
            submitDto.setSelectedAssignees(dto.getSelectedAssignees());
            return submitRequest(req.getId(), submitDto);
        }
        return getRequestDetail(req.getId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public DataRequestVO updateRequest(Long id, DataRequestSaveDTO dto) {
        LoginUser loginUser = SecurityUtils.requireLoginUser();
        DataRequest req = requireRequest(id);
        checkOwnerOrAdmin(req, loginUser);

        if (!EDITABLE_STATUSES.contains(req.getStatus())) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "当前工单状态不允许修改：" + req.getStatus());
        }

        if (dto.getDefinitionId() != null && !Objects.equals(dto.getDefinitionId(), req.getDefinitionId())) {
            if (!"DRAFT".equals(req.getStatus())) {
                throw new BusinessException(ResultCode.PARAM_ERROR, "已发起过的工单修改重提时不可更换审批流程");
            }
            requireAvailableDefinitionForStarter(dto.getDefinitionId(), loginUser);
            req.setDefinitionId(dto.getDefinitionId());
        }
        if (StringUtils.hasText(dto.getTitle())) {
            req.setTitle(dto.getTitle().trim());
        }
        if (StringUtils.hasText(dto.getPurposeType())) {
            req.setPurposeType(dto.getPurposeType().trim());
        }
        if (dto.getDatasourceId() != null) {
            req.setDatasourceId(dto.getDatasourceId());
        }
        if (dto.getDateStart() != null) {
            req.setDateStart(dto.getDateStart());
        }
        if (dto.getDateEnd() != null) {
            req.setDateEnd(dto.getDateEnd());
        }
        validateDateRange(req.getDateStart(), req.getDateEnd());

        if (dto.getObjectDesc() != null) {
            req.setObjectDesc(dto.getObjectDesc());
        }
        if (StringUtils.hasText(dto.getFieldDesc())) {
            req.setFieldDesc(dto.getFieldDesc().trim());
        }
        if (StringUtils.hasText(dto.getSensitiveLevel())) {
            req.setSensitiveLevel(dto.getSensitiveLevel().trim().toUpperCase());
        }
        if (StringUtils.hasText(dto.getExportFormat())) {
            req.setExportFormat(dto.getExportFormat().trim().toUpperCase());
        }
        if (dto.getExpectDate() != null) {
            req.setExpectDate(dto.getExpectDate());
        }
        if (dto.getExtraForm() != null && !dto.getExtraForm().isNull()) {
            req.setExtraFormJson(extractJsonString(dto.getExtraForm()));
        }
        this.updateById(req);

        if (dto.getAttachmentIds() != null) {
            bindAttachments(req.getId(), dto.getAttachmentIds(), loginUser.getUserId());
        }

        if (Boolean.TRUE.equals(dto.getSubmit())) {
            DataRequestSubmitDTO submitDto = new DataRequestSubmitDTO();
            submitDto.setSelectedAssignees(dto.getSelectedAssignees());
            return submitRequest(req.getId(), submitDto);
        }
        return getRequestDetail(req.getId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public DataRequestVO submitRequest(Long id, DataRequestSubmitDTO dto) {
        LoginUser loginUser = SecurityUtils.requireLoginUser();
        DataRequest req = requireRequest(id);
        checkOwnerOrAdmin(req, loginUser);

        if (!EDITABLE_STATUSES.contains(req.getStatus())) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "当前工单状态不可提交：" + req.getStatus());
        }
        validateDateRange(req.getDateStart(), req.getDateEnd());

        WfDefinition def = requireAvailableDefinitionForStarter(req.getDefinitionId(), loginUser);
        WfInstance existingInst = wfInstanceMapper.selectOne(new LambdaQueryWrapper<WfInstance>()
                .eq(WfInstance::getRequestId, id));

        // 退回至 START 重提沿用原绑定版本快照；首次提交使用流程当前已发布版本
        Long targetVerId = (existingInst != null && existingInst.getVersionId() != null)
                ? existingInst.getVersionId() : def.getPublishedVersionId();
        WfVersion version = wfVersionMapper.selectById(targetVerId);
        if (version == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "未找到已发布的审批流版本快照");
        }

        Map<String, Object> formSnapshot = buildFormSnapshot(req);
        Map<String, List<Long>> selected = dto != null && dto.getSelectedAssignees() != null
                ? dto.getSelectedAssignees() : Collections.emptyMap();

        req.setVersionId(version.getId());
        req.setSubmitTime(LocalDateTime.now());
        this.updateById(req);

        if (existingInst == null) {
            workflowEngineService.startInstance(req, def, version, formSnapshot, selected);
        } else {
            workflowEngineService.resubmitInstance(existingInst, req, version, formSnapshot, selected);
        }

        sysAuditLogService.record("request", "SUBMIT", "data_request", String.valueOf(id),
                "提交提数工单：" + req.getRequestNo() + " - " + req.getTitle(), "SUCCESS", null);

        return getRequestDetail(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void withdrawRequest(Long id, DataRequestActionDTO dto) {
        LoginUser loginUser = SecurityUtils.requireLoginUser();
        DataRequest req = requireRequest(id);
        checkOwnerOrAdmin(req, loginUser);
        workflowEngineService.withdrawInstance(id, req.getApplicantId(), dto != null ? dto.getComment() : null);
    }

    @Override
    public void urgeRequest(Long id, DataRequestActionDTO dto) {
        LoginUser loginUser = SecurityUtils.requireLoginUser();
        DataRequest req = requireRequest(id);
        checkOwnerOrAdmin(req, loginUser);

        WfInstance instance = wfInstanceMapper.selectOne(new LambdaQueryWrapper<WfInstance>()
                .eq(WfInstance::getRequestId, id));
        if (instance == null || !"RUNNING".equals(instance.getStatus())) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "当前工单不在流转中，无需催办");
        }

        int cooldownMin = resolveUrgeCooldownMinutes(instance.getVersionId());
        LocalDateTime lastUrge = urgeCooldownCache.getIfPresent(id);
        LocalDateTime now = LocalDateTime.now();
        if (lastUrge != null && Duration.between(lastUrge, now).toMinutes() < cooldownMin) {
            long remainMin = Math.max(1, cooldownMin - Duration.between(lastUrge, now).toMinutes());
            throw new BusinessException(ResultCode.PARAM_ERROR, "催办过于频繁，请 " + remainMin + " 分钟后再试");
        }

        List<WfTask> activeTasks = wfTaskMapper.selectList(new LambdaQueryWrapper<WfTask>()
                .eq(WfTask::getInstanceId, instance.getId())
                .eq(WfTask::getRoundNo, instance.getRoundNo())
                .eq(WfTask::getStatus, "PENDING"));
        Set<Long> targetUsers = activeTasks.stream()
                .map(WfTask::getAssigneeId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        if (targetUsers.isEmpty()) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "当前节点尚无指定处理人（可能位于导出认领池），请联系信息科认领");
        }

        String extra = dto != null && StringUtils.hasText(dto.getComment()) ? "，附言：" + dto.getComment().trim() : "";
        sysMessageService.sendSystemNotification(
                "工单催办提醒",
                "申请人催办工单【" + req.getTitle() + "】(" + req.getRequestNo() + ")" + extra,
                "todo", targetUsers, "/request/todo");
        urgeCooldownCache.put(id, now);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public DataRequestVO copyRequest(Long id) {
        LoginUser loginUser = SecurityUtils.requireLoginUser();
        DataRequest src = requireRequest(id);
        checkReadAccess(src);

        DataRequest copy = new DataRequest();
        copy.setRequestNo(generateRequestNo());
        copy.setTitle(src.getTitle() + " (复制)");
        copy.setApplicantId(loginUser.getUserId());
        copy.setDeptId(loginUser.getDeptId() != null ? loginUser.getDeptId() : src.getDeptId());
        copy.setDefinitionId(src.getDefinitionId());
        copy.setPurposeType(src.getPurposeType());
        copy.setDatasourceId(src.getDatasourceId());
        copy.setDateStart(src.getDateStart());
        copy.setDateEnd(src.getDateEnd());
        copy.setObjectDesc(src.getObjectDesc());
        copy.setFieldDesc(src.getFieldDesc());
        copy.setSensitiveLevel(src.getSensitiveLevel());
        copy.setExportFormat(src.getExportFormat());
        copy.setExpectDate(src.getExpectDate());
        copy.setExtraFormJson(src.getExtraFormJson());
        copy.setStatus("DRAFT");
        this.save(copy);
        return getRequestDetail(copy.getId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteDraftRequest(Long id) {
        LoginUser loginUser = SecurityUtils.requireLoginUser();
        DataRequest req = requireRequest(id);
        checkOwnerOrAdmin(req, loginUser);
        if (!"DRAFT".equals(req.getStatus())) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "仅草稿状态的工单允许删除");
        }
        this.removeById(id);
    }

    private WfDefinition requireAvailableDefinitionForStarter(Long definitionId, LoginUser loginUser) {
        WfDefinition def = wfDefinitionMapper.selectById(definitionId);
        if (def == null || !Integer.valueOf(1).equals(def.getStatus())) {
            throw new BusinessException(ResultCode.NOT_FOUND, "所选审批流程不存在或已停用");
        }
        if (def.getPublishedVersionId() == null) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "所选审批流程尚未发布版本，暂无法发起");
        }
        Set<Long> roleIds = sysRoleMapper.selectActiveRolesByUserId(loginUser.getUserId()).stream()
                .map(SysRole::getId).collect(Collectors.toSet());
        if (!wfDefinitionService.isUserInStarterScope(def.getStarterScopeJson(), loginUser.getUserId(),
                loginUser.getDeptId(), roleIds, loginUser.isSuperAdmin())) {
            throw new BusinessException(ResultCode.FORBIDDEN, "您不在流程【" + def.getName() + "】的允许发起范围内");
        }
        return def;
    }

    private void bindAttachments(Long requestId, List<Long> attachmentIds, Long userId) {
        if (attachmentIds == null || attachmentIds.isEmpty()) {
            return;
        }
        attachMapper.update(null, new LambdaUpdateWrapper<DataRequestAttach>()
                .in(DataRequestAttach::getId, attachmentIds)
                .eq(DataRequestAttach::getUploaderId, userId)
                .in(DataRequestAttach::getRequestId, List.of(0L, requestId))
                .set(DataRequestAttach::getRequestId, requestId));
    }

    private Map<String, Object> buildFormSnapshot(DataRequest req) {
        Map<String, Object> map = new LinkedHashMap<>();
        if (StringUtils.hasText(req.getExtraFormJson())) {
            try {
                Map<String, Object> extra = objectMapper.readValue(req.getExtraFormJson(),
                        new TypeReference<Map<String, Object>>() {});
                if (extra != null) {
                    map.putAll(extra);
                }
            } catch (Exception ignored) {
            }
        }
        map.put("requestId", req.getId());
        map.put("requestNo", req.getRequestNo());
        map.put("applicantId", req.getApplicantId());
        map.put("deptId", req.getDeptId());
        map.put("purposeType", req.getPurposeType());
        map.put("datasourceId", req.getDatasourceId());
        map.put("sensitiveLevel", req.getSensitiveLevel());
        map.put("exportFormat", req.getExportFormat());
        map.put("dateStart", req.getDateStart() != null ? req.getDateStart().toString() : null);
        map.put("dateEnd", req.getDateEnd() != null ? req.getDateEnd().toString() : null);
        return map;
    }

    private List<DataRequestVO> enrichList(List<DataRequest> list) {
        if (list == null || list.isEmpty()) {
            return Collections.emptyList();
        }
        Set<Long> reqIds = list.stream().map(DataRequest::getId).collect(Collectors.toSet());
        Set<Long> userIds = list.stream().map(DataRequest::getApplicantId).filter(Objects::nonNull).collect(Collectors.toSet());
        Set<Long> deptIds = list.stream().map(DataRequest::getDeptId).filter(Objects::nonNull).collect(Collectors.toSet());
        Set<Long> defIds = list.stream().map(DataRequest::getDefinitionId).filter(Objects::nonNull).collect(Collectors.toSet());
        Set<Long> dsIds = list.stream().map(DataRequest::getDatasourceId).filter(Objects::nonNull).collect(Collectors.toSet());

        Map<Long, String> userNames = userIds.isEmpty() ? Collections.emptyMap() :
                sysUserMapper.selectBatchIds(userIds).stream().collect(Collectors.toMap(
                        SysUser::getId, u -> StringUtils.hasText(u.getRealName()) ? u.getRealName() : u.getUsername(), (a, b) -> a));
        Map<Long, String> deptNames = deptIds.isEmpty() ? Collections.emptyMap() :
                sysDeptMapper.selectBatchIds(deptIds).stream().collect(Collectors.toMap(SysDept::getId, SysDept::getName, (a, b) -> a));
        Map<Long, String> defNames = defIds.isEmpty() ? Collections.emptyMap() :
                wfDefinitionMapper.selectBatchIds(defIds).stream().collect(Collectors.toMap(WfDefinition::getId, WfDefinition::getName, (a, b) -> a));
        Map<Long, String> dsNames = dsIds.isEmpty() ? Collections.emptyMap() :
                dsDatasourceMapper.selectBatchIds(dsIds).stream().collect(Collectors.toMap(DsDatasource::getId, DsDatasource::getName, (a, b) -> a));
        Map<Long, WfInstance> instByReq = wfInstanceMapper.selectList(
                new LambdaQueryWrapper<WfInstance>().in(WfInstance::getRequestId, reqIds)).stream()
                .collect(Collectors.toMap(WfInstance::getRequestId, x -> x, (a, b) -> a));

        List<DataRequestVO> out = new ArrayList<>(list.size());
        for (DataRequest r : list) {
            DataRequestVO vo = new DataRequestVO();
            vo.setId(r.getId());
            vo.setRequestNo(r.getRequestNo());
            vo.setTitle(r.getTitle());
            vo.setApplicantId(r.getApplicantId());
            vo.setApplicantName(userNames.get(r.getApplicantId()));
            vo.setDeptId(r.getDeptId());
            vo.setDeptName(deptNames.get(r.getDeptId()));
            vo.setDefinitionId(r.getDefinitionId());
            vo.setDefinitionName(defNames.get(r.getDefinitionId()));
            vo.setVersionId(r.getVersionId());
            vo.setPurposeType(r.getPurposeType());
            vo.setDatasourceId(r.getDatasourceId());
            vo.setDatasourceName(r.getDatasourceId() != null ? dsNames.get(r.getDatasourceId()) : null);
            vo.setDateStart(r.getDateStart());
            vo.setDateEnd(r.getDateEnd());
            vo.setObjectDesc(r.getObjectDesc());
            vo.setFieldDesc(r.getFieldDesc());
            vo.setSensitiveLevel(r.getSensitiveLevel());
            vo.setExportFormat(r.getExportFormat());
            vo.setExpectDate(r.getExpectDate());
            vo.setExtraFormJson(r.getExtraFormJson());
            vo.setStatus(r.getStatus());
            vo.setSubmitTime(r.getSubmitTime());
            vo.setArchivedAt(r.getArchivedAt());
            vo.setCreateTime(r.getCreateTime());
            vo.setUpdateTime(r.getUpdateTime());
            WfInstance inst = instByReq.get(r.getId());
            if (inst != null) {
                vo.setInstanceId(inst.getId());
                vo.setCurrentNodeId(inst.getCurrentNodeId());
                vo.setRoundNo(inst.getRoundNo());
            }
            out.add(vo);
        }
        return out;
    }

    private void checkReadAccess(DataRequest req) {
        LoginUser loginUser = SecurityUtils.requireLoginUser();
        if (loginUser.isSuperAdmin()) {
            return;
        }
        DataScopeService.DataScope scope = dataScopeService.resolve(loginUser);
        if (scope.canAccess(req.getApplicantId(), req.getDeptId())) {
            return;
        }
        // 允许该工单的审批人/导出人/抄送人查看工单详情
        WfInstance inst = wfInstanceMapper.selectOne(new LambdaQueryWrapper<WfInstance>()
                .eq(WfInstance::getRequestId, req.getId()));
        if (inst != null) {
            long taskCnt = wfTaskMapper.selectCount(new LambdaQueryWrapper<WfTask>()
                    .eq(WfTask::getInstanceId, inst.getId())
                    .and(w -> w.eq(WfTask::getAssigneeId, loginUser.getUserId())
                            .or().isNull(WfTask::getAssigneeId)));
            if (taskCnt > 0) {
                return;
            }
            long ccCnt = wfCcRecordMapper.selectCount(new LambdaQueryWrapper<WfCcRecord>()
                    .eq(WfCcRecord::getInstanceId, inst.getId())
                    .eq(WfCcRecord::getUserId, loginUser.getUserId()));
            if (ccCnt > 0) {
                return;
            }
        }
        throw new BusinessException(ResultCode.FORBIDDEN, "无权查看该提数申请工单");
    }

    private void checkOwnerOrAdmin(DataRequest req, LoginUser loginUser) {
        if (!loginUser.isSuperAdmin() && !Objects.equals(req.getApplicantId(), loginUser.getUserId())) {
            throw new BusinessException(ResultCode.FORBIDDEN, "仅申请人本人或超级管理员可执行该操作");
        }
    }

    private DataRequest requireRequest(Long id) {
        DataRequest req = this.getById(id);
        if (req == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "提数申请工单不存在");
        }
        return req;
    }

    private void validateDateRange(LocalDate start, LocalDate end) {
        if (start != null && end != null && start.isAfter(end)) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "数据开始日期不能晚于结束日期");
        }
    }

    private int resolveUrgeCooldownMinutes(Long versionId) {
        if (versionId == null) {
            return 30;
        }
        WfVersion ver = wfVersionMapper.selectById(versionId);
        if (ver == null || !StringUtils.hasText(ver.getAdvancedConfigJson())) {
            return 30;
        }
        try {
            Map<String, Object> adv = objectMapper.readValue(ver.getAdvancedConfigJson(),
                    new TypeReference<Map<String, Object>>() {});
            Object val = adv.get("urgeCooldownMinutes");
            if (val instanceof Number n && n.intValue() > 0) {
                return n.intValue();
            }
        } catch (Exception ignored) {
        }
        return 30;
    }

    private String generateRequestNo() {
        String datePart = LocalDate.now().format(NO_DATE_FMT);
        String prefix = "DR" + datePart;
        long todayCount = this.count(new LambdaQueryWrapper<DataRequest>().likeRight(DataRequest::getRequestNo, prefix));
        String candidate = prefix + String.format("%04d", todayCount + 1);
        if (this.count(new LambdaQueryWrapper<DataRequest>().eq(DataRequest::getRequestNo, candidate)) == 0) {
            return candidate;
        }
        return prefix + String.format("%04d", ThreadLocalRandom.current().nextInt(1000, 9999));
    }

    private String extractJsonString(JsonNode node) {
        if (node == null || node.isNull()) {
            return null;
        }
        if (node.isTextual()) {
            return node.asText();
        }
        try {
            return objectMapper.writeValueAsString(node);
        } catch (Exception e) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "扩展表单 JSON 格式非法");
        }
    }
}
