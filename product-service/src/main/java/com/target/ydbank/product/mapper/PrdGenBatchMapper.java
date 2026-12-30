package com.target.ydbank.product.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.target.ydbank.product.entity.PrdGenBatch;
import org.apache.ibatis.annotations.Mapper;

/**
 * 文件生成批次数据访问：基础 CRUD 由 {@link BaseMapper} 提供，
 * 批次进度以乐观锁（version）更新，避免异步执行与页面轮询并发覆盖。
 */
@Mapper
public interface PrdGenBatchMapper extends BaseMapper<PrdGenBatch> {
}
