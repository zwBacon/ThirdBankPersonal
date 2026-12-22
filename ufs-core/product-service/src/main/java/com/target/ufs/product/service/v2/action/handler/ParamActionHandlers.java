package com.target.ufs.product.service.v2.action.handler;

import com.target.ufs.product.common.enums.AuditOperationTypeEnum;
import com.target.ufs.product.common.enums.ErrorCodeEnum;
import com.target.ufs.product.common.enums.LifecycleEventTypeEnum;
import com.target.ufs.product.common.enums.ProductActionCodeEnum;
import com.target.ufs.product.common.exception.V2BizException;
import com.target.ufs.product.entity.param.AurumProductParamVersion;
import com.target.ufs.product.entity.product.AurumProduct;
import com.target.ufs.product.mapper.param.AurumProductParamVersionMapper;
import com.target.ufs.product.service.v2.action.AbstractActionHandler;
import com.target.ufs.product.service.v2.action.ActionRequest;
import com.target.ufs.product.service.v2.action.ActionResponse;
import com.target.ufs.product.service.v2.action.ActionSupport;
import com.target.ufs.product.service.v2.guard.GuardContext;
import com.target.ufs.product.service.v2.support.LifecycleEventWriter;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * T13 / T14：参数版本五态动作 Handler（complete / lock / publish / rollback）。
 */
public final class ParamActionHandlers {

    private ParamActionHandlers() {
    }

    // ==================== 13. complete-param ====================

    @Component
    public static class CompleteParamHandler extends AbstractActionHandler {
        private final AurumProductParamVersionMapper paramVersionMapper;

        public CompleteParamHandler(ActionSupport support, AurumProductParamVersionMapper paramVersionMapper) {
            super(support);
            this.paramVersionMapper = paramVersionMapper;
        }

        @Override
        public ProductActionCodeEnum action() {
            return ProductActionCodeEnum.COMPLETE_PARAM;
        }

        @Override
        public ActionResponse handle(ActionRequest req) {
            AurumProduct p = s.load(req.getProductId());
            s.assertVersion(req.getExpectedVersion(), p);
            String versionId = s.paramVersionId(req, p);
            p.setCurrentParamVersionId(versionId);
            GuardContext ctx = s.context(p);
            s.requireAllowed(action(), ctx, p);

            AurumProductParamVersion v = s.requireParamStatus(versionId, "CONFIGURING");
            LifecycleEventWriter.Snapshot from = LifecycleEventWriter.Snapshot.of(p);
            v.setParamVersionStatus("COMPLETED");
            paramVersionMapper.updateById(v);

            s.touch(p);
            s.cas(p);
            String eventId = s.event(p, from, LifecycleEventTypeEnum.PARAM_COMPLETED,
                    "参数版本完成", versionId);
            s.audit(action(), AuditOperationTypeEnum.PARAM_COMPLETE, p,
                    "参数版本完成", "CONFIGURING", "COMPLETED");

            ActionResponse resp = s.response(p);
            resp.setEventId(eventId);
            return resp;
        }
    }

    // ==================== 14. lock-param ====================

    @Component
    public static class LockParamHandler extends AbstractActionHandler {
        private final AurumProductParamVersionMapper paramVersionMapper;

        public LockParamHandler(ActionSupport support, AurumProductParamVersionMapper paramVersionMapper) {
            super(support);
            this.paramVersionMapper = paramVersionMapper;
        }

        @Override
        public ProductActionCodeEnum action() {
            return ProductActionCodeEnum.LOCK_PARAM;
        }

        @Override
        public ActionResponse handle(ActionRequest req) {
            AurumProduct p = s.load(req.getProductId());
            s.assertVersion(req.getExpectedVersion(), p);
            String versionId = s.paramVersionId(req, p);
            p.setCurrentParamVersionId(versionId);
            GuardContext ctx = s.context(p);
            s.requireAllowed(action(), ctx, p);

            /* 锁定只校参数完整性，不校 1+9（契约补充说明 2） */
            AurumProductParamVersion v = s.requireParamStatus(versionId, "COMPLETED");
            LifecycleEventWriter.Snapshot from = LifecycleEventWriter.Snapshot.of(p);
            v.setParamVersionStatus("LOCKED");
            v.setLockedAt(s.now());
            v.setLockedBy(s.userContext().getOperatorIdStr());
            paramVersionMapper.updateById(v);

            s.touch(p);
            s.cas(p);
            String eventId = s.event(p, from, LifecycleEventTypeEnum.PARAM_LOCKED,
                    "参数版本锁定", versionId);
            s.audit(action(), AuditOperationTypeEnum.PARAM_LOCK, p,
                    "参数版本锁定", "COMPLETED", "LOCKED");

            ActionResponse resp = s.response(p);
            resp.setEventId(eventId);
            return resp;
        }
    }

    // ==================== 15. publish-param ====================

    @Component
    public static class PublishParamHandler extends AbstractActionHandler {
        private final AurumProductParamVersionMapper paramVersionMapper;

        public PublishParamHandler(ActionSupport support, AurumProductParamVersionMapper paramVersionMapper) {
            super(support);
            this.paramVersionMapper = paramVersionMapper;
        }

        @Override
        public ProductActionCodeEnum action() {
            return ProductActionCodeEnum.PUBLISH_PARAM;
        }

        @Override
        public ActionResponse handle(ActionRequest req) {
            AurumProduct p = s.load(req.getProductId());
            s.assertVersion(req.getExpectedVersion(), p);
            String versionId = s.paramVersionId(req, p);
            p.setCurrentParamVersionId(versionId);
            GuardContext ctx = s.context(p);
            s.requireAllowed(action(), ctx, p);

            AurumProductParamVersion v = s.requireParamStatus(versionId, "LOCKED");
            LifecycleEventWriter.Snapshot from = LifecycleEventWriter.Snapshot.of(p);
            v.setParamVersionStatus("PUBLISHED");
            v.setPublishedFlag("1");
            v.setPublishedAt(s.now());
            paramVersionMapper.updateById(v);

            s.touch(p);
            s.cas(p);
            String eventId = s.event(p, from, LifecycleEventTypeEnum.PARAM_PUBLISHED,
                    "参数版本发布", s.str(req, "approvalNo"));
            s.audit(action(), AuditOperationTypeEnum.PARAM_PUBLISH, p,
                    "参数版本发布", "LOCKED", "PUBLISHED");

            ActionResponse resp = s.response(p);
            resp.setEventId(eventId);
            return resp;
        }
    }

    // ==================== 16. rollback-param ====================

    @Component
    public static class RollbackParamHandler extends AbstractActionHandler {
        private final AurumProductParamVersionMapper paramVersionMapper;

        public RollbackParamHandler(ActionSupport support, AurumProductParamVersionMapper paramVersionMapper) {
            super(support);
            this.paramVersionMapper = paramVersionMapper;
        }

        @Override
        public ProductActionCodeEnum action() {
            return ProductActionCodeEnum.ROLLBACK_PARAM;
        }

        @Override
        public ActionResponse handle(ActionRequest req) {
            AurumProduct p = s.load(req.getProductId());
            s.assertVersion(req.getExpectedVersion(), p);
            GuardContext ctx = s.context(p);
            s.requireAllowed(action(), ctx, p);

            String targetId = s.required(req, "targetVersionId");
            AurumProductParamVersion target = s.loadParamVersion(targetId);
            if (target == null) {
                throw new V2BizException(ErrorCodeEnum.VERSION_NOT_EXIST);
            }
            if (!p.getProductCode().equals(target.getProductId())) {
                throw new V2BizException(ErrorCodeEnum.PARAM_INVALID_V2,
                        Map.of("fieldErrors", java.util.List.of(
                                Map.of("fieldCode", "targetVersionId", "code", "NOT_BELONG_TO_PRODUCT"))));
            }

            LifecycleEventWriter.Snapshot from = LifecycleEventWriter.Snapshot.of(p);
            AurumProductParamVersion current = s.loadParamVersion(p.getCurrentParamVersionId());
            if (current != null && !String.valueOf(current.getId()).equals(targetId)) {
                current.setParamVersionStatus("ARCHIVED");
                current.setArchivedAt(s.now());
                paramVersionMapper.updateById(current);
            }
            target.setParamVersionStatus("PUBLISHED");
            target.setPublishedFlag("1");
            target.setPublishedAt(s.now());
            paramVersionMapper.updateById(target);
            p.setCurrentParamVersionId(String.valueOf(target.getId()));

            s.touch(p);
            s.cas(p);
            String eventId = s.event(p, from, LifecycleEventTypeEnum.PARAM_ROLLBACK,
                    "参数版本回滚", targetId);
            s.audit(action(), AuditOperationTypeEnum.PARAM_ROLLBACK, p,
                    "参数版本回滚", current == null ? null : String.valueOf(current.getId()), targetId);

            ActionResponse resp = s.response(p);
            resp.setEventId(eventId);
            return resp;
        }
    }
}
