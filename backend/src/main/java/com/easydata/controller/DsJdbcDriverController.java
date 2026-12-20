package com.easydata.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.easydata.common.Result;
import com.easydata.service.DsJdbcDriverService;
import com.easydata.vo.JdbcDriverTemplateVO;
import com.easydata.vo.JdbcDriverVO;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * 自定义 JDBC 驱动仓库管理接口
 *
 * @author wzq
 * @date 2026-12-20
 */
@RestController
@RequestMapping("/api/jdbc-drivers")
public class DsJdbcDriverController {

    private final DsJdbcDriverService dsJdbcDriverService;

    public DsJdbcDriverController(DsJdbcDriverService dsJdbcDriverService) {
        this.dsJdbcDriverService = dsJdbcDriverService;
    }

    /**
     * 获取 5 类数据库方言默认模板
     *
     * @return 方言模板列表
     */
    @GetMapping("/templates")
    @PreAuthorize("@perm.hasAny('datasource:driver:list', 'datasource:source:list')")
    public Result<List<JdbcDriverTemplateVO>> listTemplates() {
        return Result.success(dsJdbcDriverService.listTemplates());
    }

    /**
     * 分页查询自定义 JDBC 驱动仓库
     *
     * @param page    分页参数（current、size）
     * @param dbType  方言类型，可为空
     * @param keyword 关键词，可为空
     * @param status  状态，可为空
     * @return 驱动分页结果
     */
    @GetMapping
    @PreAuthorize("@perm.hasAny('datasource:driver:list', 'datasource:source:list')")
    public Result<IPage<JdbcDriverVO>> pageDrivers(
            Page<JdbcDriverVO> page,
            @RequestParam(value = "dbType", required = false) String dbType,
            @RequestParam(value = "keyword", required = false) String keyword,
            @RequestParam(value = "status", required = false) Integer status) {
        return Result.success(dsJdbcDriverService.pageDrivers(page, dbType, keyword, status));
    }

    /**
     * 查询驱动详情
     *
     * @param id 驱动ID
     * @return 驱动视图
     */
    @GetMapping("/{id}")
    @PreAuthorize("@perm.has('datasource:driver:list')")
    public Result<JdbcDriverVO> getDriver(@PathVariable Long id) {
        return Result.success(dsJdbcDriverService.getDriverDetail(id));
    }

    /**
     * 上传一个或多个驱动 JAR 并注册驱动
     *
     * @param files         上传的 JAR 文件数组
     * @param name          驱动名称
     * @param dbType        数据库方言
     * @param driverVersion 驱动版本
     * @param driverClass   Driver 全限定类名
     * @param urlTemplate   JDBC URL 模板
     * @param defaultPort   默认端口
     * @param status        状态
     * @param remark        备注
     * @return 注册后的驱动视图
     */
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("@perm.has('datasource:driver:upload')")
    public Result<JdbcDriverVO> uploadDriver(
            @RequestParam("files") MultipartFile[] files,
            @RequestParam("name") String name,
            @RequestParam("dbType") String dbType,
            @RequestParam(value = "driverVersion", required = false) String driverVersion,
            @RequestParam(value = "driverClass", required = false) String driverClass,
            @RequestParam(value = "urlTemplate", required = false) String urlTemplate,
            @RequestParam(value = "defaultPort", required = false) Integer defaultPort,
            @RequestParam(value = "status", required = false) Integer status,
            @RequestParam(value = "remark", required = false) String remark) {
        return Result.success(dsJdbcDriverService.registerDriver(
                files, name, dbType, driverVersion, driverClass, urlTemplate, defaultPort, status, remark));
    }

    /**
     * 更新驱动信息或替换新版本 JAR
     *
     * @param id            驱动ID
     * @param files         可选新 JAR 文件数组
     * @param name          驱动名称
     * @param dbType        数据库方言
     * @param driverVersion 驱动版本
     * @param driverClass   Driver 全限定类名
     * @param urlTemplate   JDBC URL 模板
     * @param defaultPort   默认端口
     * @param status        状态
     * @param remark        备注
     * @return 更新后的驱动视图
     */
    @PutMapping(value = "/{id}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("@perm.has('datasource:driver:edit')")
    public Result<JdbcDriverVO> updateDriverMultipart(
            @PathVariable Long id,
            @RequestParam(value = "files", required = false) MultipartFile[] files,
            @RequestParam(value = "name", required = false) String name,
            @RequestParam(value = "dbType", required = false) String dbType,
            @RequestParam(value = "driverVersion", required = false) String driverVersion,
            @RequestParam(value = "driverClass", required = false) String driverClass,
            @RequestParam(value = "urlTemplate", required = false) String urlTemplate,
            @RequestParam(value = "defaultPort", required = false) Integer defaultPort,
            @RequestParam(value = "status", required = false) Integer status,
            @RequestParam(value = "remark", required = false) String remark) {
        return Result.success(dsJdbcDriverService.updateDriver(
                id, files, name, dbType, driverVersion, driverClass, urlTemplate, defaultPort, status, remark));
    }

    /**
     * 删除驱动（有数据源引用时阻断）
     *
     * @param id 驱动ID
     * @return 操作结果
     */
    @DeleteMapping("/{id}")
    @PreAuthorize("@perm.has('datasource:driver:delete')")
    public Result<Void> removeDriver(@PathVariable Long id) {
        dsJdbcDriverService.removeDriver(id);
        return Result.success();
    }
}
