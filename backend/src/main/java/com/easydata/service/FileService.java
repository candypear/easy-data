package com.easydata.service;

import com.baomidou.mybatisplus.spring.service.IService;
import com.easydata.entity.DataRequestAttach;
import com.easydata.vo.FileUploadVO;
import org.springframework.web.multipart.MultipartFile;

import java.nio.file.Path;

/**
 * 通用受控文件上传与鉴权下载服务接口
 *
 * @author wzq
 * @date 2026-12-20
 */
public interface FileService extends IService<DataRequestAttach> {

    /**
     * 上传文件至本地受控目录并记录元数据
     *
     * @param file      上传文件
     * @param requestId 可选关联工单ID（未绑定时为 0）
     * @return 上传结果视图（包含鉴权下载 URL）
     */
    FileUploadVO uploadFile(MultipartFile file, Long requestId);

    /**
     * 校验下载权限并返回附件元信息与物理路径
     *
     * @param id 附件ID
     * @return 下载上下文
     */
    DownloadFileContext prepareDownload(Long id);

    /**
     * 附件下载上下文
     */
    class DownloadFileContext {

        private final DataRequestAttach attach;
        private final Path physicalPath;

        public DownloadFileContext(DataRequestAttach attach, Path physicalPath) {
            this.attach = attach;
            this.physicalPath = physicalPath;
        }

        public DataRequestAttach getAttach() {
            return attach;
        }

        public Path getPhysicalPath() {
            return physicalPath;
        }
    }
}
