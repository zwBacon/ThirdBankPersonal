package com.target.ufs.product.dto.request.disclosure;

import lombok.Data;

@Data
public class DisclosureSaveReq {

    private String productId;
    /** INITIAL / PERIODIC / TEMPORARY */
    private String disclosureType;
    private String disclosureTitle;
    private String disclosurePeriod;
    private String planDiscloseDate;
    private String discloseChannel;

    /** complete 接口专用 */
    private String actualDiscloseDate;
    private String fileUrl;
    private String fileName;
    private String completionNote;
}
