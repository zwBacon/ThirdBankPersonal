package com.target.ufs.iam.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.target.ufs.common.core.exception.BizException;
import com.target.ufs.iam.common.CfgErrorCode;
import com.target.ufs.iam.dto.CfgRequests;
import com.target.ufs.iam.entity.AppEntity;
import com.target.ufs.iam.mapper.AppMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.List;

/**
 * 业务中心注册表管理。
 */
@Service
@RequiredArgsConstructor
public class AppService {

    private final AppMapper appMapper;

    public List<AppEntity> list(String status) {
        return appMapper.selectList(Wrappers.<AppEntity>lambdaQuery()
                .eq(StringUtils.hasText(status), AppEntity::getStatus, status)
                .orderByAsc(AppEntity::getSortNo));
    }

    public AppEntity update(Long id, CfgRequests.AppUpdateRequest request) {
        AppEntity entity = appMapper.selectById(id);
        if (entity == null) {
            throw new BizException(CfgErrorCode.NOT_FOUND);
        }
        if (StringUtils.hasText(request.getAppName())) {
            entity.setAppName(request.getAppName());
        }
        if (request.getIcon() != null) {
            entity.setIcon(request.getIcon());
        }
        if (request.getSortNo() != null) {
            entity.setSortNo(request.getSortNo());
        }
        if (request.getVisible() != null) {
            entity.setVisible(Integer.valueOf(1).equals(request.getVisible()) ? 1 : 0);
        }
        if (StringUtils.hasText(request.getStatus())) {
            entity.setStatus(request.getStatus());
        }
        if (request.getRemark() != null) {
            entity.setRemark(request.getRemark());
        }
        appMapper.updateById(entity);
        return entity;
    }
}
