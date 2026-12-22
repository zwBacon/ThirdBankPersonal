package com.target.ufs.product.service.impl.faq;

import com.target.ufs.common.core.exception.BizException;
import com.target.ufs.product.common.enums.ErrorCodeEnum;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.target.ufs.product.common.ProductConstants;
import com.target.ufs.product.common.util.ProductDateRangeUtils;
import com.target.ufs.product.dto.request.faq.FaqSaveRequest;
import com.target.ufs.product.entity.faq.AurumProductFaq;
import com.target.ufs.product.entity.product.AurumProduct;
import com.target.ufs.product.mapper.faq.AurumProductFaqMapper;
import com.target.ufs.product.mapper.product.AurumProductMapper;
import com.target.ufs.product.service.faq.ProductFaqService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ProductFaqServiceImpl implements ProductFaqService {

    private final AurumProductFaqMapper faqMapper;
    private final AurumProductMapper productMapper;

    @Override
    public List<AurumProductFaq> listByProduct(Long productId) {
        return faqMapper.selectList(
                new LambdaQueryWrapper<AurumProductFaq>()
                        .eq(AurumProductFaq::getProductId, String.valueOf(productId))
                        .orderByAsc(AurumProductFaq::getSortOrder));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long addOne(FaqSaveRequest req, Long operatorId) {
        if (req == null || req.getProductId() == null) {
            throw new BizException(ErrorCodeEnum.FAQ_PRODUCT_ID_EMPTY);
        }
        AurumProduct product = productMapper.selectById(req.getProductId());
        if (product == null) {
            throw new BizException(ErrorCodeEnum.PRODUCT_NOT_EXIST);
        }

        String now = ProductDateRangeUtils.nowStr();
        String opId = String.valueOf(operatorId);

        AurumProductFaq entity = new AurumProductFaq();
        entity.setProductId(String.valueOf(req.getProductId()));
        entity.setQuestion(req.getQuestion());
        entity.setAnswer(req.getAnswer());
        entity.setSortOrder(StringUtils.hasText(req.getSortOrder()) ? req.getSortOrder() : "1");
        entity.setCreatedBy(opId);
        entity.setCreatedAt(now);
        entity.setUpdatedBy(opId);
        entity.setUpdatedAt(now);
        entity.setDeletedFlag(ProductConstants.LOGIC_NOT_DELETED_STR);
        entity.setVersion(ProductConstants.INITIAL_VERSION);

        faqMapper.insert(entity);
        return entity.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void saveBatch(List<FaqSaveRequest> faqs, Long operatorId) {
        if (CollectionUtils.isEmpty(faqs)) return;

        Long productId = faqs.get(0).getProductId();
        // 全量替换
        faqMapper.delete(new LambdaQueryWrapper<AurumProductFaq>()
                .eq(AurumProductFaq::getProductId, String.valueOf(productId)));

        String now = ProductDateRangeUtils.nowStr();
        String opId = String.valueOf(operatorId);
        int idx = 1;
        for (FaqSaveRequest req : faqs) {
            AurumProductFaq entity = new AurumProductFaq();
            entity.setProductId(String.valueOf(productId));
            entity.setQuestion(req.getQuestion());
            entity.setAnswer(req.getAnswer());
            entity.setSortOrder(StringUtils.hasText(req.getSortOrder()) ? req.getSortOrder() : String.valueOf(idx));
            entity.setCreatedBy(opId);
            entity.setCreatedAt(now);
            entity.setUpdatedBy(opId);
            entity.setUpdatedAt(now);
            entity.setDeletedFlag(ProductConstants.LOGIC_NOT_DELETED_STR);
            entity.setVersion(ProductConstants.INITIAL_VERSION);
            faqMapper.insert(entity);
            idx++;
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void update(Long id, FaqSaveRequest req, Long operatorId) {
        AurumProductFaq exists = faqMapper.selectById(id);
        if (exists == null) throw new BizException(ErrorCodeEnum.FAQ_NOT_EXIST);

        if (req.getQuestion() != null) exists.setQuestion(req.getQuestion());
        if (req.getAnswer() != null) exists.setAnswer(req.getAnswer());
        if (req.getSortOrder() != null) exists.setSortOrder(req.getSortOrder());
        exists.setUpdatedBy(String.valueOf(operatorId));
        exists.setUpdatedAt(ProductDateRangeUtils.nowStr());
        faqMapper.updateById(exists);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        AurumProductFaq exists = faqMapper.selectById(id);
        if (exists == null) throw new BizException(ErrorCodeEnum.FAQ_NOT_EXIST);
        faqMapper.deleteById(id);
    }
}
