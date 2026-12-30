package com.target.ydbank.product.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.target.ydbank.product.entity.PrdProductChannel;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

/**
 * 产品销售渠道数据访问：渠道配置、渠道发布与下线。
 * <p>
 * 依据《产品中心》11.8：渠道发布状态随上下架管理维护，发布与下线均使用条件更新（R-034）。
 */
@Mapper
public interface PrdProductChannelMapper extends BaseMapper<PrdProductChannel> {

    /**
     * 查询产品的全部销售渠道，按渠道编码升序。
     */
    @Select("""
            SELECT * FROM prd_product_channel
             WHERE product_id = #{productId}
               AND del_flag = 0
             ORDER BY channel_code, id
            """)
    List<PrdProductChannel> selectByProduct(@Param("productId") Long productId);

    /**
     * 批量查询多个产品的销售渠道，用于可售产品视图批量回显。
     */
    @Select("""
            <script>
            SELECT * FROM prd_product_channel
             WHERE del_flag = 0
               AND product_id IN
            <foreach collection="productIds" item="productId" open="(" separator="," close=")">
                #{productId}
            </foreach>
             ORDER BY product_id, channel_code, id
            </script>
            """)
    List<PrdProductChannel> selectByProducts(@Param("productIds") Collection<Long> productIds);

    /**
     * 统计产品已发布渠道数：上架前渠道配置校验使用。
     */
    @Select("""
            SELECT COUNT(1) FROM prd_product_channel
             WHERE product_id = #{productId}
               AND publish_status = 'PUBLISHED'
               AND del_flag = 0
            """)
    long countPublished(@Param("productId") Long productId);

    /**
     * 渠道发布状态条件更新：仅当当前状态与目标不同才更新，返回 0 表示无需更新或渠道不存在。
     */
    @Update("""
            UPDATE prd_product_channel
               SET publish_status = #{targetStatus},
                   publish_time = COALESCE(#{publishTime,jdbcType=TIMESTAMP}, publish_time),
                   update_by = COALESCE(#{operatorId}, update_by),
                   update_time = CURRENT_TIMESTAMP,
                   version = version + 1
             WHERE product_id = #{productId}
               AND channel_code = #{channelCode}
               AND publish_status <> #{targetStatus}
               AND del_flag = 0
            """)
    int updatePublishStatus(@Param("productId") Long productId,
                            @Param("channelCode") String channelCode,
                            @Param("targetStatus") String targetStatus,
                            @Param("publishTime") LocalDateTime publishTime,
                            @Param("operatorId") Long operatorId);

    /**
     * 批量渠道下线：产品下架时把已发布渠道统一置为已下线。
     */
    @Update("""
            UPDATE prd_product_channel
               SET publish_status = 'OFFLINE',
                   update_by = COALESCE(#{operatorId}, update_by),
                   update_time = CURRENT_TIMESTAMP,
                   version = version + 1
             WHERE product_id = #{productId}
               AND publish_status = 'PUBLISHED'
               AND del_flag = 0
            """)
    int offlinePublished(@Param("productId") Long productId, @Param("operatorId") Long operatorId);

    /**
     * 指定渠道下线。
     */
    @Update("""
            <script>
            UPDATE prd_product_channel
               SET publish_status = 'OFFLINE',
                   update_by = COALESCE(#{operatorId}, update_by),
                   update_time = CURRENT_TIMESTAMP,
                   version = version + 1
             WHERE product_id = #{productId}
               AND publish_status = 'PUBLISHED'
               AND del_flag = 0
               AND channel_code IN
            <foreach collection="channelCodes" item="channelCode" open="(" separator="," close=")">
                #{channelCode}
            </foreach>
            </script>
            """)
    int offlineChannels(@Param("productId") Long productId,
                        @Param("channelCodes") Collection<String> channelCodes,
                        @Param("operatorId") Long operatorId);

    /**
     * 按渠道查询已发布该渠道的产品 ID，用于可售产品视图渠道过滤。
     */
    @Select("""
            SELECT DISTINCT product_id FROM prd_product_channel
             WHERE channel_code = #{channelCode}
               AND publish_status = 'PUBLISHED'
               AND del_flag = 0
            """)
    List<Long> selectProductIdsByChannel(@Param("channelCode") String channelCode);
}
