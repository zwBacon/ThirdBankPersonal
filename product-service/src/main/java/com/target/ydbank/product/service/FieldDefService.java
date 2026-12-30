package com.target.ydbank.product.service;

import com.target.ydbank.product.dto.FieldDefAddDTO;
import com.target.ydbank.product.dto.FieldDefQueryDTO;
import com.target.ydbank.product.dto.FieldDefSnapshotVO;
import com.target.ydbank.product.dto.FieldDefUpdateDTO;
import com.target.ydbank.product.dto.FieldDefVO;
import com.target.ydbank.product.dto.FieldDefVersionVO;

import java.util.List;

/**
 * 产品字段定义管理：按产品类型配置字段、字段定义版本管理与版本快照。
 * <p>
 * 依据《产品中心》11.2、《附录 C》R-024：字段定义带版本，产品创建时快照版本；
 * 字段定义的任何变更（新增、修改、启停）均生成新版本，历史版本只读，
 * 因此不影响已创建产品。
 */
public interface FieldDefService {

    /**
     * 新增字段定义：生成新的字段定义版本，字段编码在当前版本内唯一。
     *
     * @return 新字段定义 ID
     */
    Long add(FieldDefAddDTO dto, String idempotentKey);

    /**
     * 修改字段定义：仅当前版本可改，生成新版本，字段编码不可修改。
     */
    void update(Long fieldId, FieldDefUpdateDTO dto, String idempotentKey);

    /**
     * 启用字段定义：生成新版本，仅在当前版本上操作。
     */
    void enable(Long fieldId, String idempotentKey);

    /**
     * 停用字段定义：生成新版本，仅在当前版本上操作。
     */
    void disable(Long fieldId, String idempotentKey);

    /**
     * 查询字段定义清单，未指定版本时返回当前版本。
     */
    List<FieldDefVO> list(FieldDefQueryDTO query);

    /**
     * 查询字段定义版本清单，最新版本在前并标记当前版本。
     */
    List<FieldDefVersionVO> versions(Long prodTypeId);

    /**
     * 生成字段定义版本快照（R-024）：产品创建时调用，返回当前版本号与字段清单。
     */
    FieldDefSnapshotVO snapshot(Long prodTypeId);
}
