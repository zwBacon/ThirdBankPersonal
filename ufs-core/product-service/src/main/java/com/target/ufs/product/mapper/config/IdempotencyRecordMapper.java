package com.target.ufs.product.mapper.config;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.target.ufs.product.entity.config.IdempotencyRecord;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface IdempotencyRecordMapper extends BaseMapper<IdempotencyRecord> {

    /** 7 天前已结束的记录归档（不物理删除，便于排查）。 */
    @Update("UPDATE aurum_idempotency_record SET status = 'ARCHIVED', updated_at = now() "
            + "WHERE status IN ('SUCCESS','FAILED') AND created_at < now() - interval '7 day'")
    int archiveExpired();

    /** 崩溃遗留的 IN_PROGRESS 记录：超 10 分钟置 FAILED，允许重试。 */
    @Update("UPDATE aurum_idempotency_record SET status = 'FAILED', updated_at = now() "
            + "WHERE status = 'IN_PROGRESS' AND created_at < now() - interval '10 minute'")
    int failStale();
}
