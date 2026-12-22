package com.target.ufs.product.mapper.quota;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.target.ufs.product.entity.quota.AurumProductQuota;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface AurumProductQuotaMapper extends BaseMapper<AurumProductQuota> {

    /**
     * 文档 4.3：额度 occupy/release/confirm 必须使用数据库行锁
     * 注意：此方法必须在 @Transactional 事务内调用。
     */
    @Select("SELECT * FROM aurum_product_quota WHERE id = #{id} AND deleted_flag = '0' FOR UPDATE")
    AurumProductQuota selectByIdForUpdate(@Param("id") Long id);
}