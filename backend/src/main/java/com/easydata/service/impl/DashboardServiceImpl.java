package com.easydata.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.easydata.entity.DataExportRecord;
import com.easydata.entity.DataRequest;
import com.easydata.entity.SqlExecLog;
import com.easydata.entity.SysDept;
import com.easydata.entity.WfInstance;
import com.easydata.entity.WfTask;
import com.easydata.mapper.DataExportRecordMapper;
import com.easydata.mapper.DataRequestMapper;
import com.easydata.mapper.SqlExecLogMapper;
import com.easydata.mapper.SysDeptMapper;
import com.easydata.mapper.WfInstanceMapper;
import com.easydata.mapper.WfTaskMapper;
import com.easydata.security.LoginUser;
import com.easydata.security.SecurityUtils;
import com.easydata.service.DashboardService;
import com.easydata.vo.DashboardStatsVO;
import com.easydata.workflow.FlowNode;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 医院数据中心工作台实时统计看板服务实现
 *
 * @author wzq
 * @date 2026-12-20
 */
@Service
public class DashboardServiceImpl implements DashboardService {

    private static final DateTimeFormatter SHORT_DATE = DateTimeFormatter.ofPattern("MM-dd");
    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("MM-dd HH:mm");

    private final DataRequestMapper dataRequestMapper;
    private final DataExportRecordMapper exportRecordMapper;
    private final SqlExecLogMapper sqlExecLogMapper;
    private final WfTaskMapper wfTaskMapper;
    private final WfInstanceMapper wfInstanceMapper;
    private final SysDeptMapper sysDeptMapper;

    public DashboardServiceImpl(DataRequestMapper dataRequestMapper,
                                DataExportRecordMapper exportRecordMapper,
                                SqlExecLogMapper sqlExecLogMapper,
                                WfTaskMapper wfTaskMapper,
                                WfInstanceMapper wfInstanceMapper,
                                SysDeptMapper sysDeptMapper) {
        this.dataRequestMapper = dataRequestMapper;
        this.exportRecordMapper = exportRecordMapper;
        this.sqlExecLogMapper = sqlExecLogMapper;
        this.wfTaskMapper = wfTaskMapper;
        this.wfInstanceMapper = wfInstanceMapper;
        this.sysDeptMapper = sysDeptMapper;
    }

    @Override
    public DashboardStatsVO getStats(String range) {
        LoginUser loginUser = SecurityUtils.requireLoginUser();
        int days = switch (range == null ? "7d" : range.trim().toLowerCase()) {
            case "today" -> 1;
            case "30d" -> 30;
            default -> 7;
        };
        LocalDate endDate = LocalDate.now();
        LocalDate startDate = endDate.minusDays(days - 1L);
        LocalDateTime since = startDate.atStartOfDay();

        // 1. 4 项核心 KPI
        long totalRequests = dataRequestMapper.selectCount(new LambdaQueryWrapper<DataRequest>()
                .ge(DataRequest::getCreateTime, since));
        long pendingApprovals = wfTaskMapper.selectCount(new LambdaQueryWrapper<WfTask>()
                .eq(WfTask::getNodeType, FlowNode.TYPE_APPROVER)
                .eq(WfTask::getAssigneeId, loginUser.getUserId())
                .eq(WfTask::getStatus, "PENDING"));
        long exportPoolCount = wfTaskMapper.selectCount(new LambdaQueryWrapper<WfTask>()
                .eq(WfTask::getNodeType, FlowNode.TYPE_EXPORT)
                .eq(WfTask::getStatus, "PENDING"));
        long completedExports = exportRecordMapper.selectCount(new LambdaQueryWrapper<DataExportRecord>()
                .eq(DataExportRecord::getJobStatus, "SUCCESS")
                .ge(DataExportRecord::getCreateTime, since));
        long blockedSqlCount = sqlExecLogMapper.selectCount(new LambdaQueryWrapper<SqlExecLog>()
                .eq(SqlExecLog::getStatus, "BLOCKED")
                .ge(SqlExecLog::getCreateTime, since));

        List<DashboardStatsVO.KpiItem> kpis = List.of(
                new DashboardStatsVO.KpiItem("周期提数工单", totalRequests, null,
                        days == 1 ? "今日" : ("近" + days + "天"), "neutral", "全院申请量", "FileSpreadsheet", "primary"),
                new DashboardStatsVO.KpiItem("待我审批任务", pendingApprovals, null,
                        pendingApprovals > 0 ? "待处理" : "已清零", pendingApprovals > 0 ? "up" : "neutral",
                        "审批待办", "ClipboardCheck", "warning"),
                new DashboardStatsVO.KpiItem("导出池/处理中", exportPoolCount, null,
                        "已交付 " + completedExports + " 份", "up", "周期完成", "Database", "indigo"),
                new DashboardStatsVO.KpiItem("SQL 安全拦截", blockedSqlCount, null,
                        "只读网关守护", "neutral", "高危写语句拦截", "ShieldAlert", "success")
        );

        // 2. 每日趋势（visits = SQL 执行次数，orders = 提数工单数）
        List<SqlExecLog> sqlLogs = sqlExecLogMapper.selectList(new LambdaQueryWrapper<SqlExecLog>()
                .ge(SqlExecLog::getCreateTime, since));
        List<DataRequest> reqs = dataRequestMapper.selectList(new LambdaQueryWrapper<DataRequest>()
                .ge(DataRequest::getCreateTime, since));

        Map<LocalDate, Long> sqlByDay = new LinkedHashMap<>();
        Map<LocalDate, Long> reqByDay = new LinkedHashMap<>();
        int trendDays = Math.max(days, 7);
        LocalDate trendStart = endDate.minusDays(trendDays - 1L);
        for (int i = 0; i < trendDays; i++) {
            LocalDate d = trendStart.plusDays(i);
            sqlByDay.put(d, 0L);
            reqByDay.put(d, 0L);
        }
        for (SqlExecLog l : sqlLogs) {
            if (l.getCreateTime() != null) {
                LocalDate d = l.getCreateTime().toLocalDate();
                if (sqlByDay.containsKey(d)) {
                    sqlByDay.put(d, sqlByDay.get(d) + 1);
                }
            }
        }
        for (DataRequest r : reqs) {
            if (r.getCreateTime() != null) {
                LocalDate d = r.getCreateTime().toLocalDate();
                if (reqByDay.containsKey(d)) {
                    reqByDay.put(d, reqByDay.get(d) + 1);
                }
            }
        }
        DashboardStatsVO.TrendSeries trend = new DashboardStatsVO.TrendSeries();
        trend.setDates(sqlByDay.keySet().stream().map(d -> d.format(SHORT_DATE)).toList());
        trend.setVisits(new ArrayList<>(sqlByDay.values()));
        trend.setOrders(new ArrayList<>(reqByDay.values()));

        // 3. 科室申请占比（Top 6）
        Map<Long, Long> deptCountMap = reqs.stream()
                .filter(r -> r.getDeptId() != null)
                .collect(Collectors.groupingBy(DataRequest::getDeptId, Collectors.counting()));
        List<DashboardStatsVO.ChannelItem> channels = new ArrayList<>();
        if (!deptCountMap.isEmpty()) {
            Map<Long, String> deptNames = sysDeptMapper.selectBatchIds(deptCountMap.keySet()).stream()
                    .collect(Collectors.toMap(SysDept::getId, SysDept::getName, (a, b) -> a));
            deptCountMap.entrySet().stream()
                    .sorted((a, b) -> Long.compare(b.getValue(), a.getValue()))
                    .limit(6)
                    .forEach(e -> channels.add(new DashboardStatsVO.ChannelItem(
                            deptNames.getOrDefault(e.getKey(), "科室#" + e.getKey()), e.getValue())));
        } else {
            channels.add(new DashboardStatsVO.ChannelItem("暂无工单数据", 0L));
        }

        // 4. 我的待办列表（前 8 条：我的待审批 + 导出任务）
        List<WfTask> myTasks = wfTaskMapper.selectList(new LambdaQueryWrapper<WfTask>()
                .eq(WfTask::getStatus, "PENDING")
                .and(w -> w.eq(WfTask::getAssigneeId, loginUser.getUserId())
                        .or(sub -> sub.eq(WfTask::getNodeType, FlowNode.TYPE_EXPORT).isNull(WfTask::getAssigneeId)))
                .orderByDesc(WfTask::getId)
                .last("LIMIT 8"));

        List<DashboardStatsVO.TodoItem> todos = new ArrayList<>();
        if (!myTasks.isEmpty()) {
            Set<Long> instIds = myTasks.stream().map(WfTask::getInstanceId).collect(Collectors.toSet());
            Map<Long, WfInstance> instMap = wfInstanceMapper.selectBatchIds(instIds).stream()
                    .collect(Collectors.toMap(WfInstance::getId, x -> x));
            Set<Long> reqIds = instMap.values().stream().map(WfInstance::getRequestId)
                    .filter(Objects::nonNull).collect(Collectors.toSet());
            Map<Long, DataRequest> reqMap = reqIds.isEmpty() ? Map.of() :
                    dataRequestMapper.selectBatchIds(reqIds).stream().collect(Collectors.toMap(DataRequest::getId, x -> x));

            for (WfTask t : myTasks) {
                WfInstance inst = instMap.get(t.getInstanceId());
                DataRequest req = inst != null ? reqMap.get(inst.getRequestId()) : null;
                boolean isExport = FlowNode.TYPE_EXPORT.equalsIgnoreCase(t.getNodeType());
                String title = req != null ? (req.getRequestNo() + " · " + req.getTitle()) : t.getNodeName();
                String statusLabel = isExport
                        ? (t.getAssigneeId() == null ? "待认领导出" : "导出处理中")
                        : "待审批";
                todos.add(new DashboardStatsVO.TodoItem(
                        String.valueOf(t.getId()),
                        title,
                        t.getNodeName(),
                        statusLabel,
                        isExport ? "info" : "warning",
                        t.getCreateTime() != null ? t.getCreateTime().format(TIME_FMT) : "",
                        isExport ? "/export/tasks" : "/request/todo"
                ));
            }
        }

        DashboardStatsVO vo = new DashboardStatsVO();
        vo.setKpis(kpis);
        vo.setTrend(trend);
        vo.setChannels(channels);
        vo.setTodos(todos);
        return vo;
    }
}
