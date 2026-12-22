package com.target.ufs.product.service.v2.support;

import com.target.ufs.product.common.context.UserContext;
import com.target.ufs.product.common.enums.LifecycleEventTypeEnum;
import com.target.ufs.product.entity.lifecycle.AurumProductLifecycle;
import com.target.ufs.product.entity.product.AurumProduct;
import com.target.ufs.product.mapper.lifecycle.AurumProductLifecycleMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * 生命周期事件写入（aurum_product_lifecycle）。
 *
 * <p><b>只增 1 条</b>：仅当六组状态之一发生变化才写；幂等命中不调用本类。</p>
 * <p>兼容旧读接口：同步回填 {@code node_status / reached_at}。</p>
 */
@Component
@RequiredArgsConstructor
public class LifecycleEventWriter {

    private static final DateTimeFormatter TS = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final AurumProductLifecycleMapper lifecycleMapper;
    private final UserContext userContext;

    /** 六组状态快照（用于判断是否真的发生迁移）。 */
    public record Snapshot(String stage, String approvalStatus, String listingStatus, String salesStatus) {
        public static Snapshot of(AurumProduct p) {
            if (p == null) {
                return new Snapshot(null, null, null, null);
            }
            return new Snapshot(p.getLifecycleStage(), p.getApprovalStatus(),
                    p.getGlobalListingStatus(), p.getSalesStatus());
        }
    }

    /**
     * @return true=已写入；false=状态未变化，未写
     */
    public boolean write(String productId, LifecycleEventTypeEnum type,
                         Snapshot from, Snapshot to, String actionName, String remark) {
        return write(productId, type, from, to, actionName, remark, false);
    }

    /**
     * @param force true=即使六组状态未变化也写（参数/附件/额度类动作需要留痕）
     * @return true=已写入
     */
    public boolean write(String productId, LifecycleEventTypeEnum type,
                         Snapshot from, Snapshot to, String actionName, String remark, boolean force) {
        if (!force && from.equals(to)) {
            return false;
        }
        String now = LocalDateTime.now().format(TS);
        AurumProductLifecycle e = new AurumProductLifecycle();
        e.setProductId(productId);
        e.setEventType(type.getCode());
        e.setFromStage(from.stage());
        e.setToStage(to.stage());
        e.setFromApprovalStatus(from.approvalStatus());
        e.setToApprovalStatus(to.approvalStatus());
        e.setFromListingStatus(from.listingStatus());
        e.setToListingStatus(to.listingStatus());
        e.setFromSalesStatus(from.salesStatus());
        e.setToSalesStatus(to.salesStatus());
        e.setEventTime(now);
        e.setActionName(actionName);
        e.setOperatorId(userContext.getOperatorIdStr());
        e.setOperatorName(userContext.getOperatorName());
        e.setRemark(remark);
        e.setReachedFlag("1");
        /* 旧读接口字段 */
        e.setNodeStatus(to.stage());
        e.setNodeLabel(type.getLabel());
        e.setReachedAt(now);
        e.setCreatedAt(now);
        lifecycleMapper.insert(e);
        return true;
    }
}
