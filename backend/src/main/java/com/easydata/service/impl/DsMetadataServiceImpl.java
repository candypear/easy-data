package com.easydata.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.easydata.common.ResultCode;
import com.easydata.datasource.DatasourcePoolManager;
import com.easydata.dto.TablePinDTO;
import com.easydata.entity.DsColumnMeta;
import com.easydata.entity.DsDatasource;
import com.easydata.entity.DsJdbcDriver;
import com.easydata.entity.DsTableMeta;
import com.easydata.entity.DsTablePin;
import com.easydata.exception.BusinessException;
import com.easydata.mapper.DsColumnMetaMapper;
import com.easydata.mapper.DsDatasourceMapper;
import com.easydata.mapper.DsJdbcDriverMapper;
import com.easydata.mapper.DsTableMetaMapper;
import com.easydata.mapper.DsTablePinMapper;
import com.easydata.metadata.MetadataFetcher;
import com.easydata.metadata.MetadataFetcherRegistry;
import com.easydata.security.LoginUser;
import com.easydata.security.SecurityUtils;
import com.easydata.service.DsDatasourceService;
import com.easydata.service.DsMetadataService;
import com.easydata.service.SysAuditLogService;
import com.easydata.vo.ColumnMetaVO;
import com.easydata.vo.MetadataSyncVO;
import com.easydata.vo.TableColumnsVO;
import com.easydata.vo.TableMetaVO;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.sql.Connection;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * 分层懒加载元数据同步与检索服务实现类
 *
 * @author wzq
 * @date 2026-12-20
 */
@Service
public class DsMetadataServiceImpl implements DsMetadataService {

    private static final Logger log = LoggerFactory.getLogger(DsMetadataServiceImpl.class);
    private static final int MAX_SEARCH_LIMIT = 50;

    private final DsDatasourceMapper dsDatasourceMapper;
    private final DsJdbcDriverMapper dsJdbcDriverMapper;
    private final DsTableMetaMapper dsTableMetaMapper;
    private final DsTablePinMapper dsTablePinMapper;
    private final DsColumnMetaMapper dsColumnMetaMapper;
    private final DsDatasourceService dsDatasourceService;
    private final DatasourcePoolManager poolManager;
    private final MetadataFetcherRegistry fetcherRegistry;
    private final SysAuditLogService sysAuditLogService;
    private final ObjectMapper objectMapper;

    public DsMetadataServiceImpl(DsDatasourceMapper dsDatasourceMapper,
                                 DsJdbcDriverMapper dsJdbcDriverMapper,
                                 DsTableMetaMapper dsTableMetaMapper,
                                 DsTablePinMapper dsTablePinMapper,
                                 DsColumnMetaMapper dsColumnMetaMapper,
                                 DsDatasourceService dsDatasourceService,
                                 DatasourcePoolManager poolManager,
                                 MetadataFetcherRegistry fetcherRegistry,
                                 SysAuditLogService sysAuditLogService,
                                 ObjectMapper objectMapper) {
        this.dsDatasourceMapper = dsDatasourceMapper;
        this.dsJdbcDriverMapper = dsJdbcDriverMapper;
        this.dsTableMetaMapper = dsTableMetaMapper;
        this.dsTablePinMapper = dsTablePinMapper;
        this.dsColumnMetaMapper = dsColumnMetaMapper;
        this.dsDatasourceService = dsDatasourceService;
        this.poolManager = poolManager;
        this.fetcherRegistry = fetcherRegistry;
        this.sysAuditLogService = sysAuditLogService;
        this.objectMapper = objectMapper;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public MetadataSyncVO syncMetadata(Long datasourceId) {
        long start = System.currentTimeMillis();
        DsContext ctx = loadContext(datasourceId);
        String syncMode = StringUtils.hasText(ctx.ds.getMetaSyncMode())
                ? ctx.ds.getMetaSyncMode().trim().toUpperCase() : "LAZY_INDEX";
        String batchId = "sync_" + UUID.randomUUID().toString().replace("-", "").substring(0, 12);

        if ("ON_DEMAND".equals(syncMode)) {
            updateLastSyncTime(datasourceId);
            MetadataSyncVO vo = new MetadataSyncVO();
            vo.setSyncMode(syncMode);
            vo.setSyncBatchId(batchId);
            vo.setTableCount(0);
            vo.setColumnCount(0);
            vo.setDurationMs(System.currentTimeMillis() - start);
            vo.setMessage("当前数据源为 ON_DEMAND 按需搜索模式，跳过全库扫描；搜索与展开单表时实时拉取并懒缓存");
            return vo;
        }

        MetaFilter filter = parseMetaFilter(ctx.ds.getMetaFilterJson());
        List<MetadataFetcher.TableInfo> fetchedTables = new ArrayList<>();
        int totalColumns = 0;

        try (Connection conn = poolManager.getConnection(datasourceId)) {
            if (!filter.schemas.isEmpty()) {
                for (String schema : filter.schemas) {
                    fetchedTables.addAll(ctx.fetcher.fetchTables(conn, ctx.ds, schema, null, 0));
                }
            } else {
                fetchedTables.addAll(ctx.fetcher.fetchTables(conn, ctx.ds, null, null, 0));
            }

            List<MetadataFetcher.TableInfo> filteredTables = new ArrayList<>();
            for (MetadataFetcher.TableInfo ti : fetchedTables) {
                if (matchesPrefix(ti.getTableName(), filter.tablePrefixes)) {
                    filteredTables.add(ti);
                }
            }

            // 增量 Upsert 表索引，保留既有列缓存标记（LAZY_INDEX 不扫全量列）
            List<DsTableMeta> existingList = dsTableMetaMapper.selectList(
                    new LambdaQueryWrapper<DsTableMeta>().eq(DsTableMeta::getDatasourceId, datasourceId));
            Map<String, DsTableMeta> existingMap = new HashMap<>();
            for (DsTableMeta tm : existingList) {
                existingMap.put(tableKey(tm.getSchemaName(), tm.getTableName()), tm);
            }

            List<DsTableMeta> syncedEntities = new ArrayList<>();
            for (MetadataFetcher.TableInfo ti : filteredTables) {
                String key = tableKey(ti.getSchemaName(), ti.getTableName());
                DsTableMeta existing = existingMap.get(key);
                if (existing != null) {
                    existing.setTableType(ti.getTableType());
                    existing.setTableComment(ti.getTableComment());
                    existing.setSyncBatchId(batchId);
                    dsTableMetaMapper.updateById(existing);
                    syncedEntities.add(existing);
                } else {
                    DsTableMeta created = new DsTableMeta();
                    created.setDatasourceId(datasourceId);
                    created.setSchemaName(ti.getSchemaName());
                    created.setTableName(ti.getTableName());
                    created.setTableType(ti.getTableType());
                    created.setTableComment(ti.getTableComment());
                    created.setColsSynced(0);
                    created.setSyncBatchId(batchId);
                    dsTableMetaMapper.insert(created);
                    syncedEntities.add(created);
                }
            }

            // 仅 FULL 模式才全量同步所有表的字段
            if ("FULL".equals(syncMode)) {
                for (DsTableMeta tm : syncedEntities) {
                    List<MetadataFetcher.ColumnInfo> cols = ctx.fetcher.fetchColumns(
                            conn, ctx.ds, tm.getSchemaName(), tm.getTableName());
                    replaceColumnsCache(tm, cols);
                    totalColumns += cols.size();
                }
            }
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            throw new BusinessException("同步元数据失败：" + e.getMessage());
        }

        updateLastSyncTime(datasourceId);
        long duration = System.currentTimeMillis() - start;
        Long countVal = dsTableMetaMapper.selectCount(
                new LambdaQueryWrapper<DsTableMeta>().eq(DsTableMeta::getDatasourceId, datasourceId));
        int tableCount = countVal == null ? 0 : countVal.intValue();

        sysAuditLogService.record("DATASOURCE", "SYNC_METADATA", "DATASOURCE", String.valueOf(datasourceId),
                Map.of("syncMode", syncMode, "tableCount", tableCount, "columnCount", totalColumns, "durationMs", duration),
                "SUCCESS", null);

        MetadataSyncVO vo = new MetadataSyncVO();
        vo.setSyncMode(syncMode);
        vo.setSyncBatchId(batchId);
        vo.setTableCount(tableCount);
        vo.setColumnCount(totalColumns);
        vo.setDurationMs(duration);
        vo.setMessage("FULL".equals(syncMode)
                ? "全量同步完成：共 " + tableCount + " 张表、" + totalColumns + " 个字段"
                : "表索引同步完成（LAZY_INDEX）：共 " + tableCount + " 张表，字段将在展开单表时懒加载");
        return vo;
    }

    @Override
    public List<String> listSchemas(Long datasourceId) {
        LoginUser loginUser = SecurityUtils.requireLoginUser();
        dsDatasourceService.assertUserCanAccess(loginUser, datasourceId, "workbench");
        DsContext ctx = loadContext(datasourceId);

        MetaFilter filter = parseMetaFilter(ctx.ds.getMetaFilterJson());
        if (!filter.schemas.isEmpty()) {
            return new ArrayList<>(filter.schemas);
        }

        if (!"ON_DEMAND".equalsIgnoreCase(ctx.ds.getMetaSyncMode())) {
            List<DsTableMeta> cached = dsTableMetaMapper.selectList(
                    new LambdaQueryWrapper<DsTableMeta>()
                            .select(DsTableMeta::getSchemaName)
                            .eq(DsTableMeta::getDatasourceId, datasourceId)
                            .groupBy(DsTableMeta::getSchemaName)
                            .orderByAsc(DsTableMeta::getSchemaName));
            if (!cached.isEmpty()) {
                List<String> schemas = new ArrayList<>();
                for (DsTableMeta tm : cached) {
                    if (StringUtils.hasText(tm.getSchemaName())) {
                        schemas.add(tm.getSchemaName());
                    }
                }
                if (!schemas.isEmpty()) {
                    return schemas;
                }
            }
        }

        try (Connection conn = poolManager.getConnection(datasourceId)) {
            return ctx.fetcher.fetchSchemas(conn, ctx.ds);
        } catch (Exception e) {
            throw new BusinessException("读取 Schema 列表失败：" + e.getMessage());
        }
    }

    @Override
    public List<TableMetaVO> listTables(Long datasourceId, String mode, String schema, String keyword, Integer limit) {
        LoginUser loginUser = SecurityUtils.requireLoginUser();
        dsDatasourceService.assertUserCanAccess(loginUser, datasourceId, "workbench");
        DsContext ctx = loadContext(datasourceId);

        String effectiveMode = StringUtils.hasText(mode) ? mode.trim().toLowerCase() : "pinned";
        int effectiveLimit = (limit == null || limit <= 0) ? MAX_SEARCH_LIMIT : Math.min(limit, MAX_SEARCH_LIMIT);

        Map<String, DsTablePin> pinMap = loadVisiblePinsMap(datasourceId, loginUser.getUserId());

        if ("pinned".equals(effectiveMode)) {
            return listPinnedTables(datasourceId, schema, loginUser.getUserId());
        }
        if ("recent".equals(effectiveMode)) {
            return listRecentTables(datasourceId, schema, pinMap);
        }

        // search 模式：严格限制 Top 50，避免大库全量下发
        boolean onDemand = "ON_DEMAND".equalsIgnoreCase(ctx.ds.getMetaSyncMode());
        long cachedCount = onDemand ? 0 : dsTableMetaMapper.selectCount(
                new LambdaQueryWrapper<DsTableMeta>().eq(DsTableMeta::getDatasourceId, datasourceId));

        if (onDemand || cachedCount == 0) {
            try (Connection conn = poolManager.getConnection(datasourceId)) {
                List<MetadataFetcher.TableInfo> liveTables = ctx.fetcher.fetchTables(
                        conn, ctx.ds, schema, keyword, effectiveLimit);
                List<TableMetaVO> result = new ArrayList<>();
                for (MetadataFetcher.TableInfo ti : liveTables) {
                    TableMetaVO vo = new TableMetaVO();
                    vo.setSchemaName(ti.getSchemaName());
                    vo.setTableName(ti.getTableName());
                    vo.setFullName(formatFullName(ti.getSchemaName(), ti.getTableName()));
                    vo.setTableType(ti.getTableType());
                    vo.setTableComment(ti.getTableComment());
                    vo.setColsSynced(false);
                    attachPinInfo(vo, pinMap.get(tableKey(ti.getSchemaName(), ti.getTableName())));
                    result.add(vo);
                }
                return result;
            } catch (Exception e) {
                throw new BusinessException("远程搜索数据表失败：" + e.getMessage());
            }
        }

        LambdaQueryWrapper<DsTableMeta> wrapper = new LambdaQueryWrapper<DsTableMeta>()
                .eq(DsTableMeta::getDatasourceId, datasourceId);
        if (StringUtils.hasText(schema)) {
            wrapper.eq(DsTableMeta::getSchemaName, schema.trim());
        }
        if (StringUtils.hasText(keyword)) {
            String kw = keyword.trim();
            wrapper.and(w -> w.like(DsTableMeta::getTableName, kw).or().like(DsTableMeta::getTableComment, kw));
        }
        wrapper.orderByAsc(DsTableMeta::getSchemaName)
                .orderByAsc(DsTableMeta::getTableName)
                .last("LIMIT " + effectiveLimit);
        List<DsTableMeta> hits = dsTableMetaMapper.selectList(wrapper);
        List<TableMetaVO> result = new ArrayList<>();
        for (DsTableMeta tm : hits) {
            result.add(toTableMetaVO(tm, pinMap.get(tableKey(tm.getSchemaName(), tm.getTableName()))));
        }
        return result;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public List<TableColumnsVO> listColumns(Long datasourceId, String tablesParam, Boolean forceRefresh) {
        LoginUser loginUser = SecurityUtils.requireLoginUser();
        dsDatasourceService.assertUserCanAccess(loginUser, datasourceId, "workbench");
        if (!StringUtils.hasText(tablesParam)) {
            return new ArrayList<>();
        }
        DsContext ctx = loadContext(datasourceId);
        boolean refresh = Boolean.TRUE.equals(forceRefresh);

        String[] rawTokens = tablesParam.split(",");
        List<TableColumnsVO> result = new ArrayList<>();
        Connection sharedConn = null;

        try {
            for (String rawToken : rawTokens) {
                if (!StringUtils.hasText(rawToken)) {
                    continue;
                }
                String token = rawToken.trim();
                String schemaName = "";
                String tableName = token;
                int dotIdx = token.lastIndexOf('.');
                if (dotIdx > 0 && dotIdx < token.length() - 1) {
                    schemaName = token.substring(0, dotIdx).trim();
                    tableName = token.substring(dotIdx + 1).trim();
                } else if ("MYSQL".equalsIgnoreCase(ctx.dbType)) {
                    schemaName = ctx.ds.getDatabaseOrNs() == null ? "" : ctx.ds.getDatabaseOrNs().trim();
                } else if ("CACHE".equalsIgnoreCase(ctx.dbType)) {
                    schemaName = "SQLUser";
                }

                DsTableMeta tableMeta = findOrCreateTableMeta(datasourceId, schemaName, tableName);
                boolean hitCache = !refresh && Integer.valueOf(1).equals(tableMeta.getColsSynced());

                List<DsColumnMeta> cachedColumns;
                if (hitCache) {
                    cachedColumns = dsColumnMetaMapper.selectList(new LambdaQueryWrapper<DsColumnMeta>()
                            .eq(DsColumnMeta::getTableMetaId, tableMeta.getId())
                            .orderByAsc(DsColumnMeta::getOrdinalPosition));
                    if (cachedColumns.isEmpty()) {
                        hitCache = false;
                    }
                } else {
                    cachedColumns = Collections.emptyList();
                }

                List<ColumnMetaVO> colVOs = new ArrayList<>();
                if (hitCache) {
                    for (DsColumnMeta cm : cachedColumns) {
                        colVOs.add(toColumnMetaVO(cm));
                    }
                } else {
                    // 首次展开单表：按需懒抓该表字段并回填 ds_column_meta 缓存
                    if (sharedConn == null) {
                        sharedConn = poolManager.getConnection(datasourceId);
                    }
                    List<MetadataFetcher.ColumnInfo> fetched = ctx.fetcher.fetchColumns(
                            sharedConn, ctx.ds, tableMeta.getSchemaName(), tableMeta.getTableName());
                    List<DsColumnMeta> savedCols = replaceColumnsCache(tableMeta, fetched);
                    for (DsColumnMeta cm : savedCols) {
                        colVOs.add(toColumnMetaVO(cm));
                    }
                }

                TableColumnsVO tableVO = new TableColumnsVO();
                tableVO.setSchemaName(tableMeta.getSchemaName());
                tableVO.setTableName(tableMeta.getTableName());
                tableVO.setFullName(formatFullName(tableMeta.getSchemaName(), tableMeta.getTableName()));
                tableVO.setTableComment(tableMeta.getTableComment());
                tableVO.setFromCache(hitCache);
                tableVO.setColumns(colVOs);
                result.add(tableVO);
            }
            return result;
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.warn("懒加载表字段失败 dsId={}, tables={}: {}", datasourceId, tablesParam, e.getMessage());
            throw new BusinessException("读取数据表字段失败：" + e.getMessage());
        } finally {
            if (sharedConn != null) {
                try {
                    sharedConn.close();
                } catch (Exception ignored) {
                }
            }
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public TableMetaVO pinTable(Long datasourceId, TablePinDTO dto) {
        LoginUser loginUser = SecurityUtils.requireLoginUser();
        dsDatasourceService.assertUserCanAccess(loginUser, datasourceId, "workbench");

        String scope = StringUtils.hasText(dto.getScope()) ? dto.getScope().trim().toUpperCase() : "PERSONAL";
        if (!"PERSONAL".equals(scope) && !"GLOBAL".equals(scope)) {
            throw new BusinessException("星标范围仅支持 PERSONAL 或 GLOBAL");
        }
        if ("GLOBAL".equals(scope) && !loginUser.hasPermission("datasource:source:edit")) {
            throw new BusinessException(ResultCode.FORBIDDEN.getCode(), "仅管理员可维护全局推荐常用表");
        }
        Long ownerUserId = "GLOBAL".equals(scope) ? 0L : loginUser.getUserId();
        String schema = dto.getSchemaName() == null ? "" : dto.getSchemaName().trim();
        String table = dto.getTableName().trim();

        DsTablePin existing = dsTablePinMapper.selectOne(new LambdaQueryWrapper<DsTablePin>()
                .eq(DsTablePin::getDatasourceId, datasourceId)
                .eq(DsTablePin::getSchemaName, schema)
                .eq(DsTablePin::getTableName, table)
                .eq(DsTablePin::getScope, scope)
                .eq(DsTablePin::getUserId, ownerUserId));
        if (existing == null) {
            existing = new DsTablePin();
            existing.setDatasourceId(datasourceId);
            existing.setSchemaName(schema);
            existing.setTableName(table);
            existing.setScope(scope);
            existing.setUserId(ownerUserId);
            existing.setSortNo(0);
            dsTablePinMapper.insert(existing);
        }

        DsTableMeta tm = dsTableMetaMapper.selectOne(new LambdaQueryWrapper<DsTableMeta>()
                .eq(DsTableMeta::getDatasourceId, datasourceId)
                .eq(DsTableMeta::getSchemaName, schema)
                .eq(DsTableMeta::getTableName, table));
        if (tm != null) {
            return toTableMetaVO(tm, existing);
        }
        TableMetaVO vo = new TableMetaVO();
        vo.setSchemaName(schema);
        vo.setTableName(table);
        vo.setFullName(formatFullName(schema, table));
        vo.setTableType("TABLE");
        vo.setColsSynced(false);
        attachPinInfo(vo, existing);
        return vo;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void unpinTable(Long datasourceId, Long pinId) {
        LoginUser loginUser = SecurityUtils.requireLoginUser();
        DsTablePin pin = dsTablePinMapper.selectById(pinId);
        if (pin == null || !datasourceId.equals(pin.getDatasourceId())) {
            return;
        }
        if ("GLOBAL".equalsIgnoreCase(pin.getScope())) {
            if (!loginUser.hasPermission("datasource:source:edit")) {
                throw new BusinessException(ResultCode.FORBIDDEN.getCode(), "仅管理员可取消全局推荐常用表");
            }
        } else if (!loginUser.isSuperAdmin() && !loginUser.getUserId().equals(pin.getUserId())) {
            throw new BusinessException(ResultCode.FORBIDDEN.getCode(), "无权操作他人星标表");
        }
        dsTablePinMapper.deleteById(pinId);
    }

    private List<TableMetaVO> listPinnedTables(Long datasourceId, String schema, Long userId) {
        LambdaQueryWrapper<DsTablePin> wrapper = new LambdaQueryWrapper<DsTablePin>()
                .eq(DsTablePin::getDatasourceId, datasourceId)
                .and(w -> w.eq(DsTablePin::getScope, "GLOBAL")
                        .or(p -> p.eq(DsTablePin::getScope, "PERSONAL").eq(DsTablePin::getUserId, userId)));
        if (StringUtils.hasText(schema)) {
            wrapper.eq(DsTablePin::getSchemaName, schema.trim());
        }
        wrapper.orderByAsc(DsTablePin::getScope)
                .orderByAsc(DsTablePin::getSortNo)
                .orderByDesc(DsTablePin::getCreateTime);
        List<DsTablePin> pins = dsTablePinMapper.selectList(wrapper);
        if (pins.isEmpty()) {
            return new ArrayList<>();
        }
        Map<String, DsTableMeta> metaMap = new HashMap<>();
        List<DsTableMeta> metas = dsTableMetaMapper.selectList(
                new LambdaQueryWrapper<DsTableMeta>().eq(DsTableMeta::getDatasourceId, datasourceId));
        for (DsTableMeta tm : metas) {
            metaMap.put(tableKey(tm.getSchemaName(), tm.getTableName()), tm);
        }
        List<TableMetaVO> result = new ArrayList<>();
        Set<String> dedup = new HashSet<>();
        for (DsTablePin pin : pins) {
            String key = tableKey(pin.getSchemaName(), pin.getTableName());
            if (!dedup.add(key)) {
                continue;
            }
            DsTableMeta tm = metaMap.get(key);
            if (tm != null) {
                result.add(toTableMetaVO(tm, pin));
            } else {
                TableMetaVO vo = new TableMetaVO();
                vo.setSchemaName(pin.getSchemaName());
                vo.setTableName(pin.getTableName());
                vo.setFullName(formatFullName(pin.getSchemaName(), pin.getTableName()));
                vo.setTableType("TABLE");
                vo.setTableComment("");
                vo.setColsSynced(false);
                attachPinInfo(vo, pin);
                result.add(vo);
            }
        }
        return result;
    }

    private List<TableMetaVO> listRecentTables(Long datasourceId, String schema, Map<String, DsTablePin> pinMap) {
        LambdaQueryWrapper<DsTableMeta> wrapper = new LambdaQueryWrapper<DsTableMeta>()
                .eq(DsTableMeta::getDatasourceId, datasourceId)
                .eq(DsTableMeta::getColsSynced, 1);
        if (StringUtils.hasText(schema)) {
            wrapper.eq(DsTableMeta::getSchemaName, schema.trim());
        }
        wrapper.orderByDesc(DsTableMeta::getColsSyncTime).last("LIMIT 20");
        List<DsTableMeta> recent = dsTableMetaMapper.selectList(wrapper);
        List<TableMetaVO> result = new ArrayList<>();
        for (DsTableMeta tm : recent) {
            result.add(toTableMetaVO(tm, pinMap.get(tableKey(tm.getSchemaName(), tm.getTableName()))));
        }
        return result;
    }

    private Map<String, DsTablePin> loadVisiblePinsMap(Long datasourceId, Long userId) {
        List<DsTablePin> pins = dsTablePinMapper.selectList(new LambdaQueryWrapper<DsTablePin>()
                .eq(DsTablePin::getDatasourceId, datasourceId)
                .and(w -> w.eq(DsTablePin::getScope, "GLOBAL")
                        .or(p -> p.eq(DsTablePin::getScope, "PERSONAL").eq(DsTablePin::getUserId, userId))));
        Map<String, DsTablePin> map = new HashMap<>();
        for (DsTablePin pin : pins) {
            String key = tableKey(pin.getSchemaName(), pin.getTableName());
            // 个人星标覆盖展示优先，方便个人取消星标
            if (!map.containsKey(key) || "PERSONAL".equalsIgnoreCase(pin.getScope())) {
                map.put(key, pin);
            }
        }
        return map;
    }

    private DsTableMeta findOrCreateTableMeta(Long datasourceId, String schemaName, String tableName) {
        DsTableMeta tm = dsTableMetaMapper.selectOne(new LambdaQueryWrapper<DsTableMeta>()
                .eq(DsTableMeta::getDatasourceId, datasourceId)
                .eq(DsTableMeta::getSchemaName, schemaName)
                .eq(DsTableMeta::getTableName, tableName));
        if (tm != null) {
            return tm;
        }
        tm = new DsTableMeta();
        tm.setDatasourceId(datasourceId);
        tm.setSchemaName(schemaName);
        tm.setTableName(tableName);
        tm.setTableType("TABLE");
        tm.setTableComment("");
        tm.setColsSynced(0);
        dsTableMetaMapper.insert(tm);
        return tm;
    }

    private List<DsColumnMeta> replaceColumnsCache(DsTableMeta tableMeta, List<MetadataFetcher.ColumnInfo> fetched) {
        dsColumnMetaMapper.delete(new LambdaQueryWrapper<DsColumnMeta>()
                .eq(DsColumnMeta::getTableMetaId, tableMeta.getId()));
        List<DsColumnMeta> saved = new ArrayList<>();
        for (MetadataFetcher.ColumnInfo ci : fetched) {
            DsColumnMeta cm = new DsColumnMeta();
            cm.setTableMetaId(tableMeta.getId());
            cm.setDatasourceId(tableMeta.getDatasourceId());
            cm.setColumnName(ci.getColumnName());
            cm.setDataType(ci.getDataType());
            cm.setColumnSize(ci.getColumnSize());
            cm.setNullable(ci.isNullable() ? 1 : 0);
            cm.setIsPrimaryKey(ci.isPrimaryKey() ? 1 : 0);
            cm.setRefTargetTable(ci.getRefTargetTable());
            cm.setOrdinalPosition(ci.getOrdinalPosition());
            cm.setColumnComment(ci.getColumnComment());
            dsColumnMetaMapper.insert(cm);
            saved.add(cm);
        }
        tableMeta.setColsSynced(1);
        tableMeta.setColsSyncTime(LocalDateTime.now());
        dsTableMetaMapper.updateById(tableMeta);
        return saved;
    }

    private void updateLastSyncTime(Long datasourceId) {
        dsDatasourceMapper.update(null, new LambdaUpdateWrapper<DsDatasource>()
                .eq(DsDatasource::getId, datasourceId)
                .set(DsDatasource::getLastSyncTime, LocalDateTime.now()));
    }

    private DsContext loadContext(Long datasourceId) {
        DsDatasource ds = dsDatasourceMapper.selectById(datasourceId);
        if (ds == null) {
            throw new BusinessException(ResultCode.NOT_FOUND.getCode(), "数据源不存在");
        }
        DsJdbcDriver driver = dsJdbcDriverMapper.selectById(ds.getDriverId());
        if (driver == null) {
            throw new BusinessException("关联驱动不存在");
        }
        return new DsContext(ds, driver.getDbType(), fetcherRegistry.resolve(driver.getDbType()));
    }

    private MetaFilter parseMetaFilter(String json) {
        MetaFilter filter = new MetaFilter();
        if (!StringUtils.hasText(json)) {
            return filter;
        }
        try {
            JsonNode root = objectMapper.readTree(json);
            JsonNode schemasNode = root.get("schemas");
            if (schemasNode != null && schemasNode.isArray()) {
                for (JsonNode n : schemasNode) {
                    if (n.isTextual() && StringUtils.hasText(n.asText())) {
                        filter.schemas.add(n.asText().trim());
                    }
                }
            }
            JsonNode prefixesNode = root.get("tablePrefixes");
            if (prefixesNode != null && prefixesNode.isArray()) {
                for (JsonNode n : prefixesNode) {
                    if (n.isTextual() && StringUtils.hasText(n.asText())) {
                        filter.tablePrefixes.add(n.asText().trim().toUpperCase());
                    }
                }
            }
        } catch (Exception ignored) {
        }
        return filter;
    }

    private boolean matchesPrefix(String tableName, List<String> prefixes) {
        if (prefixes.isEmpty()) {
            return true;
        }
        String upper = tableName == null ? "" : tableName.toUpperCase();
        for (String p : prefixes) {
            if (upper.startsWith(p)) {
                return true;
            }
        }
        return false;
    }

    private TableMetaVO toTableMetaVO(DsTableMeta tm, DsTablePin pin) {
        TableMetaVO vo = new TableMetaVO();
        vo.setId(tm.getId());
        vo.setSchemaName(tm.getSchemaName());
        vo.setTableName(tm.getTableName());
        vo.setFullName(formatFullName(tm.getSchemaName(), tm.getTableName()));
        vo.setTableType(tm.getTableType());
        vo.setTableComment(tm.getTableComment() == null ? "" : tm.getTableComment());
        vo.setColsSynced(Integer.valueOf(1).equals(tm.getColsSynced()));
        vo.setColsSyncTime(tm.getColsSyncTime());
        attachPinInfo(vo, pin);
        return vo;
    }

    private void attachPinInfo(TableMetaVO vo, DsTablePin pin) {
        vo.setPinned(pin != null);
        vo.setPinId(pin == null ? null : pin.getId());
        vo.setPinScope(pin == null ? null : pin.getScope());
    }

    private ColumnMetaVO toColumnMetaVO(DsColumnMeta cm) {
        ColumnMetaVO vo = new ColumnMetaVO();
        vo.setColumnName(cm.getColumnName());
        vo.setDataType(cm.getDataType());
        vo.setColumnSize(cm.getColumnSize());
        vo.setNullable(Integer.valueOf(1).equals(cm.getNullable()));
        vo.setPrimaryKey(Integer.valueOf(1).equals(cm.getIsPrimaryKey()));
        vo.setRefTargetTable(cm.getRefTargetTable());
        vo.setOrdinalPosition(cm.getOrdinalPosition());
        vo.setColumnComment(cm.getColumnComment() == null ? "" : cm.getColumnComment());
        return vo;
    }

    private String formatFullName(String schema, String table) {
        return StringUtils.hasText(schema) ? schema + "." + table : table;
    }

    private String tableKey(String schema, String table) {
        return ((schema == null ? "" : schema.trim()) + "." + (table == null ? "" : table.trim())).toUpperCase();
    }

    private static class DsContext {
        private final DsDatasource ds;
        private final String dbType;
        private final MetadataFetcher fetcher;

        private DsContext(DsDatasource ds, String dbType, MetadataFetcher fetcher) {
            this.ds = ds;
            this.dbType = dbType;
            this.fetcher = fetcher;
        }
    }

    private static class MetaFilter {
        private final Set<String> schemas = new LinkedHashSet<>();
        private final List<String> tablePrefixes = new ArrayList<>();
    }
}
