package com.easydata.controller;

import com.easydata.common.Result;
import com.easydata.service.DashboardService;
import com.easydata.vo.DashboardStatsVO;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 工作台实时统计看板接口
 *
 * @author wzq
 * @date 2026-12-20
 */
@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {

    private final DashboardService dashboardService;

    public DashboardController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    /**
     * 获取工作台统计看板（range: today / 7d / 30d）
     */
    @GetMapping("/stats")
    public Result<DashboardStatsVO> stats(
            @RequestParam(value = "range", defaultValue = "7d") String range) {
        return Result.success(dashboardService.getStats(range));
    }
}
