package com.easydata.workflow;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.easydata.dto.WfDefinitionCreateDTO;
import com.easydata.dto.WfTaskHandleDTO;
import com.easydata.dto.WfTaskReturnDTO;
import com.easydata.dto.WfTaskTransferDTO;
import com.easydata.entity.DataExportRecord;
import com.easydata.entity.DataRequest;
import com.easydata.entity.WfDefinition;
import com.easydata.entity.WfInstance;
import com.easydata.entity.WfTask;
import com.easydata.entity.WfVersion;
import com.easydata.exception.BusinessException;
import com.easydata.mapper.DataExportRecordMapper;
import com.easydata.mapper.DataRequestMapper;
import com.easydata.mapper.WfInstanceMapper;
import com.easydata.mapper.WfTaskMapper;
import com.easydata.mapper.WfVersionMapper;
import com.easydata.security.LoginUser;
import com.easydata.service.WfDefinitionService;
import com.easydata.service.WorkflowEngineService;
import com.easydata.vo.WfReturnTargetVO;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 审批流引擎实库状态机验证（默认跳过；本地联调时以 -De2e.live=true 开启，依赖本地 Docker MySQL 与种子数据）。
 * 覆盖：AND 会签 → SEQ 依次 → 退回任意已通过节点（RETURN_TO_CURRENT）→ 认领池乐观锁 → ON_FLOW_END 导出文件复核后统一释放。
 *
 * @author wzq
 * @date 2026-12-20
 */
@SpringBootTest
@ActiveProfiles("local")
@EnabledIfSystemProperty(named = "e2e.live", matches = "true")
class WorkflowEngineLiveTest {

    private static final long APPLICANT = 4L;
    private static final long LEADER = 3L;
    private static final long AUDITOR = 5L;
    private static final long OPERATOR = 2L;

    private static final String FLOW = """
            {"nodeId":"start_1","nodeType":"START","nodeName":"发起人","config":{},
             "childNode":{"nodeId":"appr_and","nodeType":"APPROVER","nodeName":"会签审批",
              "config":{"assigneeType":"USERS","userIds":[3,5],"multiMode":"AND","emptyPolicy":"BLOCK"},
              "childNode":{"nodeId":"appr_seq","nodeType":"APPROVER","nodeName":"依次审批",
               "config":{"assigneeType":"USERS","userIds":[3,2],"multiMode":"SEQ","emptyPolicy":"BLOCK"},
               "childNode":{"nodeId":"export_x","nodeType":"EXPORT","nodeName":"信息科导出",
                "config":{"dispatchMode":"CLAIM_POOL","roleIds":[4],"releaseTiming":"ON_FLOW_END","allowReturn":true,"emptyPolicy":"BLOCK"},
                "childNode":{"nodeId":"appr_review","nodeType":"APPROVER","nodeName":"安全复核",
                 "config":{"assigneeType":"USERS","userIds":[5],"multiMode":"OR","emptyPolicy":"BLOCK","returnMode":"RETURN_TO_CURRENT"},
                 "childNode":null}}}}}
            """;

    @Autowired
    private WfDefinitionService definitionService;
    @Autowired
    private WorkflowEngineService engine;
    @Autowired
    private WfInstanceMapper instanceMapper;
    @Autowired
    private WfTaskMapper taskMapper;
    @Autowired
    private WfVersionMapper versionMapper;
    @Autowired
    private DataRequestMapper requestMapper;
    @Autowired
    private DataExportRecordMapper exportRecordMapper;

    private static Long createdDefinitionId;

    @AfterAll
    static void clearContext() {
        SecurityContextHolder.clearContext();
    }

    private void loginAs(long userId, long deptId, boolean superAdmin) {
        LoginUser u = new LoginUser(userId, "u" + userId, "u" + userId, deptId, 0, 1L,
                Set.of(), Set.of("*:*:*"), superAdmin);
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(u, null, List.of()));
    }

    private WfTask pendingTask(long instanceId, String nodeId, Long assigneeId) {
        LambdaQueryWrapper<WfTask> w = new LambdaQueryWrapper<WfTask>()
                .eq(WfTask::getInstanceId, instanceId).eq(WfTask::getNodeId, nodeId).eq(WfTask::getStatus, "PENDING");
        if (assigneeId != null) {
            w.eq(WfTask::getAssigneeId, assigneeId);
        }
        return taskMapper.selectOne(w.last("LIMIT 1"));
    }

    private void approve(long userId, long deptId, long instanceId, String nodeId) {
        WfTask t = pendingTask(instanceId, nodeId, userId);
        assertNotNull(t, "no pending task for user " + userId + " at " + nodeId);
        loginAs(userId, deptId, false);
        WfTaskHandleDTO dto = new WfTaskHandleDTO();
        dto.setComment("ok");
        engine.approveTask(t.getId(), dto);
    }

    @Test
    void fullLifecycleWithAndSeqReturnClaimAndFlowEndRelease() throws Exception {
        loginAs(1L, 1L, true);
        WfDefinitionCreateDTO create = new WfDefinitionCreateDTO();
        create.setCode("e2e_" + System.currentTimeMillis());
        create.setName("E2E 联调流程");
        create.setFlowJson(WorkflowFixtures.MAPPER.readTree(FLOW));
        createdDefinitionId = definitionService.createDefinition(create).getId();
        assertTrue(definitionService.validateDefinition(createdDefinitionId).isValid());
        definitionService.publishDefinition(createdDefinitionId);

        WfDefinition def = definitionService.getById(createdDefinitionId);
        WfVersion ver = versionMapper.selectById(def.getPublishedVersionId());

        DataRequest req = new DataRequest();
        req.setRequestNo("E2E" + System.currentTimeMillis());
        req.setTitle("E2E 工单");
        req.setApplicantId(APPLICANT);
        req.setDeptId(3L);
        req.setDefinitionId(def.getId());
        req.setVersionId(ver.getId());
        req.setPurposeType("RESEARCH");
        req.setDateStart(LocalDate.now());
        req.setDateEnd(LocalDate.now());
        req.setFieldDesc("e2e");
        req.setSensitiveLevel("MASKED");
        req.setExportFormat("XLSX");
        req.setStatus("APPROVING");
        requestMapper.insert(req);

        // 1. 启动：会签节点生成 2 条 PENDING
        loginAs(APPLICANT, 3L, false);
        WfInstance inst = engine.startInstance(req, def, ver, Map.of("purposeType", "RESEARCH"), Map.of());
        long iid = inst.getId();
        assertEquals("appr_and", inst.getCurrentNodeId());
        assertEquals(2, taskMapper.selectCount(new LambdaQueryWrapper<WfTask>()
                .eq(WfTask::getInstanceId, iid).eq(WfTask::getNodeId, "appr_and").eq(WfTask::getStatus, "PENDING")));

        // 2. AND：一人同意不推进，全员同意才推进到 SEQ（仅首位 PENDING，其余 WAITING）
        approve(LEADER, 2L, iid, "appr_and");
        assertEquals("appr_and", instanceMapper.selectById(iid).getCurrentNodeId());
        approve(AUDITOR, 10L, iid, "appr_and");
        assertEquals("appr_seq", instanceMapper.selectById(iid).getCurrentNodeId());
        assertNotNull(pendingTask(iid, "appr_seq", LEADER));
        assertNull(pendingTask(iid, "appr_seq", OPERATOR));

        // 3. 越权审批被拒绝；未轮到的 SEQ 任务不可处理
        loginAs(OPERATOR, 9L, false);
        WfTask waiting = taskMapper.selectOne(new LambdaQueryWrapper<WfTask>()
                .eq(WfTask::getInstanceId, iid).eq(WfTask::getNodeId, "appr_seq")
                .eq(WfTask::getAssigneeId, OPERATOR).eq(WfTask::getStatus, "WAITING"));
        assertThrows(BusinessException.class, () -> engine.approveTask(waiting.getId(), new WfTaskHandleDTO()));

        // 4. 第一位通过后轮到第二位，再通过进入导出认领池
        approve(LEADER, 2L, iid, "appr_seq");
        approve(OPERATOR, 9L, iid, "appr_seq");
        assertEquals("export_x", instanceMapper.selectById(iid).getCurrentNodeId());
        WfTask pool = pendingTask(iid, "export_x", null);
        assertNotNull(pool);
        assertNull(pool.getAssigneeId());

        // 5. 认领池：非候选角色被拒；候选人认领成功；重复认领冲突
        assertThrows(BusinessException.class, () -> engine.claimExportTask(pool.getId(), APPLICANT));
        engine.claimExportTask(pool.getId(), OPERATOR);
        assertThrows(BusinessException.class, () -> engine.claimExportTask(pool.getId(), OPERATOR));
        assertEquals("EXPORTING", requestMapper.selectById(req.getId()).getStatus());

        // 6. 完成导出（ON_FLOW_END）：文件保持 PENDING_REVIEW，工单回到审批中
        DataExportRecord rec = new DataExportRecord();
        rec.setRequestId(req.getId());
        rec.setTaskId(pool.getId());
        rec.setNodeId("export_x");
        rec.setDatasourceId(1L);
        rec.setOperatorId(OPERATOR);
        rec.setSqlText("SELECT 1");
        rec.setRawRowCount(1);
        rec.setFinalRowCount(1);
        rec.setFileFormat("XLSX");
        rec.setReleaseStatus("PENDING_REVIEW");
        rec.setDownloadCount(0);
        rec.setMaxDownloads(5);
        rec.setJobStatus("SUCCESS");
        rec.setProgressPct(100);
        exportRecordMapper.insert(rec);

        engine.completeExportTask(pool.getId(), OPERATOR, "done");
        assertEquals("PENDING_REVIEW", exportRecordMapper.selectById(rec.getId()).getReleaseStatus());
        assertEquals("appr_review", instanceMapper.selectById(iid).getCurrentNodeId());
        assertEquals("APPROVING", requestMapper.selectById(req.getId()).getStatus());

        // 7. 复核人退回至任意已通过节点 appr_and（RETURN_TO_CURRENT）：round_no + 1
        WfTask review = pendingTask(iid, "appr_review", AUDITOR);
        loginAs(AUDITOR, 10L, false);
        List<WfReturnTargetVO> targets = engine.listReturnTargets(review.getId());
        List<String> targetIds = targets.stream().map(WfReturnTargetVO::getNodeId).toList();
        assertTrue(targetIds.containsAll(List.of("START", "appr_and", "appr_seq", "export_x")), targetIds.toString());
        WfTaskReturnDTO ret = new WfTaskReturnDTO();
        ret.setTargetNodeId("appr_and");
        ret.setComment("口径需重新确认");
        engine.returnTask(review.getId(), ret);

        WfInstance afterReturn = instanceMapper.selectById(iid);
        assertEquals(2, afterReturn.getRoundNo());
        assertEquals("appr_and", afterReturn.getCurrentNodeId());
        assertEquals("appr_review", afterReturn.getReturnResumeNodeId());
        assertEquals(2, taskMapper.selectCount(new LambdaQueryWrapper<WfTask>()
                .eq(WfTask::getInstanceId, iid).eq(WfTask::getRoundNo, 2)
                .eq(WfTask::getNodeId, "appr_and").eq(WfTask::getStatus, "PENDING")));
        // 历史轮次任务保留，严禁物理删除
        assertTrue(taskMapper.selectCount(new LambdaQueryWrapper<WfTask>()
                .eq(WfTask::getInstanceId, iid).eq(WfTask::getRoundNo, 1)) >= 6);

        // 8. 重走会签后直接回跳 appr_review（跳过 SEQ 与导出），清空回跳标记
        approve(LEADER, 2L, iid, "appr_and");
        approve(AUDITOR, 10L, iid, "appr_and");
        WfInstance resumed = instanceMapper.selectById(iid);
        assertEquals("appr_review", resumed.getCurrentNodeId());
        assertNull(resumed.getReturnResumeNodeId());
        assertNotNull(pendingTask(iid, "appr_review", AUDITOR));

        // 9. 复核通过 → 流程办结，PENDING_REVIEW 文件统一释放，工单待下载
        approve(AUDITOR, 10L, iid, "appr_review");
        WfInstance done = instanceMapper.selectById(iid);
        assertEquals("COMPLETED", done.getStatus());
        assertNotNull(done.getFinishTime());
        assertEquals("RELEASED", exportRecordMapper.selectById(rec.getId()).getReleaseStatus());
        assertEquals("WAIT_DOWNLOAD", requestMapper.selectById(req.getId()).getStatus());

        // 10. 时间线含多轮次、全部动作留痕
        loginAs(1L, 1L, true);
        var timeline = engine.getTimeline(iid);
        List<String> actions = timeline.getLogs().stream().map(l -> l.getAction()).toList();
        assertTrue(actions.containsAll(List.of("SUBMIT", "APPROVE", "CLAIM", "COMPLETE_EXPORT", "RETURN", "FINISH")), actions.toString());
    }

    @Test
    void transferAndRejectAndWithdrawShouldWork() throws Exception {
        loginAs(1L, 1L, true);
        WfDefinitionCreateDTO create = new WfDefinitionCreateDTO();
        create.setCode("e2e2_" + System.currentTimeMillis());
        create.setName("E2E 转交驳回流程");
        create.setFlowJson(WorkflowFixtures.MAPPER.readTree("""
                {"nodeId":"s","nodeType":"START","nodeName":"发起人","config":{},
                 "childNode":{"nodeId":"a1","nodeType":"APPROVER","nodeName":"审批","config":{"assigneeType":"USERS","userIds":[3],"multiMode":"OR","emptyPolicy":"BLOCK"},"childNode":null}}
                """));
        Long defId = definitionService.createDefinition(create).getId();
        definitionService.publishDefinition(defId);
        WfDefinition def = definitionService.getById(defId);
        WfVersion ver = versionMapper.selectById(def.getPublishedVersionId());

        // 驳回路径
        DataRequest r1 = newRequest(def, ver);
        loginAs(APPLICANT, 3L, false);
        WfInstance i1 = engine.startInstance(r1, def, ver, Map.of(), Map.of());
        loginAs(LEADER, 2L, false);
        WfTask t1 = pendingTask(i1.getId(), "a1", LEADER);
        WfTaskTransferDTO tr = new WfTaskTransferDTO();
        tr.setTargetUserId(AUDITOR);
        engine.transferTask(t1.getId(), tr);
        assertNotNull(pendingTask(i1.getId(), "a1", AUDITOR));
        loginAs(AUDITOR, 10L, false);
        WfTaskHandleDTO reject = new WfTaskHandleDTO();
        assertThrows(BusinessException.class, () -> engine.rejectTask(pendingTask(i1.getId(), "a1", AUDITOR).getId(), reject));
        reject.setComment("不符合规范");
        engine.rejectTask(pendingTask(i1.getId(), "a1", AUDITOR).getId(), reject);
        assertEquals("REJECTED", instanceMapper.selectById(i1.getId()).getStatus());
        assertEquals("REJECTED", requestMapper.selectById(r1.getId()).getStatus());

        // 撤回路径：处理前允许撤回
        DataRequest r2 = newRequest(def, ver);
        loginAs(APPLICANT, 3L, false);
        WfInstance i2 = engine.startInstance(r2, def, ver, Map.of(), Map.of());
        engine.withdrawInstance(r2.getId(), APPLICANT, "撤回");
        assertEquals("WITHDRAWN", instanceMapper.selectById(i2.getId()).getStatus());
        assertEquals("WITHDRAWN", requestMapper.selectById(r2.getId()).getStatus());

        loginAs(1L, 1L, true);
        definitionService.updateStatus(defId, 0);
    }

    private DataRequest newRequest(WfDefinition def, WfVersion ver) {
        DataRequest req = new DataRequest();
        req.setRequestNo("E2E" + System.nanoTime());
        req.setTitle("E2E 工单");
        req.setApplicantId(APPLICANT);
        req.setDeptId(3L);
        req.setDefinitionId(def.getId());
        req.setVersionId(ver.getId());
        req.setPurposeType("OTHER");
        req.setDateStart(LocalDate.now());
        req.setDateEnd(LocalDate.now());
        req.setFieldDesc("e2e");
        req.setSensitiveLevel("NONE");
        req.setExportFormat("XLSX");
        req.setStatus("APPROVING");
        requestMapper.insert(req);
        return req;
    }
}
