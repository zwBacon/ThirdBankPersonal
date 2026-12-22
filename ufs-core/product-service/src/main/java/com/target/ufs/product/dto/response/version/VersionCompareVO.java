package com.target.ufs.product.dto.response.version;

import lombok.Data;
import java.util.List;

/** 文档 3.24.2 版本对比 */
@Data
public class VersionCompareVO {
    private Version currentVersion;
    private Version baseVersion;
    private List<Diff> differences;

    @Data
    public static class Version {
        private String id;
        private String versionNo;
        private String createdAt;
    }

    @Data
    public static class Diff {
        private String fieldName;
        private String fieldLabel;
        private String oldValue;
        private String newValue;
    }
}