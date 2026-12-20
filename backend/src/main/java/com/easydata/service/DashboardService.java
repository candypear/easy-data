package com.easydata.service;

import com.easydata.vo.DashboardStatsVO;

/**
 * 工作台统计看板服务接口
 *
 * @author wzq
 * @date 2026-12-20
 */
public interface DashboardService {

    DashboardStatsVO getStats(String range);
}
