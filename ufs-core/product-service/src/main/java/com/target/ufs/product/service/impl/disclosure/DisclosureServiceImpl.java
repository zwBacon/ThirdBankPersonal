package com.target.ufs.product.service.impl.disclosure;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.target.ufs.common.core.exception.BizException;
import com.target.ufs.product.common.enums.ErrorCodeEnum;
import com.target.ufs.product.common.util.ProductDateRangeUtils;
import com.target.ufs.product.dto.request.disclosure.DisclosureSaveReq;
import com.target.ufs.product.entity.disclosure.AurumDisclosure;
import com.target.ufs.product.entity.product.AurumProduct;
import com.target.ufs.product.mapper.disclosure.AurumDisclosureMapper;
import com.target.ufs.product.mapper.product.AurumProductMapper;
import com.target.ufs.product.service.disclosure.DisclosureService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Service
@RequiredArgsConstructor
public class DisclosureServiceImpl implements DisclosureService {

    private static final String STATUS_PENDING = "PENDING";
    private static final String STATUS_COMPLETED = "COMPLETED";
    private static final String STATUS_LATE = "LATE";
    private static final String STATUS_MISSED = "MISSED";

    private final AurumDisclosureMapper disclosureMapper;
    private final AurumProductMapper productMapper;

    @Override
    public Page<AurumDisclosure> page(Integer pageNum, Integer pageSize, String productId,
                                      String disclosureType, String completionStatus,
                                      String planDateStart, String planDateEnd) {
        Page<AurumDisclosure> page = new Page<>(pageNum, pageSize);
        LambdaQueryWrapper<AurumDisclosure> w = new LambdaQueryWrapper<>();
        w.eq(StringUtils.hasText(productId), AurumDisclosure::getProductId, productId)
                .eq(StringUtils.hasText(disclosureType), AurumDisclosure::getDisclosureType, disclosureType)
                .eq(StringUtils.hasText(completionStatus) && !isDerivedStatus(completionStatus),
                        AurumDisclosure::getCompletionStatus, completionStatus)
                .ge(StringUtils.hasText(planDateStart), AurumDisclosure::getPlanDiscloseDate,
                        compact(planDateStart))
                .le(StringUtils.hasText(planDateEnd), AurumDisclosure::getPlanDiscloseDate,
                        compact(planDateEnd))
                .orderByAsc(AurumDisclosure::getPlanDiscloseDate);
        if (STATUS_MISSED.equals(completionStatus)) {
            w.isNull(AurumDisclosure::getActualDiscloseDate)
                    .lt(AurumDisclosure::getPlanDiscloseDate, today());
        } else if (STATUS_LATE.equals(completionStatus)) {
            w.isNotNull(AurumDisclosure::getActualDiscloseDate)
                    .apply("actual_disclose_date > plan_disclose_date");
        }
        Page<AurumDisclosure> result = disclosureMapper.selectPage(page, w);
        result.getRecords().forEach(this::decorate);
        return result;
    }

    @Override
    public List<AurumDisclosure> listByProduct(Long productId) {
        List<AurumDisclosure> list = disclosureMapper.selectList(new LambdaQueryWrapper<AurumDisclosure>()
                .eq(AurumDisclosure::getProductId, String.valueOf(productId))
                .orderByAsc(AurumDisclosure::getPlanDiscloseDate));
        list.forEach(this::decorate);
        return list;
    }

    @Override
    public AurumDisclosure detail(Long id) {
        AurumDisclosure d = require(id);
        decorate(d);
        return d;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long create(DisclosureSaveReq req, Long operatorId) {
        requireProduct(req.getProductId());
        if (!StringUtils.hasText(req.getPlanDiscloseDate())) {
            throw new BizException(ErrorCodeEnum.PARAM_INVALID, "计划披露日期必填");
        }
        assertPlanDate(req.getPlanDiscloseDate());
        AurumDisclosure d = new AurumDisclosure();
        d.setProductId(req.getProductId());
        d.setDisclosureType(req.getDisclosureType());
        d.setDisclosureTitle(req.getDisclosureTitle());
        d.setDisclosurePeriod(req.getDisclosurePeriod());
        d.setPlanDiscloseDate(compact(req.getPlanDiscloseDate()));
        d.setDiscloseChannel(req.getDiscloseChannel());
        d.setCompletionStatus(STATUS_PENDING);
        disclosureMapper.insert(d);
        return d.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void update(Long id, DisclosureSaveReq req, Long operatorId) {
        AurumDisclosure d = require(id);
        if (StringUtils.hasText(req.getPlanDiscloseDate())) {
            assertPlanDate(req.getPlanDiscloseDate());
            d.setPlanDiscloseDate(compact(req.getPlanDiscloseDate()));
        }
        if (StringUtils.hasText(req.getProductId())) {
            requireProduct(req.getProductId());
            d.setProductId(req.getProductId());
        }
        if (StringUtils.hasText(req.getDisclosureType())) d.setDisclosureType(req.getDisclosureType());
        if (req.getDisclosureTitle() != null) d.setDisclosureTitle(req.getDisclosureTitle());
        if (req.getDisclosurePeriod() != null) d.setDisclosurePeriod(req.getDisclosurePeriod());
        if (req.getDiscloseChannel() != null) d.setDiscloseChannel(req.getDiscloseChannel());
        if (req.getCompletionNote() != null) d.setCompletionNote(req.getCompletionNote());
        d.setUpdatedBy(String.valueOf(operatorId));
        d.setUpdatedAt(ProductDateRangeUtils.nowStr());
        disclosureMapper.updateById(d);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void complete(Long id, DisclosureSaveReq req, Long operatorId) {
        AurumDisclosure d = require(id);
        String actual = req != null && StringUtils.hasText(req.getActualDiscloseDate())
                ? compact(req.getActualDiscloseDate()) : today();
        d.setActualDiscloseDate(actual);
        d.setCompletionStatus(actual.compareTo(d.getPlanDiscloseDate() == null ? actual : d.getPlanDiscloseDate()) > 0
                ? STATUS_LATE : STATUS_COMPLETED);
        if (req != null) {
            if (req.getFileUrl() != null) d.setFileUrl(req.getFileUrl());
            if (req.getFileName() != null) d.setFileName(req.getFileName());
            if (req.getCompletionNote() != null) d.setCompletionNote(req.getCompletionNote());
        }
        d.setUpdatedBy(String.valueOf(operatorId));
        d.setUpdatedAt(ProductDateRangeUtils.nowStr());
        disclosureMapper.updateById(d);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        require(id);
        disclosureMapper.deleteById(id);
    }

    private void decorate(AurumDisclosure d) {
        if (StringUtils.hasText(d.getProductId())) {
            AurumProduct p = productMapper.selectById(d.getProductId());
            if (p != null) d.setProductName(p.getProductName());
        }
        if (!StringUtils.hasText(d.getActualDiscloseDate())
                && StringUtils.hasText(d.getPlanDiscloseDate())
                && d.getPlanDiscloseDate().compareTo(today()) < 0) {
            d.setCompletionStatus(STATUS_MISSED);
        }
    }

    private void assertPlanDate(String planDate) {
        if (compact(planDate).compareTo(today()) < 0) {
            throw new BizException(ErrorCodeEnum.DISCLOSURE_PLAN_DATE_INVALID);
        }
    }

    private boolean isDerivedStatus(String status) {
        return STATUS_LATE.equals(status) || STATUS_MISSED.equals(status);
    }

    private AurumDisclosure require(Long id) {
        AurumDisclosure d = disclosureMapper.selectById(id);
        if (d == null) throw new BizException(ErrorCodeEnum.PARAM_INVALID);
        return d;
    }

    private void requireProduct(String productId) {
        if (!StringUtils.hasText(productId) || productMapper.selectById(productId) == null) {
            throw new BizException(ErrorCodeEnum.PRODUCT_NOT_EXIST);
        }
    }

    private String today() {
        return LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE);
    }

    private String compact(String date) {
        if (!StringUtils.hasText(date)) return date;
        String s = date.replace("-", "").replace("/", "");
        return s.length() > 8 ? s.substring(0, 8) : s;
    }
}
