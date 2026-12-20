package com.easydata.controller;

import com.easydata.common.Result;
import com.easydata.dto.SystemBrandingUpdateDTO;
import com.easydata.service.SystemBrandingService;
import com.easydata.vo.SystemBrandingVO;
import jakarta.validation.Valid;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.concurrent.TimeUnit;

/**
 * 系统品牌配置（系统名称、Logo、版权信息）接口
 *
 * @author wzq
 * @date 2026-12-20
 */
@RestController
@RequestMapping("/api/system/branding")
public class SystemBrandingController {

    private final SystemBrandingService systemBrandingService;

    public SystemBrandingController(SystemBrandingService systemBrandingService) {
        this.systemBrandingService = systemBrandingService;
    }

    /**
     * 读取当前系统品牌配置（公开接口，用于登录页及未登录状态渲染）
     *
     * @return 品牌配置视图
     */
    @GetMapping
    public Result<SystemBrandingVO> getBranding() {
        return Result.success(systemBrandingService.getBranding());
    }

    /**
     * 读取自定义系统 Logo 图片二进制流（公开接口，附带 nosniff 与 CSP sandbox 防护）
     *
     * @return Logo 文件流，未上传时返回 404
     */
    @GetMapping("/logo")
    public ResponseEntity<Resource> getLogo() {
        SystemBrandingService.LogoFileContext ctx = systemBrandingService.loadLogoFile();
        if (ctx == null) {
            return ResponseEntity.notFound().build();
        }
        Resource resource = new FileSystemResource(ctx.path());
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.parseMediaType(ctx.mimeType()));
        headers.setCacheControl(CacheControl.maxAge(300, TimeUnit.SECONDS).cachePublic());
        headers.set("X-Content-Type-Options", "nosniff");
        headers.set("Content-Security-Policy", "default-src 'none'; sandbox");
        return ResponseEntity.ok().headers(headers).body(resource);
    }

    /**
     * 更新系统名称、Logo 短标题与版权信息
     *
     * @param dto 更新参数
     * @return 更新后的品牌配置视图
     */
    @PutMapping
    @PreAuthorize("@perm.has('system:config:edit')")
    public Result<SystemBrandingVO> updateBranding(@Valid @RequestBody SystemBrandingUpdateDTO dto) {
        return Result.success(systemBrandingService.updateBranding(dto));
    }

    /**
     * 上传自定义系统 Logo（支持 png/jpg/jpeg/webp/gif/ico/svg，≤2MB）
     *
     * @param file 图片文件
     * @return 更新后的品牌配置视图
     */
    @PostMapping(value = "/logo", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("@perm.has('system:config:edit')")
    public Result<SystemBrandingVO> uploadLogo(@RequestParam("file") MultipartFile file) {
        return Result.success(systemBrandingService.uploadLogo(file));
    }

    /**
     * 恢复默认系统 Logo 图标
     *
     * @return 更新后的品牌配置视图
     */
    @DeleteMapping("/logo")
    @PreAuthorize("@perm.has('system:config:edit')")
    public Result<SystemBrandingVO> resetLogo() {
        return Result.success(systemBrandingService.resetLogo());
    }
}
