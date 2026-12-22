package com.target.ufs.product.mapper.product;

import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/**
 * 产品编码按日序列表 Mapper（v2.0.0+ 加固，PRODUCT_CODE_REFACTOR）。
 *
 * <p>仅用于 Redis 不可用时的兜底序列；正常路径不触碰本表。</p>
 *
 * <p><b>并发安全</b>：{@link #upsertAndIncrement(String)} 基于 PostgreSQL
 * {@code INSERT ... ON CONFLICT DO UPDATE}，单语句原子，无需事务。</p>
 *
 * <p><b>注意</b>：SQL 为 PostgreSQL 方言；若迁移到 MySQL 需改
 * {@code ON DUPLICATE KEY UPDATE}。</p>
 */
@Mapper
public interface AurumProductCodeSeqMapper {

    /**
     * 当日序列 +1（不存在则插入 1）。返回受影响行数（1 表示成功）。
     *
     * @param bizDate yyyyMMdd
     */
    @Insert("""
        INSERT INTO aurum_product_code_seq (biz_date, seq, updated_at)
        VALUES (#{bizDate}, 1, now())
        ON CONFLICT (biz_date) DO UPDATE
        SET seq = aurum_product_code_seq.seq + 1, updated_at = now()
        """)
    int upsertAndIncrement(@Param("bizDate") String bizDate);

    /** 查询当日当前序列（upsert 之后调用） */
    @Select("SELECT seq FROM aurum_product_code_seq WHERE biz_date = #{bizDate}")
    Long selectSeq(@Param("bizDate") String bizDate);
}
