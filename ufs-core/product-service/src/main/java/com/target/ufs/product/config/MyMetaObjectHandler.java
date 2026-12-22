package com.target.ufs.product.config;

import com.baomidou.mybatisplus.core.handlers.MetaObjectHandler;
import com.target.ufs.product.common.ProductConstants;
import com.target.ufs.product.common.context.UserContext;
import com.target.ufs.product.common.util.ProductDateRangeUtils;
import lombok.RequiredArgsConstructor;
import org.apache.ibatis.reflection.MetaObject;
import org.springframework.stereotype.Component;

/**
 * MyBatis-Plus 审计字段自动填充。
 * <p>B6：操作人从 {@link UserContext} 读取。</p>
 */
@Component
@RequiredArgsConstructor
public class MyMetaObjectHandler implements MetaObjectHandler {

    private final UserContext userContext;

    @Override
    public void insertFill(MetaObject metaObject) {
        String now = ProductDateRangeUtils.nowStr();
        String op = userContext.getOperatorIdStr();
        this.strictInsertFill(metaObject, ProductConstants.FIELD_CREATED_BY, String.class, op);
        this.strictInsertFill(metaObject, ProductConstants.FIELD_CREATED_AT, String.class, now);
        this.strictInsertFill(metaObject, ProductConstants.FIELD_UPDATED_BY, String.class, op);
        this.strictInsertFill(metaObject, ProductConstants.FIELD_UPDATED_AT, String.class, now);
        this.strictInsertFill(metaObject, ProductConstants.FIELD_VERSION, Integer.class, ProductConstants.INITIAL_VERSION);
        this.strictInsertFill(metaObject, ProductConstants.FIELD_DELETED_FLAG, String.class, ProductConstants.LOGIC_NOT_DELETED_STR);
    }

    @Override
    public void updateFill(MetaObject metaObject) {
        this.strictUpdateFill(metaObject, ProductConstants.FIELD_UPDATED_BY, String.class, userContext.getOperatorIdStr());
        this.strictUpdateFill(metaObject, ProductConstants.FIELD_UPDATED_AT, String.class, ProductDateRangeUtils.nowStr());
    }
}
