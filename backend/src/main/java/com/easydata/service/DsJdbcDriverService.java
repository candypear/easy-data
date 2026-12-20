package com.easydata.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.spring.service.IService;
import com.easydata.entity.DsJdbcDriver;
import com.easydata.vo.JdbcDriverTemplateVO;
import com.easydata.vo.JdbcDriverVO;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * 自定义 JDBC 驱动仓库服务接口
 *
 * @author wzq
 * @date 2026-12-20
 */
public interface DsJdbcDriverService extends IService<DsJdbcDriver> {

    /**
     * 获取 5 类数据库方言默认模板（CACHE/MYSQL/POSTGRESQL/ORACLE/SQLSERVER）
     *
     * @return 方言模板列表
     */
    List<JdbcDriverTemplateVO> listTemplates();

    /**
     * 分页查询 JDBC 驱动仓库
     *
     * @param page    分页参数
     * @param dbType  方言类型，可为空
     * @param keyword 关键词，可为空
     * @param status  状态，可为空
     * @return 驱动分页结果
     */
    IPage<JdbcDriverVO> pageDrivers(Page<JdbcDriverVO> page, String dbType, String keyword, Integer status);

    /**
     * 查询驱动详情
     *
     * @param id 驱动ID
     * @return 驱动视图
     */
    JdbcDriverVO getDriverDetail(Long id);

    /**
     * 上传一个或多个驱动 JAR 并注册驱动（校验 .jar、大小、ZIP 魔数、SHA-256 与隔离类加载 Driver 接口）
     *
     * @param files         上传的 JAR 文件数组
     * @param name          驱动名称
     * @param dbType        数据库方言
     * @param driverVersion 驱动版本号
     * @param driverClass   Driver 全限定类名
     * @param urlTemplate   JDBC URL 模板
     * @param defaultPort   默认端口
     * @param status        状态
     * @param remark        备注
     * @return 注册后的驱动视图
     */
    JdbcDriverVO registerDriver(MultipartFile[] files,
                                String name,
                                String dbType,
                                String driverVersion,
                                String driverClass,
                                String urlTemplate,
                                Integer defaultPort,
                                Integer status,
                                String remark);

    /**
     * 更新驱动元信息或替换上传新版本 JAR（自动回收旧类加载器并重建引用连接池）
     *
     * @param id            驱动ID
     * @param files         可选新 JAR 文件数组
     * @param name          驱动名称
     * @param dbType        方言类型
     * @param driverVersion 版本号
     * @param driverClass   驱动类名
     * @param urlTemplate   URL 模板
     * @param defaultPort   默认端口
     * @param status        状态
     * @param remark        备注
     * @return 更新后的驱动视图
     */
    JdbcDriverVO updateDriver(Long id,
                              MultipartFile[] files,
                              String name,
                              String dbType,
                              String driverVersion,
                              String driverClass,
                              String urlTemplate,
                              Integer defaultPort,
                              Integer status,
                              String remark);

    /**
     * 删除驱动（若仍有数据源引用则阻断）
     *
     * @param id 驱动ID
     */
    void removeDriver(Long id);
}
