package com.target.ydbank.config.platform.file.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.target.ydbank.config.platform.file.dto.FileBizDTO;
import com.target.ydbank.config.platform.file.dto.FileClassifyDTO;
import com.target.ydbank.config.platform.file.dto.FileCommitDTO;
import com.target.ydbank.config.platform.file.dto.FileContent;
import com.target.ydbank.config.platform.file.dto.FilePresignUploadDTO;
import com.target.ydbank.config.platform.file.dto.FilePresignVO;
import com.target.ydbank.config.platform.file.dto.FileQueryDTO;
import com.target.ydbank.config.platform.file.dto.FileUploadDTO;
import com.target.ydbank.config.platform.file.dto.FileVO;
import com.target.ydbank.config.platform.file.dto.FileVersionVO;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * 文件管理：上传、下载、预览、删除、归类分档、版本查看与预签名直传。
 * <p>
 * 依据《平台能力》R-031、R-032：文件统一存储于 MinIO，禁止服务本地磁盘；
 * 同名文件生成新版本且不覆盖历史版本；单文件大小上限由 plt_param 的
 * {@code file.max.size.mb} 按模块读取，不在配置中固化。
 */
public interface PlatformFileService {

    /**
     * 上传文件：流式写入对象存储并登记元信息，相同 fileCode 生成新版本。
     */
    FileVO upload(FileUploadDTO meta, MultipartFile file, String idempotentKey);

    /**
     * 下载文件：返回对象存储数据流，调用方负责关闭；指定版本为空时取当前版本。
     */
    FileContent download(Long fileId, Integer versionNo);

    /**
     * 预览文件：按参数 {@code file.preview.enabled} 控制，返回预签名地址。
     */
    FilePresignVO preview(Long fileId);

    /**
     * 删除文件：被业务引用时拒绝，删除为逻辑删除。
     */
    void delete(Long fileId, String idempotentKey);

    /**
     * 归类/分档。
     */
    void classify(Long fileId, FileClassifyDTO dto, String idempotentKey);

    /**
     * 绑定业务归属，绑定后被引用的文件不可删除。
     */
    void bindBiz(Long fileId, FileBizDTO dto, String idempotentKey);

    /**
     * 查看文件全部版本。
     */
    List<FileVersionVO> versions(Long fileId);

    /**
     * 查询文件详情。
     */
    FileVO get(Long fileId);

    /**
     * 分页查询文件。
     */
    Page<FileVO> page(FileQueryDTO query);

    /**
     * 生成预签名上传地址，供调用方直传大文件，避免整包经过服务内存。
     */
    FilePresignVO presignUpload(FilePresignUploadDTO dto);

    /**
     * 直传完成后登记元信息（不重复上传内容）。
     */
    FileVO commit(FileCommitDTO dto, String idempotentKey);

    /**
     * 生成预签名下载地址。
     */
    String presignDownload(Long fileId);
}
