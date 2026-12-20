package com.easydata.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.spring.service.IService;
import com.easydata.dto.WfDefinitionCreateDTO;
import com.easydata.dto.WfDraftSaveDTO;
import com.easydata.entity.WfDefinition;
import com.easydata.vo.WfDefinitionVO;
import com.easydata.vo.WfValidateResultVO;
import com.easydata.vo.WfVersionVO;

import java.util.List;
import java.util.Set;

/**
 * 审批流定义与 4 步版本管理服务接口
 *
 * @author wzq
 * @date 2026-12-20
 */
public interface WfDefinitionService extends IService<WfDefinition> {

    IPage<WfDefinitionVO> pageDefinitions(Page<WfDefinition> page, String keyword, String groupName, Integer status);

    List<WfDefinitionVO> listAvailableDefinitions();

    WfDefinitionVO getDefinitionDetail(Long id);

    WfDefinitionVO createDefinition(WfDefinitionCreateDTO dto);

    WfDefinitionVO saveDraft(Long id, WfDraftSaveDTO dto);

    WfValidateResultVO validateDefinition(Long id);

    WfVersionVO publishDefinition(Long id);

    WfDefinitionVO copyDefinition(Long id);

    void updateStatus(Long id, Integer status);

    void removeDefinition(Long id);

    List<WfVersionVO> listVersions(Long id);

    /**
     * 判断指定用户是否满足流程定义的 starter_scope_json 可发起范围
     */
    boolean isUserInStarterScope(String starterScopeJson, Long userId, Long deptId, Set<Long> roleIds, boolean superAdmin);
}
