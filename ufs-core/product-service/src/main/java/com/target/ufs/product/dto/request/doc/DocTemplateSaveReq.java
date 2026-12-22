package com.target.ufs.product.dto.request.doc;

import lombok.Data;

@Data
public class DocTemplateSaveReq {

    private String templateCode;
    private String templateName;
    private String docType;
    private String businessLine;
    private String productType;
    private String templateVersion;
    private String content;
    private String variableMapping;
}
