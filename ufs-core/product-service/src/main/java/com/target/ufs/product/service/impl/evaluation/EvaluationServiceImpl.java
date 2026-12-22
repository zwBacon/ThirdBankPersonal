package com.target.ufs.product.service.impl.evaluation;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.target.ufs.common.core.exception.BizException;
import com.target.ufs.product.common.enums.BoolStrEnum;
import com.target.ufs.product.common.enums.ErrorCodeEnum;
import com.target.ufs.product.common.statemachine.ProductThreeStateMachine;
import com.target.ufs.product.common.util.ProductDateRangeUtils;
import com.target.ufs.product.dto.request.evaluation.EvaluationSaveReq;
import com.target.ufs.product.entity.dict.AurumDictItem;
import com.target.ufs.product.entity.evaluation.AurumProductEvaluation;
import com.target.ufs.product.entity.product.AurumProduct;
import com.target.ufs.product.mapper.dict.AurumDictItemMapper;
import com.target.ufs.product.mapper.evaluation.AurumProductEvaluationMapper;
import com.target.ufs.product.mapper.product.AurumProductMapper;
import com.target.ufs.product.service.evaluation.EvaluationService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;

@Service
@RequiredArgsConstructor
public class EvaluationServiceImpl implements EvaluationService {

    private static final String CONCLUSION_CONTINUE = "CONTINUE";
    private static final String CONCLUSION_OPTIMIZE = "OPTIMIZE";
    private static final String CONCLUSION_EXIT = "EXIT";

    private static final String TRIGGER_NONE = "NONE";
    private static final String TRIGGER_OPTIMIZE = "OPTIMIZE";
    private static final String TRIGGER_SUGGEST_EXIT = "SUGGEST_EXIT";

    private final AurumProductEvaluationMapper evaluationMapper;
    private final AurumProductMapper productMapper;
    private final AurumDictItemMapper dictItemMapper;

    @Override
    public Page<AurumProductEvaluation> page(Integer pageNum, Integer pageSize, String productId,
                                             String evaluationConclusion, String evaluatePeriod) {
        Page<AurumProductEvaluation> page = new Page<>(pageNum, pageSize);
        LambdaQueryWrapper<AurumProductEvaluation> w = new LambdaQueryWrapper<>();
        w.eq(StringUtils.hasText(productId), AurumProductEvaluation::getProductId, productId)
                .eq(StringUtils.hasText(evaluationConclusion),
                        AurumProductEvaluation::getEvaluationConclusion, evaluationConclusion)
                .eq(StringUtils.hasText(evaluatePeriod), AurumProductEvaluation::getEvaluatePeriod, evaluatePeriod)
                .orderByDesc(AurumProductEvaluation::getCreatedAt);
        Page<AurumProductEvaluation> result = evaluationMapper.selectPage(page, w);
        result.getRecords().forEach(this::fillProductName);
        return result;
    }

    @Override
    public List<AurumProductEvaluation> listByProduct(Long productId) {
        List<AurumProductEvaluation> list = evaluationMapper.selectList(
                new LambdaQueryWrapper<AurumProductEvaluation>()
                        .eq(AurumProductEvaluation::getProductId, String.valueOf(productId))
                        .orderByDesc(AurumProductEvaluation::getCreatedAt));
        list.forEach(this::fillProductName);
        return list;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long create(EvaluationSaveReq req, Long operatorId) {
        AurumProduct p = requireProduct(req.getProductId());
        AurumProductEvaluation e = new AurumProductEvaluation();
        e.setTriggerAction(TRIGGER_NONE);
        apply(e, req, p);
        evaluationMapper.insert(e);
        return e.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void update(Long id, EvaluationSaveReq req, Long operatorId) {
        AurumProductEvaluation e = require(id);
        AurumProduct p = requireProduct(StringUtils.hasText(req.getProductId()) ? req.getProductId() : e.getProductId());
        apply(e, req, p);
        e.setUpdatedBy(String.valueOf(operatorId));
        e.setUpdatedAt(ProductDateRangeUtils.nowStr());
        evaluationMapper.updateById(e);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public String triggerAction(Long id, Long operatorId) {
        AurumProductEvaluation e = require(id);
        if (!StringUtils.hasText(e.getEvaluationConclusion())) {
            throw new BizException(ErrorCodeEnum.EVALUATION_ACTION_MISMATCH);
        }
        AurumProduct p = requireProduct(e.getProductId());
        String trigger = resolveTrigger(e.getEvaluationConclusion(), p);
        e.setTriggerAction(trigger);
        e.setTriggeredAt(ProductDateRangeUtils.nowStr());
        e.setUpdatedBy(String.valueOf(operatorId));
        e.setUpdatedAt(ProductDateRangeUtils.nowStr());
        evaluationMapper.updateById(e);
        return trigger;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        require(id);
        evaluationMapper.deleteById(id);
    }

    private void apply(AurumProductEvaluation e, EvaluationSaveReq req, AurumProduct p) {
        if (StringUtils.hasText(req.getProductId())) e.setProductId(req.getProductId());
        if (req.getEvaluateVersion() != null) e.setEvaluateVersion(req.getEvaluateVersion());
        if (req.getEvaluatePeriod() != null) e.setEvaluatePeriod(req.getEvaluatePeriod());
        if (req.getGoalAchievementRate() != null) e.setGoalAchievementRate(req.getGoalAchievementRate());
        if (req.getRiskAdjustedReturn() != null) e.setRiskAdjustedReturn(req.getRiskAdjustedReturn());
        if (req.getComplaintRate() != null) e.setComplaintRate(req.getComplaintRate());
        if (req.getCustomerFeedbackScore() != null) e.setCustomerFeedbackScore(req.getCustomerFeedbackScore());
        if (req.getEvaluationSummary() != null) e.setEvaluationSummary(req.getEvaluationSummary());

        String conclusion = StringUtils.hasText(req.getEvaluationConclusion())
                ? req.getEvaluationConclusion() : e.getEvaluationConclusion();
        if (StringUtils.hasText(conclusion)) {
            requireConclusion(conclusion);
            e.setEvaluationConclusion(conclusion);
            e.setTriggerAction(resolveTrigger(conclusion, p));
        } else if (!StringUtils.hasText(e.getTriggerAction())) {
            e.setTriggerAction(TRIGGER_NONE);
        }
    }

    private String resolveTrigger(String conclusion, AurumProduct p) {
        return switch (conclusion) {
            case CONCLUSION_EXIT -> {
                ProductThreeStateMachine.assertNotPending(p.getApprovalStatus());
                yield TRIGGER_SUGGEST_EXIT;
            }
            case CONCLUSION_OPTIMIZE -> TRIGGER_OPTIMIZE;
            case CONCLUSION_CONTINUE -> TRIGGER_NONE;
            default -> throw new BizException(ErrorCodeEnum.EVALUATION_ACTION_MISMATCH);
        };
    }

    private void requireConclusion(String conclusion) {
        Long count = dictItemMapper.selectCount(new LambdaQueryWrapper<AurumDictItem>()
                .eq(AurumDictItem::getTypeCode, "EVALUATION_CONCLUSION")
                .eq(AurumDictItem::getItemCode, conclusion)
                .eq(AurumDictItem::getEnabledFlag, BoolStrEnum.TRUE.getCode()));
        if (count == null || count == 0) {
            throw new BizException(ErrorCodeEnum.PARAM_INVALID, "后评价结论不合法：" + conclusion);
        }
    }

    private AurumProduct requireProduct(String productId) {
        if (!StringUtils.hasText(productId)) throw new BizException(ErrorCodeEnum.PRODUCT_NOT_EXIST);
        AurumProduct p = productMapper.selectById(productId);
        if (p == null) throw new BizException(ErrorCodeEnum.PRODUCT_NOT_EXIST);
        return p;
    }

    private AurumProductEvaluation require(Long id) {
        AurumProductEvaluation e = evaluationMapper.selectById(id);
        if (e == null) throw new BizException(ErrorCodeEnum.PARAM_INVALID);
        return e;
    }

    private void fillProductName(AurumProductEvaluation e) {
        if (!StringUtils.hasText(e.getProductId())) return;
        AurumProduct p = productMapper.selectById(e.getProductId());
        if (p != null) e.setProductName(p.getProductName());
    }
}
