package com.easydata.service;

import com.easydata.dto.TablePinDTO;
import com.easydata.vo.MetadataSyncVO;
import com.easydata.vo.TableColumnsVO;
import com.easydata.vo.TableMetaVO;

import java.util.List;

/**
 * 分层懒加载元数据同步与检索服务接口
 *
 * @author wzq
 * @date 2026-12-20
 */
public interface DsMetadataService {

    /**
     * 按数据源 meta_sync_mode（LAZY_INDEX / ON_DEMAND / FULL）执行元数据同步
     *
     * @param datasourceId 数据源ID
     * @return 同步统计结果
     */
    MetadataSyncVO syncMetadata(Long datasourceId);

    /**
     * 获取当前数据源可见的 Schema / 命名空间列表
     *
     * @param datasourceId 数据源ID
     * @return Schema 名称列表
     */
    List<String> listSchemas(Long datasourceId);

    /**
     * 分层拉取表清单（pinned-常用星标 / recent-最近使用 / search-远程或缓存搜表 Top 50）
     *
     * @param datasourceId 数据源ID
     * @param mode         视图模式：pinned / recent / search
     * @param schema       可选 Schema 筛选
     * @param keyword      搜索关键词（search 模式使用）
     * @param limit        返回上限（默认 50，最大 50）
     * @return 表索引视图列表
     */
    List<TableMetaVO> listTables(Long datasourceId, String mode, String schema, String keyword, Integer limit);

    /**
     * 单表或批量懒加载字段列表（未缓存时实时单表抓取并回填 ds_column_meta）
     *
     * @param datasourceId 数据源ID
     * @param tablesParam  逗号分隔的表名清单，如 Schema.T1,Schema.T2 或 T1
     * @param forceRefresh 是否强制穿透缓存重新抓取
     * @return 各表字段明细列表
     */
    List<TableColumnsVO> listColumns(Long datasourceId, String tablesParam, Boolean forceRefresh);

    /**
     * 新增常用/星标表（PERSONAL 个人收藏或 GLOBAL 管理员推荐）
     *
     * @param datasourceId 数据源ID
     * @param dto          星标入参
     * @return 星标后的表视图
     */
    TableMetaVO pinTable(Long datasourceId, TablePinDTO dto);

    /**
     * 取消常用/星标表
     *
     * @param datasourceId 数据源ID
     * @param pinId        星标记录ID
     */
    void unpinTable(Long datasourceId, Long pinId);
}
