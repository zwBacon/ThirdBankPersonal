package com.target.ufs.product.service.impl.renew;

import com.target.ufs.common.core.exception.BizException;
import com.target.ufs.product.common.enums.ErrorCodeEnum;
import com.target.ufs.product.common.enums.RenewStatusEnum;
import com.target.ufs.product.common.enums.RenewTypeEnum;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.target.ufs.product.common.ProductConstants;
import com.target.ufs.product.common.util.ProductDateRangeUtils;
import com.target.ufs.product.dto.request.renew.RenewExecuteRequest;
import com.target.ufs.product.entity.holding.AurumCustomerHolding;
import com.target.ufs.product.entity.renew.AurumProductRenewRecord;
import com.target.ufs.product.mapper.holding.AurumCustomerHoldingMapper;
import com.target.ufs.product.mapper.renew.AurumProductRenewRecordMapper;
import com.target.ufs.product.service.renew.ProductRenewRecordService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ProductRenewRecordServiceImpl implements ProductRenewRecordService {

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyyMMdd");

    private final AurumProductRenewRecordMapper renewRecordMapper;
    private final AurumCustomerHoldingMapper customerHoldingMapper;

    @Override
    public Page<AurumProductRenewRecord> page(Integer pageNum, Integer pageSize,
                                              Long productId, String renewStatus,
                                              String renewType, String renewDate) {
        Page<AurumProductRenewRecord> page = new Page<>(pageNum, pageSize);
        LambdaQueryWrapper<AurumProductRenewRecord> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(productId != null, AurumProductRenewRecord::getProductId,
                        productId == null ? null : String.valueOf(productId))
                .eq(StringUtils.hasText(renewStatus), AurumProductRenewRecord::getRenewStatus, renewStatus)
                .eq(StringUtils.hasText(renewType), AurumProductRenewRecord::getRenewType, renewType)
                .eq(StringUtils.hasText(renewDate), AurumProductRenewRecord::getRenewDate, renewDate)
                .orderByDesc(AurumProductRenewRecord::getCreatedAt);
        return renewRecordMapper.selectPage(page, wrapper);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long execute(RenewExecuteRequest request, Long operatorId) {
        AurumCustomerHolding holding = customerHoldingMapper.selectById(request.getHoldingId());
        if (holding == null) throw new BizException(ErrorCodeEnum.RENEW_HOLDING_NOT_EXIST);

        String now = ProductDateRangeUtils.nowStr();
        String opId = String.valueOf(operatorId);

        AurumProductRenewRecord record = new AurumProductRenewRecord();
        record.setRenewCode("RN-" + UUID.randomUUID().toString().replace("-", ""));
        record.setProductId(holding.getProductId());
        record.setCustomerId(holding.getCustomerId());
        record.setCustomerName(holding.getCustomerName());
        record.setCustomerType(holding.getCustomerType());
        record.setOriginalAmount(holding.getAmount());
        record.setRenewAmount(StringUtils.hasText(request.getRenewAmount())
                ? request.getRenewAmount() : holding.getAmount());
        record.setRenewRate(request.getRenewRate());
        record.setRenewType(StringUtils.hasText(request.getRenewType())
                ? request.getRenewType() : RenewTypeEnum.MANUAL.getCode());
        record.setRenewDate(StringUtils.hasText(request.getRenewDate())
                ? request.getRenewDate() : LocalDate.now().format(DATE_FORMATTER));
        record.setRenewStatus(RenewStatusEnum.SUCCESS.getCode());
        record.setCreatedBy(opId);
        record.setCreatedAt(now);
        record.setDeletedFlag(ProductConstants.LOGIC_NOT_DELETED_STR);
        record.setVersion(ProductConstants.INITIAL_VERSION);
        renewRecordMapper.insert(record);
        return record.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void cancel(Long id, Long operatorId) {
        AurumProductRenewRecord record = renewRecordMapper.selectById(id);
        if (record == null) throw new BizException(ErrorCodeEnum.RENEW_RECORD_NOT_EXIST);
        if (RenewStatusEnum.CANCELLED.getCode().equals(record.getRenewStatus())) {
            throw new BizException(ErrorCodeEnum.RENEW_RECORD_CANCELLED);
        }

        record.setRenewStatus(RenewStatusEnum.CANCELLED.getCode());
        record.setFailReason("人工取消");
        record.setUpdatedBy(String.valueOf(operatorId));
        record.setUpdatedAt(ProductDateRangeUtils.nowStr());
        renewRecordMapper.updateById(record);
    }
}
