package com.target.ufs.product.service.evaluation;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.target.ufs.product.dto.request.evaluation.EvaluationSaveReq;
import com.target.ufs.product.entity.evaluation.AurumProductEvaluation;

import java.util.List;

public interface EvaluationService {

    Page<AurumProductEvaluation> page(Integer pageNum, Integer pageSize, String productId,
                                      String evaluationConclusion, String evaluatePeriod);

    List<AurumProductEvaluation> listByProduct(Long productId);

    Long create(EvaluationSaveReq req, Long operatorId);

    void update(Long id, EvaluationSaveReq req, Long operatorId);

    /** 触发动作：返回 triggerAction（EXIT → SUGGEST_EXIT） */
    String triggerAction(Long id, Long operatorId);

    void delete(Long id);
}
