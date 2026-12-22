package com.target.ufs.product.dto.response.approval;

import com.target.ufs.product.entity.approval.AurumApprovalInstance;
import com.target.ufs.product.entity.approval.AurumApprovalTask;
import lombok.Data;

import java.util.List;

@Data
public class ApprovalInstanceDetailVO {

    private AurumApprovalInstance instance;
    private List<AurumApprovalTask> tasks;
}