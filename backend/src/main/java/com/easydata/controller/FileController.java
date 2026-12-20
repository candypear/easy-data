package com.easydata.controller;

import com.easydata.common.Result;
import com.easydata.entity.DataRequestAttach;
import com.easydata.service.FileService;
import com.easydata.vo.FileUploadVO;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.nio.charset.StandardCharsets;

/**
 * 通用受控文件上传与鉴权下载接口
 *
 * @author wzq
 * @date 2026-12-20
 */
@RestController
@RequestMapping("/api/files")
public class FileController {

    private final FileService fileService;

    public FileController(FileService fileService) {
        this.fileService = fileService;
    }

    /**
     * 通用受控文件上传（头像、工单证明附件等，落盘受控目录并计算 SHA-256）
     *
     * @param file      上传文件
     * @param requestId 可选关联工单ID
     * @return 上传结果（含鉴权下载路径）
     */
    @PostMapping("/upload")
    public Result<FileUploadVO> upload(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "requestId", required = false) Long requestId) {
        return Result.success(fileService.uploadFile(file, requestId));
    }

    /**
     * 鉴权流式下载受控附件
     *
     * @param id 附件ID
     * @return 二进制文件流
     */
    @GetMapping("/{id}/download")
    public ResponseEntity<Resource> download(@PathVariable Long id) {
        FileService.DownloadFileContext ctx = fileService.prepareDownload(id);
        DataRequestAttach attach = ctx.getAttach();
        Resource resource = new FileSystemResource(ctx.getPhysicalPath());

        MediaType mediaType = MediaType.APPLICATION_OCTET_STREAM;
        if (StringUtils.hasText(attach.getMimeType())) {
            try {
                mediaType = MediaType.parseMediaType(attach.getMimeType());
            } catch (IllegalArgumentException ignored) {
            }
        }
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(mediaType);
        headers.setContentDisposition(ContentDisposition.attachment()
                .filename(attach.getFileName(), StandardCharsets.UTF_8)
                .build());
        return ResponseEntity.ok().headers(headers).body(resource);
    }
}
