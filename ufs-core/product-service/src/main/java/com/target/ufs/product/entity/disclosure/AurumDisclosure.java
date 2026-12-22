package com.target.ufs.product.entity.disclosure;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.io.Serializable;

/**
 * 信息披露台账（存续期定期披露，aurum_disclosure）。
 */
@Data
@TableName("aurum_disclosure")
public class AurumDisclosure implements Serializable {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    private String productId;
    /** INITIAL / PERIODIC / TEMPORARY */
    private String disclosureType;
    private String disclosureTitle;
    private String disclosurePeriod;
    private String planDiscloseDate;
    private String actualDiscloseDate;
    private String fileUrl;
    private String fileName;
    private String discloseChannel;
    /** PENDING / COMPLETED / LATE / MISSED */
    private String completionStatus;
    private String completionNote;

    @TableField(exist = false)
    private String productName;

    @TableField(fill = FieldFill.INSERT)
    private String createdBy;

    @TableField(fill = FieldFill.INSERT)
    private String createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private String updatedBy;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private String updatedAt;

    @TableLogic(value = "0", delval = "1")
    private String deletedFlag;

    @Version
    @TableField(fill = FieldFill.INSERT)
    private Integer version;
}
