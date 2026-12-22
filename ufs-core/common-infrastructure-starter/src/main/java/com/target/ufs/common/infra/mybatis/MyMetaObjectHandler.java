package com.target.ufs.common.infra.mybatis;

import com.baomidou.mybatisplus.core.handlers.MetaObjectHandler;
import com.target.ufs.common.core.constant.CommonConstants;
import com.target.ufs.common.core.context.UserContext;
import com.target.ufs.common.core.util.DateTimeUtils;
import org.apache.ibatis.reflection.MetaObject;

import java.time.format.DateTimeFormatter;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 审计字段自动填充（S4 starter 统一实现）。
 *
 * <p><b>字段</b>：{@code createdBy / createdAt / updatedBy / updatedAt / version / deletedFlag}。</p>
 *
 * <p><b>时间格式</b>：由 {@link MybatisPlusProperties#getAuditTimeFormat()} 决定（默认 19 位；
 * 产品中心过渡期配 23 位保持 DB 行为，见 D3）。</p>
 *
 * <p><b>操作人</b>：从 {@link UserContext#getOperatorIdStr()} 取。</p>
 *
 * @author ufs-core
 */
public class MyMetaObjectHandler implements MetaObjectHandler {

    private final UserContext userContext;
    private final MybatisPlusProperties props;

    /**
     * 格式缓存（pattern → DateTimeFormatter）；避免高频 insert/update 重复 new。
     */
    private static final Map<String, DateTimeFormatter> FORMATTERS = new ConcurrentHashMap<>();

    public MyMetaObjectHandler(UserContext userContext, MybatisPlusProperties props) {
        this.userContext = userContext;
        this.props = props;
    }

    @Override
    public void insertFill(MetaObject metaObject) {
        String now = currentTime();
        String op = userContext.getOperatorIdStr();
        this.strictInsertFill(metaObject, CommonConstants.FIELD_CREATED_BY, String.class, op);
        this.strictInsertFill(metaObject, CommonConstants.FIELD_CREATED_AT, String.class, now);
        this.strictInsertFill(metaObject, CommonConstants.FIELD_UPDATED_BY, String.class, op);
        this.strictInsertFill(metaObject, CommonConstants.FIELD_UPDATED_AT, String.class, now);
        this.strictInsertFill(metaObject, CommonConstants.FIELD_VERSION, Integer.class, CommonConstants.INITIAL_VERSION);
        this.strictInsertFill(metaObject, CommonConstants.FIELD_DELETED_FLAG, String.class, CommonConstants.LOGIC_NOT_DELETED);
    }

    @Override
    public void updateFill(MetaObject metaObject) {
        this.strictUpdateFill(metaObject, CommonConstants.FIELD_UPDATED_BY, String.class, userContext.getOperatorIdStr());
        this.strictUpdateFill(metaObject, CommonConstants.FIELD_UPDATED_AT, String.class, currentTime());
    }

    private String currentTime() {
        String pattern = props.getAuditTimeFormat();
        if (pattern == null || pattern.isBlank()) {
            return DateTimeUtils.nowStr();
        }
        DateTimeFormatter fmt = FORMATTERS.computeIfAbsent(pattern, DateTimeFormatter::ofPattern);
        return java.time.LocalDateTime.now().format(fmt);
    }
}
