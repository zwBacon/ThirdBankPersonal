package com.target.ufs.deposit.config;

import com.baomidou.mybatisplus.core.handlers.MetaObjectHandler;
import com.target.ufs.deposit.common.DepositConstants;
import org.apache.ibatis.reflection.MetaObject;
import org.springframework.stereotype.Component;
import java.time.LocalDateTime;

@Component
public class MyMetaObjectHandler implements MetaObjectHandler {

    @Override
    public void insertFill(MetaObject metaObject) {
        this.strictInsertFill(metaObject, DepositConstants.FIELD_CREATE_TIME, LocalDateTime.class, LocalDateTime.now());
        // 没有 updateTime，不处理
    }

    @Override
    public void updateFill(MetaObject metaObject) {
        // 流水表无 updateTime，留空
    }
}