package com.target.ufs.product.dto.response.change;

import com.target.ufs.product.entity.change.AurumProductChange;
import com.target.ufs.product.entity.change.AurumProductChangeImpact;
import com.target.ufs.product.entity.change.AurumProductChangeItem;
import lombok.Data;

import java.util.List;

@Data
public class ChangeDetailVO {

    private AurumProductChange change;
    private List<AurumProductChangeItem> items;
    private AurumProductChangeImpact impact;
}