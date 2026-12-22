package com.target.ufs.product.mapper.quota;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.target.ufs.product.entity.quota.AurumProductQuotaFreezeRecord;
import org.apache.ibatis.annotations.Mapper;

/**
 * 额度冻结记录 Mapper（v2.1.0 新增）。
 *
 * <p>无自定义 SQL：所有查询用 {@link BaseMapper} + {@code LambdaQueryWrapper} 表达。</p>
 */
@Mapper
public interface AurumProductQuotaFreezeRecordMapper extends BaseMapper<AurumProductQuotaFreezeRecord> {
}
