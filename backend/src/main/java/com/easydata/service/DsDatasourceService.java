package com.easydata.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.spring.service.IService;
import com.easydata.dto.DatasourceGrantsSaveDTO;
import com.easydata.dto.DatasourceSaveDTO;
import com.easydata.dto.DatasourceTestDraftDTO;
import com.easydata.entity.DsDatasource;
import com.easydata.security.LoginUser;
import com.easydata.vo.DatasourceGrantVO;
import com.easydata.vo.DatasourceTestVO;
import com.easydata.vo.DatasourceVO;

import java.util.List;

/**
 * 数据源配置与授权服务接口
 *
 * @author wzq
 * @date 2026-12-20
 */
public interface DsDatasourceService extends IService<DsDatasource> {

    /**
     * 分页查询数据源列表（密码字段永不返回）
     *
     * @param page    分页参数
     * @param keyword 关键词，可为空
     * @param envTag  环境标签，可为空
     * @param dbType  方言类型，可为空
     * @param status  状态，可为空
     * @return 数据源分页结果
     */
    IPage<DatasourceVO> pageDatasources(Page<DatasourceVO> page,
                                        String keyword,
                                        String envTag,
                                        String dbType,
                                        Integer status);

    /**
     * 获取当前用户可用的启用数据源列表
     *
     * @param scene 使用场景：request-提单选择 workbench-工作台连接
     * @return 可用数据源列表
     */
    List<DatasourceVO> listAvailableDatasources(String scene);

    /**
     * 查询数据源详情（密码字段永不回显）
     *
     * @param id 数据源ID
     * @return 数据源视图
     */
    DatasourceVO getDatasourceDetail(Long id);

    /**
     * 新增数据源（AES-256-GCM 加密密码）
     *
     * @param dto 新增入参
     * @return 数据源视图
     */
    DatasourceVO saveDatasource(DatasourceSaveDTO dto);

    /**
     * 编辑数据源（密码留空表示不修改，自动重建连接池）
     *
     * @param id  数据源ID
     * @param dto 编辑入参
     * @return 数据源视图
     */
    DatasourceVO updateDatasource(Long id, DatasourceSaveDTO dto);

    /**
     * 逻辑删除数据源并优雅关闭连接池
     *
     * @param id 数据源ID
     */
    void removeDatasource(Long id);

    /**
     * 实时测试已保存数据源的连通性
     *
     * @param id 数据源ID
     * @return 测试结果
     */
    DatasourceTestVO testSavedDatasource(Long id);

    /**
     * 保存前用表单参数实时测试连通性
     *
     * @param dto 表单参数
     * @return 测试结果
     */
    DatasourceTestVO testDraftDatasource(DatasourceTestDraftDTO dto);

    /**
     * 查询数据源授权配置列表
     *
     * @param datasourceId 数据源ID
     * @return 授权配置列表
     */
    List<DatasourceGrantVO> listGrants(Long datasourceId);

    /**
     * 覆盖保存数据源授权配置
     *
     * @param datasourceId 数据源ID
     * @param dto          授权配置入参
     * @return 保存后的授权列表
     */
    List<DatasourceGrantVO> saveGrants(Long datasourceId, DatasourceGrantsSaveDTO dto);

    /**
     * 校验指定用户是否拥有目标数据源在指定场景（request/workbench）下的访问权限
     *
     * @param loginUser    当前用户
     * @param datasourceId 数据源ID
     * @param scene        场景：request / workbench
     */
    void assertUserCanAccess(LoginUser loginUser, Long datasourceId, String scene);
}
