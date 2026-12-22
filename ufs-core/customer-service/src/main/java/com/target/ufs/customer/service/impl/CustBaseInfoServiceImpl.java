package com.target.ufs.customer.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.target.ufs.customer.common.CustomerConstants;
import com.target.ufs.customer.common.CustomerMessageConstants;
import com.target.ufs.customer.common.enums.CustStatusEnum;
import com.target.ufs.customer.dto.request.CustPageRequest;
import com.target.ufs.customer.dto.response.CustVO;
import com.target.ufs.customer.entity.CustBaseInfoEntity;
import com.target.ufs.customer.mapper.CustBaseInfoMapper;
import com.target.ufs.customer.service.CustBaseInfoService;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;

@Service
public class CustBaseInfoServiceImpl extends ServiceImpl<CustBaseInfoMapper, CustBaseInfoEntity> implements CustBaseInfoService {

    @Override
    public IPage<CustVO> pageQuery(CustPageRequest request) {
        Page<CustBaseInfoEntity> page = new Page<>(request.getPageNum(), request.getPageSize());

        LambdaQueryWrapper<CustBaseInfoEntity> wrapper = new LambdaQueryWrapper<>();
        // 逻辑删除过滤（自动处理）
        wrapper.eq(CustBaseInfoEntity::getIsDeleted, CustomerConstants.LOGIC_NOT_DELETED);

        // 多条件模糊搜索
        if (StringUtils.hasText(request.getKeyword())) {
            wrapper.and(w -> w
                    .like(CustBaseInfoEntity::getCustName, request.getKeyword())
                    .or()
                    .like(CustBaseInfoEntity::getIdNo, request.getKeyword())
                    .or()
                    .like(CustBaseInfoEntity::getMobile, request.getKeyword())
            );
        }
        // 精确查询：证件类型
        if (request.getIdType() != null) {
            wrapper.eq(CustBaseInfoEntity::getIdType, request.getIdType());
        }
        // 精确查询：证件号（可能用于精确匹配）
        if (StringUtils.hasText(request.getIdNo())) {
            wrapper.eq(CustBaseInfoEntity::getIdNo, request.getIdNo());
        }
        // 状态筛选
        if (request.getStatus() != null) {
            wrapper.eq(CustBaseInfoEntity::getStatus, request.getStatus());
        }
        // 风险等级筛选
        if (request.getRiskLevel() != null) {
            wrapper.eq(CustBaseInfoEntity::getRiskLevel, request.getRiskLevel());
        }
        // 管理机构筛选
        if (StringUtils.hasText(request.getManageOrgId())) {
            wrapper.eq(CustBaseInfoEntity::getManageOrgId, request.getManageOrgId());
        }
        // 客户类型
        if (request.getCustType() != null) {
            wrapper.eq(CustBaseInfoEntity::getCustType, request.getCustType());
        }

        wrapper.orderByDesc(CustBaseInfoEntity::getCreateTime);

        IPage<CustBaseInfoEntity> entityPage = this.page(page, wrapper);

        // 转换为VO（可用于脱敏处理）
        return entityPage.convert(entity -> {
            CustVO vo = new CustVO();
            BeanUtils.copyProperties(entity, vo);
            // 如需要对 id_no 脱敏，可在此处理，但推荐在 Controller 层或专门的服务层做
            return vo;
        });
    }

    @Override
    public CustBaseInfoEntity getByIdTypeAndIdNo(Integer idType, String idNo) {
        LambdaQueryWrapper<CustBaseInfoEntity> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(CustBaseInfoEntity::getIdType, idType)
               .eq(CustBaseInfoEntity::getIdNo, idNo)
               .eq(CustBaseInfoEntity::getIsDeleted, CustomerConstants.LOGIC_NOT_DELETED);
        return this.getOne(wrapper);
    }

    @Override
    @Transactional
    public boolean createCustomer(CustBaseInfoEntity entity) {
        // 校验证件唯一性（可选，数据库有唯一索引，但提前拦截可返回友好错误）
        CustBaseInfoEntity exist = getByIdTypeAndIdNo(entity.getIdType(), entity.getIdNo());
        if (exist != null) {
            throw new RuntimeException(CustomerMessageConstants.ID_DUPLICATE);
        }
        // 设置必填字段默认值
        if (entity.getOpenTime() == null) {
            entity.setOpenTime(LocalDateTime.now());
        }
        if (entity.getStatus() == null) {
            entity.setStatus(CustStatusEnum.NORMAL.getCode());  // 默认正常
        }
        if (entity.getVersion() == null) {
            entity.setVersion(CustomerConstants.INITIAL_VERSION);
        }
        return this.save(entity);
    }

    @Override
    @Transactional
    public boolean updateCustomer(CustBaseInfoEntity entity) {
        // 乐观锁由 @Version 自动处理，更新时 version 会 +1
        // 如果更新证件号，需校验唯一性（排除自身）
        if (entity.getIdType() != null && StringUtils.hasText(entity.getIdNo())) {
            CustBaseInfoEntity exist = getByIdTypeAndIdNo(entity.getIdType(), entity.getIdNo());
            if (exist != null && !exist.getCustId().equals(entity.getCustId())) {
                throw new RuntimeException(CustomerMessageConstants.ID_USED_BY_OTHER);
            }
        }
        return this.updateById(entity);
    }

    @Override
    @Transactional
    public boolean deleteCustomer(Long custId) {
        // 逻辑删除（@TableLogic 自动处理）
        return this.removeById(custId);
    }

    @Override
    public CustBaseInfoEntity getCustomerDetail(Long custId) {
        return this.getById(custId);
    }
}