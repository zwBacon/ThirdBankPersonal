package com.target.ufs.product.dto.response.issue;

import com.target.ufs.product.entity.issue.AurumProductIssue;
import com.target.ufs.product.entity.issue.AurumProductIssueChannel;
import lombok.Data;

import java.util.List;

@Data
public class ProductIssueDetailVO {
    private AurumProductIssue issue;
    private List<AurumProductIssueChannel> channels;
}