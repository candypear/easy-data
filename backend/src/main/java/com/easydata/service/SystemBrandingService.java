package com.easydata.service;

import com.easydata.dto.SystemBrandingUpdateDTO;
import com.easydata.vo.SystemBrandingVO;
import org.springframework.web.multipart.MultipartFile;

import java.nio.file.Path;

/**
 * 系统品牌配置（系统名称、Logo、版权）服务接口
 *
 * @author wzq
 * @date 2026-12-20
 */
public interface SystemBrandingService {

    /**
     * 获取当前系统品牌配置（公开接口调用）
     *
     * @return 品牌配置视图
     */
    SystemBrandingVO getBranding();

    /**
     * 更新系统名称、Logo 短标题与版权信息
     *
     * @param dto 更新参数
     * @return 更新后的品牌配置视图
     */
    SystemBrandingVO updateBranding(SystemBrandingUpdateDTO dto);

    /**
     * 上传并替换自定义系统 Logo
     *
     * @param file 图片文件（支持 png/jpg/jpeg/webp/gif/ico/svg，≤2MB）
     * @return 更新后的品牌配置视图
     */
    SystemBrandingVO uploadLogo(MultipartFile file);

    /**
     * 重置系统 Logo 为默认图标
     *
     * @return 更新后的品牌配置视图
     */
    SystemBrandingVO resetLogo();

    /**
     * 读取当前自定义 Logo 物理文件与 MIME 类型
     *
     * @return 文件上下文，未设置或文件不存在时返回 null
     */
    LogoFileContext loadLogoFile();

    /**
     * Logo 文件输出上下文
     *
     * @param path     物理文件路径
     * @param mimeType 安全 MIME 类型
     */
    record LogoFileContext(Path path, String mimeType) {
    }
}
