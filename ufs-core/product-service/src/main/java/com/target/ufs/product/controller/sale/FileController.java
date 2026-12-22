package com.target.ufs.product.controller.sale;

import com.target.ufs.common.core.exception.BizException;
import com.target.ufs.common.core.result.Result;
import com.target.ufs.product.common.enums.ErrorCodeEnum;
import com.target.ufs.product.config.properties.ProductBizProperties;
import lombok.RequiredArgsConstructor;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** 通用文件上传（销售文件用）。 */
@RestController
@RequestMapping("/files")
@RequiredArgsConstructor
public class FileController {

    private static final Set<String> ALLOWED_EXT = Set.of("pdf", "doc", "docx", "xls", "xlsx", "png", "jpg", "jpeg");

    private final ProductBizProperties bizProps;

    @PostMapping("/upload")
    public Result<Map<String, String>> upload(@RequestParam("file") MultipartFile file) {
        if (file == null || file.isEmpty()) throw new BizException(ErrorCodeEnum.FILE_TYPE_OR_SIZE_INVALID);
        long maxBytes = (long) bizProps.getUploadMaxSizeMb() * 1024 * 1024;
        if (file.getSize() > maxBytes) throw new BizException(ErrorCodeEnum.FILE_TYPE_OR_SIZE_INVALID);

        String original = StringUtils.hasText(file.getOriginalFilename()) ? file.getOriginalFilename() : "file";
        int dot = original.lastIndexOf('.');
        String ext = dot < 0 ? "" : original.substring(dot + 1).toLowerCase(Locale.ROOT);
        if (!ALLOWED_EXT.contains(ext)) throw new BizException(ErrorCodeEnum.FILE_TYPE_OR_SIZE_INVALID);

        String stored = UUID.randomUUID().toString().replace("-", "") + "." + ext;
        try {
            Path dir = Paths.get(bizProps.getUploadDir(), "sale");
            Files.createDirectories(dir);
            file.transferTo(dir.resolve(stored).toAbsolutePath().toFile());
        } catch (IOException e) {
            throw new BizException(ErrorCodeEnum.SYSTEM_ERROR);
        }
        return Result.ok(Map.of(
                "fileUrl", "/files/sale/" + stored,
                "fileName", original,
                "fileSize", formatSize(file.getSize())));
    }

    private String formatSize(long bytes) {
        if (bytes < 1024) return bytes + " B";
        double kb = bytes / 1024.0;
        if (kb < 1024) return String.format("%.1f KB", kb);
        return String.format("%.1f MB", kb / 1024.0);
    }
}
