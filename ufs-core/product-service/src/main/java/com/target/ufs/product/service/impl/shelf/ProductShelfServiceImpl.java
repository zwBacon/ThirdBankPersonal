package com.target.ufs.product.service.impl.shelf;

import com.target.ufs.common.core.exception.BizException;
import com.target.ufs.product.common.enums.ApprovalStatusEnum;
import com.target.ufs.product.common.enums.BoolStrEnum;
import com.target.ufs.product.common.enums.ErrorCodeEnum;
import com.target.ufs.product.common.enums.ProductStatusEnum;
import com.target.ufs.product.common.enums.ShelfActionEnum;
import com.target.ufs.product.common.enums.ShelfExecuteStatusEnum;
import com.target.ufs.product.common.enums.UnshelfReasonEnum;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.target.ufs.product.common.ProductConstants;
import com.target.ufs.product.common.util.ProductDateRangeUtils;
import com.target.ufs.product.dto.request.shelf.ShelfCreateRequest;
import com.target.ufs.product.entity.product.AurumProduct;
import com.target.ufs.product.entity.shelf.AurumProductShelf;
import com.target.ufs.product.mapper.product.AurumProductMapper;
import com.target.ufs.product.mapper.shelf.AurumProductShelfMapper;
import com.target.ufs.product.common.enums.ActionTypeEnum;
import com.target.ufs.product.common.statemachine.ProductThreeStateMachine;
import com.target.ufs.product.service.lifecycle.ProductLifecycleService;
import com.target.ufs.product.service.product.ProductStateService;
import com.target.ufs.product.service.shelf.ProductShelfLogService;
import com.target.ufs.product.service.shelf.ProductShelfService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
public class ProductShelfServiceImpl implements ProductShelfService {

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyyMMdd");

    private final AurumProductShelfMapper shelfMapper;
    private final AurumProductMapper productMapper;
    private final ProductShelfLogService productShelfLogService;
    private final ProductLifecycleService productLifecycleService;
    private final ProductStateService productStateService;

    /**
     * 自身代理（P1-2）：用于 batchExecute 让每个 execute 走独立事务。
     * Spring 同类内自调用不走代理，@Transactional 会失效，因此必须通过注入的代理对象 self 调用。
     */
    private final ProductShelfService self;

    public ProductShelfServiceImpl(
            AurumProductShelfMapper shelfMapper,
            AurumProductMapper productMapper,
            ProductShelfLogService productShelfLogService,
            ProductLifecycleService productLifecycleService,
            ProductStateService productStateService,
            @Lazy ProductShelfService self) {
        this.shelfMapper = shelfMapper;
        this.productMapper = productMapper;
        this.productShelfLogService = productShelfLogService;
        this.productLifecycleService = productLifecycleService;
        this.productStateService = productStateService;
        this.self = self;
    }

    @Override
    public Page<AurumProductShelf> page(Integer pageNum, Integer pageSize,
                                        Long productId, String actionType, String executeStatus) {
        Page<AurumProductShelf> page = new Page<>(pageNum, pageSize);
        LambdaQueryWrapper<AurumProductShelf> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(productId != null, AurumProductShelf::getProductId,
                        productId == null ? null : String.valueOf(productId))
                .eq(StringUtils.hasText(actionType), AurumProductShelf::getActionType, actionType)
                .eq(StringUtils.hasText(executeStatus), AurumProductShelf::getExecuteStatus, executeStatus)
                .orderByDesc(AurumProductShelf::getCreatedAt);
        return shelfMapper.selectPage(page, wrapper);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long create(ShelfCreateRequest request, Long operatorId) {
        AurumProduct product = productMapper.selectById(request.getProductId());
        if (product == null) throw new BizException(ErrorCodeEnum.PRODUCT_NOT_EXIST);
        if (!ShelfActionEnum.ON_SHELF.getCode().equals(request.getActionType())
                && !ShelfActionEnum.OFF_SHELF.getCode().equals(request.getActionType())) {
            throw new BizException(ErrorCodeEnum.SHELF_ACTION_INVALID);
        }
        // v2.1 三维状态守卫（审批中/未发行准入 → P5021）
        if (StringUtils.hasText(product.getLifecycleStage())) {
            productStateService.assertActionAllowed(product,
                    ShelfActionEnum.ON_SHELF.getCode().equals(request.getActionType())
                            ? ActionTypeEnum.ON_SHELF : ActionTypeEnum.OFF_SHELF);
        }

        String now = ProductDateRangeUtils.nowStr();
        String opId = String.valueOf(operatorId);

        AurumProductShelf shelf = new AurumProductShelf();
        shelf.setProductId(String.valueOf(request.getProductId()));
        shelf.setProductCode(product.getProductCode());
        shelf.setProductName(product.getProductName());
        shelf.setActionType(request.getActionType());
        shelf.setUnshelfReason(request.getUnshelfReason());
        shelf.setChannels(request.getChannels());
        shelf.setEffectiveDate(StringUtils.hasText(request.getEffectiveDate())
                ? request.getEffectiveDate() : LocalDate.now().format(DATE_FORMATTER));
        shelf.setNeedApproval(StringUtils.hasText(request.getNeedApproval())
                ? request.getNeedApproval() : BoolStrEnum.FALSE.getCode());
        shelf.setApprovalStatus(BoolStrEnum.TRUE.getCode().equals(shelf.getNeedApproval())
                ? ApprovalStatusEnum.PENDING.getCode()
                : ApprovalStatusEnum.APPROVED.getCode());
        shelf.setExecuteStatus(ShelfExecuteStatusEnum.PENDING.getCode());
        shelf.setCreatedBy(opId);
        shelf.setCreatedAt(now);
        shelf.setDeletedFlag(ProductConstants.LOGIC_NOT_DELETED_STR);
        shelf.setVersion(ProductConstants.INITIAL_VERSION);
        shelfMapper.insert(shelf);
        return shelf.getId();
    }

    /**
     * P1-1：乐观锁修复。
     * 原实现 new AurumProduct() 只 set id/status/updatedBy/updatedAt，version 为 null，
     * MyBatis-Plus @Version 拦截器在 version=null 时不拼接 version 条件，乐观锁形同虚设。
     * 修复：先 selectById 取全量（携带 DB 原 version），改完 updateById；返回 0 行说明版本冲突。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void execute(Long id, Long operatorId, String ipAddress) {
        AurumProductShelf shelf = shelfMapper.selectById(id);
        if (shelf == null) throw new BizException(ErrorCodeEnum.SHELF_NOT_EXIST);
        if (!ShelfExecuteStatusEnum.PENDING.getCode().equals(shelf.getExecuteStatus())) {
            throw new BizException(ErrorCodeEnum.SHELF_STATUS_NOT_EXECUTABLE);
        }
        if (BoolStrEnum.TRUE.getCode().equals(shelf.getNeedApproval())
                && !ApprovalStatusEnum.APPROVED.getCode().equals(shelf.getApprovalStatus())) {
            throw new BizException(ErrorCodeEnum.SHELF_APPROVAL_NOT_PASSED);
        }

        String now = ProductDateRangeUtils.nowStr();
        String opId = String.valueOf(operatorId);
        String newProductStatus = resolveNewProductStatus(shelf);

        Long productId;
        try {
            productId = Long.valueOf(shelf.getProductId());
        } catch (NumberFormatException e) {
            log.warn("上下架任务 productId 格式不合法: shelfId={}, productId={}", id, shelf.getProductId());
            throw new BizException(ErrorCodeEnum.PRODUCT_ID_LIST_FORMAT_INVALID);
        }

        AurumProduct product = productMapper.selectById(productId);
        if (product == null) throw new BizException(ErrorCodeEnum.PRODUCT_NOT_EXIST);

        if (StringUtils.hasText(product.getLifecycleStage())) {
            // v2.1：统一走三维状态机
            productStateService.apply(productId,
                    ShelfActionEnum.ON_SHELF.getCode().equals(shelf.getActionType())
                            ? ProductThreeStateMachine.Event.ON_SHELF
                            : ProductThreeStateMachine.Event.OFF_SHELF,
                    operatorId,
                    ShelfActionEnum.ON_SHELF.getCode().equals(shelf.getActionType()) ? "产品上架" : "产品下架");
            if (ProductStatusEnum.SUSPENDED.getCode().equals(newProductStatus)) {
                AurumProduct latest = productMapper.selectById(productId);
                latest.setProductStatus(ProductStatusEnum.SUSPENDED.getCode());
                latest.setUpdatedBy(opId);
                latest.setUpdatedAt(now);
                productMapper.updateById(latest);
                newProductStatus = ProductStatusEnum.SUSPENDED.getCode();
            }
        } else {
            product.setProductStatus(newProductStatus);
            product.setUpdatedBy(opId);
            product.setUpdatedAt(now);
            int rows = productMapper.updateById(product);
            if (rows == 0) {
                throw new BizException(ErrorCodeEnum.PRODUCT_CONCURRENT_MODIFIED);
            }
        }

        shelf.setExecuteStatus(ShelfExecuteStatusEnum.EXECUTED.getCode());
        shelf.setExecutedAt(now);
        shelf.setUpdatedBy(opId);
        shelf.setUpdatedAt(now);
        shelfMapper.updateById(shelf);

        productShelfLogService.log(shelf, ShelfExecuteStatusEnum.EXECUTED.getCode(), ipAddress, operatorId);

        productLifecycleService.addNode(
                productId,
                newProductStatus,
                shelf.getActionType(),
                shelf.getUnshelfReason(),
                operatorId
        );
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        AurumProductShelf shelf = shelfMapper.selectById(id);
        if (shelf == null) throw new BizException(ErrorCodeEnum.SHELF_NOT_EXIST);
        if (!ShelfExecuteStatusEnum.PENDING.getCode().equals(shelf.getExecuteStatus())) {
            throw new BizException(ErrorCodeEnum.SHELF_STATUS_NOT_DELETABLE);
        }
        shelfMapper.deleteById(id);
    }

    /**
     * B8：ON_SHELF / OFF_SHELF 走 ShelfActionEnum.getTargetStatus；
     * SUSPEND 走 UnshelfReasonEnum.SUSPEND（下架原因语义），目标状态 SUSPENDED。
     */
    private String resolveNewProductStatus(AurumProductShelf shelf) {
        if (ShelfActionEnum.ON_SHELF.getCode().equals(shelf.getActionType())) {
            return ShelfActionEnum.ON_SHELF.getTargetStatus();
        }
        // OFF_SHELF 或 ROLLBACK
        if (UnshelfReasonEnum.SUSPEND.getCode().equals(shelf.getUnshelfReason())) {
            return ProductStatusEnum.SUSPENDED.getCode();
        }
        if (ShelfActionEnum.OFF_SHELF.getCode().equals(shelf.getActionType())) {
            return ShelfActionEnum.OFF_SHELF.getTargetStatus();
        }
        // ROLLBACK 或未知动作：保守回退到下架
        return ProductStatusEnum.OFF_SHELF.getCode();
    }

    /**
     * P1-2：事务边界修复。
     * 原实现外层 @Transactional + 循环内 try-catch 吞异常，内层 execute()（@Transactional）被 catch 后
     * 仍会标记外层事务 rollback-only，最终提交抛 UnexpectedRollbackException，"允许部分成功"失效。
     * 修复：去掉外层 @Transactional，循环内通过自身代理 self.execute(...) 让每个 execute 独立事务。
     */
    @Override
    public Map<String, Object> batchExecute(List<Long> ids, Long operatorId, String ipAddress) {
        int success = 0;
        List<Map<String, Object>> failItems = new ArrayList<>();
        if (ids != null) {
            for (Long id : ids) {
                try {
                    self.execute(id, operatorId, ipAddress);
                    success++;
                } catch (Exception e) {
                    Map<String, Object> fail = new LinkedHashMap<>();
                    fail.put("id", id);
                    fail.put("reason", e.getMessage());
                    failItems.add(fail);
                }
            }
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("successCount", String.valueOf(success));
        result.put("failCount", String.valueOf(failItems.size()));
        result.put("failItems", failItems);
        return result;
    }

    @Override
    public Map<String, Long> statusCount(Long productId, String actionType) {
        LambdaQueryWrapper<AurumProductShelf> base = new LambdaQueryWrapper<>();
        base.eq(productId != null, AurumProductShelf::getProductId,
                productId == null ? null : String.valueOf(productId))
                .eq(StringUtils.hasText(actionType), AurumProductShelf::getActionType, actionType);

        Map<String, Long> counts = new LinkedHashMap<>();
        counts.put("ALL", shelfMapper.selectCount(base));
        String[] statuses = {ShelfExecuteStatusEnum.PENDING.getCode(),
                ShelfExecuteStatusEnum.EXECUTED.getCode(),
                ShelfExecuteStatusEnum.FAILED.getCode()};
        for (String s : statuses) {
            LambdaQueryWrapper<AurumProductShelf> w = new LambdaQueryWrapper<>();
            w.eq(productId != null, AurumProductShelf::getProductId,
                            productId == null ? null : String.valueOf(productId))
                    .eq(StringUtils.hasText(actionType), AurumProductShelf::getActionType, actionType)
                    .eq(AurumProductShelf::getExecuteStatus, s);
            counts.put(s, shelfMapper.selectCount(w));
        }
        return counts;
    }
}
