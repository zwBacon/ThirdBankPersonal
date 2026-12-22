package com.target.ufs.product.service.impl.catalog;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.target.ufs.common.core.exception.BizException;
import com.target.ufs.product.common.enums.BoolStrEnum;
import com.target.ufs.product.common.enums.ErrorCodeEnum;
import com.target.ufs.product.common.util.ProductDateRangeUtils;
import com.target.ufs.product.dto.request.catalog.CatalogSaveReq;
import com.target.ufs.product.dto.response.catalog.CatalogNodeVO;
import com.target.ufs.product.entity.catalog.AurumProductCatalog;
import com.target.ufs.product.entity.product.AurumProduct;
import com.target.ufs.product.mapper.catalog.AurumProductCatalogMapper;
import com.target.ufs.product.mapper.product.AurumProductMapper;
import com.target.ufs.product.service.catalog.ProductCatalogService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class ProductCatalogServiceImpl implements ProductCatalogService {

    private static final int MAX_LEVEL = 5;

    private final AurumProductCatalogMapper catalogMapper;
    private final AurumProductMapper productMapper;

    /* ==================== 树 ==================== */

    @Override
    public List<CatalogNodeVO> tree(String productType) {
        LambdaQueryWrapper<AurumProductCatalog> qw = new LambdaQueryWrapper<AurumProductCatalog>()
                .orderByAsc(AurumProductCatalog::getSortOrder);
        if (StringUtils.hasText(productType)) {
            qw.eq(AurumProductCatalog::getProductTypeMapping, productType);
        }
        List<AurumProductCatalog> all = catalogMapper.selectList(qw);
        if (all.isEmpty()) return List.of();

        // 批量拉挂载产品数（一次聚合）
        List<Long> ids = all.stream().map(AurumProductCatalog::getId).toList();
        Map<Long, Integer> countMap = batchCountProducts(ids);

        Map<String, CatalogNodeVO> nodeMap = new HashMap<>();
        for (AurumProductCatalog c : all) {
            CatalogNodeVO vo = CatalogNodeVO.of(c);
            vo.setMappingComplete(isMappingComplete(c));
            vo.setProductCount(countMap.getOrDefault(c.getId(), 0));
            vo.setHasChildren(false);
            nodeMap.put(String.valueOf(c.getId()), vo);
        }

        List<CatalogNodeVO> roots = new ArrayList<>();
        for (AurumProductCatalog c : all) {
            CatalogNodeVO node = nodeMap.get(String.valueOf(c.getId()));
            String parentId = StringUtils.hasText(c.getParentId()) ? c.getParentId() : "0";
            if ("0".equals(parentId)) {
                roots.add(node);
            } else {
                CatalogNodeVO parent = nodeMap.get(parentId);
                if (parent == null) {
                    roots.add(node);
                } else {
                    parent.getChildren().add(node);
                    parent.setHasChildren(true);
                }
            }
        }
        sortRecursively(roots);
        return roots;
    }

    /* ==================== 分页 ==================== */

    @Override
    public Page<CatalogNodeVO> page(Integer pageNum, Integer pageSize,
                                    String parentId, String keyword, String businessLine,
                                    String productType) {
        Page<AurumProductCatalog> entityPage = new Page<>(pageNum, pageSize);
        LambdaQueryWrapper<AurumProductCatalog> w = new LambdaQueryWrapper<>();
        w.eq(StringUtils.hasText(parentId), AurumProductCatalog::getParentId, parentId)
                .and(StringUtils.hasText(keyword), x -> x
                        .like(AurumProductCatalog::getCatalogName, keyword)
                        .or()
                        .like(AurumProductCatalog::getCatalogCode, keyword))
                .eq(StringUtils.hasText(businessLine), AurumProductCatalog::getBusinessLine, businessLine)
                .eq(StringUtils.hasText(productType), AurumProductCatalog::getProductTypeMapping, productType)
                .orderByAsc(AurumProductCatalog::getSortOrder);
        entityPage = catalogMapper.selectPage(entityPage, w);

        // 转 VO + 派生字段
        List<AurumProductCatalog> records = entityPage.getRecords();
        Map<Long, Integer> countMap = records.isEmpty()
                ? Map.of()
                : batchCountProducts(records.stream().map(AurumProductCatalog::getId).toList());

        List<CatalogNodeVO> voList = new ArrayList<>(records.size());
        for (AurumProductCatalog c : records) {
            CatalogNodeVO vo = CatalogNodeVO.of(c);
            vo.setMappingComplete(isMappingComplete(c));
            vo.setProductCount(countMap.getOrDefault(c.getId(), 0));
            voList.add(vo);
        }
        Page<CatalogNodeVO> voPage = new Page<>(entityPage.getCurrent(), entityPage.getSize(), entityPage.getTotal());
        voPage.setRecords(voList);
        return voPage;
    }

    /* ==================== 详情 ==================== */

    @Override
    public CatalogNodeVO detail(Long id) {
        AurumProductCatalog c = catalogMapper.selectById(id);
        if (c == null) throw new BizException(ErrorCodeEnum.PRODUCT_NOT_EXIST);

        CatalogNodeVO vo = CatalogNodeVO.of(c);
        vo.setMappingComplete(isMappingComplete(c));
        vo.setProductCount(countByCatalogId(String.valueOf(id)));
        vo.setHasChildren(existsByParentId(String.valueOf(id)));
        return vo;
    }

    /* ==================== 新增 ==================== */

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long create(CatalogSaveReq req, Long operatorId) {
        // ① 编码唯一
        Long dup = catalogMapper.selectCount(new LambdaQueryWrapper<AurumProductCatalog>()
                .eq(AurumProductCatalog::getCatalogCode, req.getCatalogCode()));
        if (dup != null && dup > 0) throw new BizException(ErrorCodeEnum.CATALOG_CODE_DUPLICATE);

        String parentId = StringUtils.hasText(req.getParentId()) ? req.getParentId() : "0";
        int level = 1;

        if (!"0".equals(parentId)) {
            AurumProductCatalog parent = catalogMapper.selectById(parentId);
            if (parent == null) throw new BizException(ErrorCodeEnum.CATALOG_PARENT_INVALID);
            level = (parent.getLevel() == null ? 1 : parent.getLevel()) + 1;
            if (level > MAX_LEVEL) throw new BizException(ErrorCodeEnum.CATALOG_PARENT_INVALID);

            // ② 父节点有产品挂载 → 不允许新增子节点（防父节点从叶子变非叶子）
            int parentProductCount = countByCatalogId(parentId);
            if (parentProductCount > 0) {
                throw new BizException(ErrorCodeEnum.CATALOG_HAS_PRODUCTS_CANNOT_ADD_CHILD);
            }

            // ③ 子节点强制继承父节点映射（业务条线 + 3 映射）
            req.setBusinessLine(parent.getBusinessLine());
            req.setProductTypeMapping(parent.getProductTypeMapping());
            req.setMajorCategory(parent.getMajorCategory());
            req.setSubCategory(parent.getSubCategory());

            parent.setLeafFlag(BoolStrEnum.FALSE.getCode());
            parent.setUpdatedBy(String.valueOf(operatorId));
            parent.setUpdatedAt(ProductDateRangeUtils.nowStr());
            catalogMapper.updateById(parent);
        }

        AurumProductCatalog c = new AurumProductCatalog();
        c.setCatalogCode(req.getCatalogCode());
        c.setCatalogName(req.getCatalogName());
        c.setParentId(parentId);
        c.setSortOrder(StringUtils.hasText(req.getSortOrder()) ? req.getSortOrder() : "0");
        c.setLevel(level);
        c.setLeafFlag(BoolStrEnum.TRUE.getCode());
        c.setBusinessLine(req.getBusinessLine());
        c.setEnabledFlag(StringUtils.hasText(req.getEnabledFlag()) ? req.getEnabledFlag() : BoolStrEnum.TRUE.getCode());
        c.setProductTypeMapping(req.getProductTypeMapping());
        c.setMajorCategory(req.getMajorCategory());
        c.setSubCategory(req.getSubCategory());
        catalogMapper.insert(c);
        return c.getId();
    }

    /* ==================== 更新 ==================== */

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void update(Long id, CatalogSaveReq req, Long operatorId) {
        AurumProductCatalog c = catalogMapper.selectById(id);
        if (c == null) throw new BizException(ErrorCodeEnum.PRODUCT_NOT_EXIST);

        // 编码唯一
        if (StringUtils.hasText(req.getCatalogCode()) && !req.getCatalogCode().equals(c.getCatalogCode())) {
            Long dup = catalogMapper.selectCount(new LambdaQueryWrapper<AurumProductCatalog>()
                    .eq(AurumProductCatalog::getCatalogCode, req.getCatalogCode())
                    .ne(AurumProductCatalog::getId, id));
            if (dup != null && dup > 0) throw new BizException(ErrorCodeEnum.CATALOG_CODE_DUPLICATE);
            c.setCatalogCode(req.getCatalogCode());
        }
        if (StringUtils.hasText(req.getCatalogName())) c.setCatalogName(req.getCatalogName());
        if (req.getSortOrder() != null) c.setSortOrder(req.getSortOrder());
        if (StringUtils.hasText(req.getBusinessLine())) c.setBusinessLine(req.getBusinessLine());
        if (StringUtils.hasText(req.getEnabledFlag())) c.setEnabledFlag(req.getEnabledFlag());

        // 映射字段更新
        if (req.getProductTypeMapping() != null) c.setProductTypeMapping(req.getProductTypeMapping());
        if (req.getMajorCategory() != null) c.setMajorCategory(req.getMajorCategory());
        if (req.getSubCategory() != null) c.setSubCategory(req.getSubCategory());

        // 父节点变更
        if (StringUtils.hasText(req.getParentId()) && !req.getParentId().equals(c.getParentId())) {
            // ① 有产品挂载 → 不允许改父节点（路径失效）
            int productCount = countByCatalogId(String.valueOf(id));
            if (productCount > 0) {
                throw new BizException(ErrorCodeEnum.CATALOG_HAS_PRODUCTS_CANNOT_MOVE);
            }
            // ② 环检测
            assertNoCycle(id, req.getParentId());

            // ③ 子节点强制继承新父节点的映射
            if (!"0".equals(req.getParentId())) {
                AurumProductCatalog newParent = catalogMapper.selectById(req.getParentId());
                if (newParent == null) throw new BizException(ErrorCodeEnum.CATALOG_PARENT_INVALID);
                c.setBusinessLine(newParent.getBusinessLine());
                c.setProductTypeMapping(newParent.getProductTypeMapping());
                c.setMajorCategory(newParent.getMajorCategory());
                c.setSubCategory(newParent.getSubCategory());
            }

            c.setParentId(req.getParentId());
            c.setLevel(calcLevel(req.getParentId()));
        }
        c.setUpdatedBy(String.valueOf(operatorId));
        c.setUpdatedAt(ProductDateRangeUtils.nowStr());
        catalogMapper.updateById(c);
    }

    /* ==================== 删除（顺手修父节点 leafFlag 回刷） ==================== */

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        AurumProductCatalog c = catalogMapper.selectById(id);
        if (c == null) throw new BizException(ErrorCodeEnum.PRODUCT_NOT_EXIST);

        Long children = catalogMapper.selectCount(new LambdaQueryWrapper<AurumProductCatalog>()
                .eq(AurumProductCatalog::getParentId, String.valueOf(id)));
        if (children != null && children > 0) throw new BizException(ErrorCodeEnum.CATALOG_HAS_CHILDREN);

        int refs = countByCatalogId(String.valueOf(id));
        if (refs > 0) throw new BizException(ErrorCodeEnum.CATALOG_REFERENCED);

        catalogMapper.deleteById(id);

        // 回刷父节点 leafFlag（删除后若父节点已无子节点，恢复为叶子）
        if (StringUtils.hasText(c.getParentId()) && !"0".equals(c.getParentId())) {
            String parentIdStr = c.getParentId();
            Long remainChildren = catalogMapper.selectCount(new LambdaQueryWrapper<AurumProductCatalog>()
                    .eq(AurumProductCatalog::getParentId, parentIdStr));
            AurumProductCatalog parent = catalogMapper.selectById(Long.valueOf(parentIdStr));
            if (parent != null) {
                boolean newLeaf = (remainChildren == null || remainChildren == 0);
                String targetLeaf = newLeaf ? BoolStrEnum.TRUE.getCode() : BoolStrEnum.FALSE.getCode();
                if (!targetLeaf.equals(parent.getLeafFlag())) {
                    parent.setLeafFlag(targetLeaf);
                    catalogMapper.updateById(parent);
                }
            }
        }
    }

    /* ==================== 挂产品守卫（核心：映射完整性强制） ==================== */

    @Override
    public AurumProductCatalog requireLeafEnabled(String catalogId) {
        if (!StringUtils.hasText(catalogId)) throw new BizException(ErrorCodeEnum.CATALOG_PARENT_INVALID);
        AurumProductCatalog c = catalogMapper.selectById(catalogId);
        if (c == null
                || !BoolStrEnum.TRUE.getCode().equalsIgnoreCase(c.getEnabledFlag())
                || !BoolStrEnum.TRUE.getCode().equalsIgnoreCase(c.getLeafFlag())) {
            throw new BizException(ErrorCodeEnum.CATALOG_PARENT_INVALID);
        }
        // 新增：叶子节点必须映射完整才允许挂产品
        if (!isMappingComplete(c)) {
            throw new BizException(ErrorCodeEnum.CATALOG_MAPPING_INCOMPLETE);
        }
        return c;
    }

    /* ==================== 原有方法（保持不变） ==================== */

    @Override
    public Set<String> selfAndDescendantIds(String catalogId) {
        if (!StringUtils.hasText(catalogId)) return Set.of();
        List<AurumProductCatalog> all = catalogMapper.selectList(null);
        Map<String, List<String>> children = new HashMap<>();
        for (AurumProductCatalog c : all) {
            children.computeIfAbsent(c.getParentId() == null ? "0" : c.getParentId(), k -> new ArrayList<>())
                    .add(String.valueOf(c.getId()));
        }
        Set<String> result = new LinkedHashSet<>();
        Deque<String> queue = new ArrayDeque<>();
        queue.add(catalogId);
        while (!queue.isEmpty()) {
            String cur = queue.poll();
            if (!result.add(cur)) continue;
            queue.addAll(children.getOrDefault(cur, List.of()));
        }
        return result;
    }

    @Override
    public String fullPathName(String catalogId) {
        if (!StringUtils.hasText(catalogId)) return null;
        List<String> names = new ArrayList<>();
        String cur = catalogId;
        Set<String> visited = new HashSet<>();
        while (StringUtils.hasText(cur) && !"0".equals(cur) && visited.add(cur)) {
            AurumProductCatalog c = catalogMapper.selectById(cur);
            if (c == null) break;
            names.add(0, c.getCatalogName());
            cur = c.getParentId();
        }
        return names.isEmpty() ? null : String.join(" / ", names);
    }

    @Override
    public Map<String, String> pathNames(java.util.Collection<String> catalogIds) {
        if (catalogIds == null || catalogIds.isEmpty()) return Map.of();
        Map<String, AurumProductCatalog> all = new HashMap<>();
        for (AurumProductCatalog c : catalogMapper.selectList(null)) {
            all.put(String.valueOf(c.getId()), c);
        }
        Map<String, String> result = new HashMap<>();
        for (String id : catalogIds) {
            List<String> names = new ArrayList<>();
            Set<String> visited = new HashSet<>();
            String cur = id;
            while (StringUtils.hasText(cur) && !"0".equals(cur) && visited.add(cur)) {
                AurumProductCatalog c = all.get(cur);
                if (c == null) break;
                names.add(0, c.getCatalogName());
                cur = c.getParentId();
            }
            result.put(id, String.join(" / ", names));
        }
        return result;
    }

    /* ==================== 私有辅助 ==================== */

    /** 映射是否完整：3 映射 + 条线均非空 */
    private boolean isMappingComplete(AurumProductCatalog c) {
        return StringUtils.hasText(c.getProductTypeMapping())
                && StringUtils.hasText(c.getMajorCategory())
                && StringUtils.hasText(c.getSubCategory())
                && StringUtils.hasText(c.getBusinessLine());
    }

    /** 批量统计每个目录挂载产品数（一次 GROUP BY） */
    private Map<Long, Integer> batchCountProducts(List<Long> catalogIds) {
        if (catalogIds == null || catalogIds.isEmpty()) return Map.of();
        List<String> idStrs = catalogIds.stream().map(String::valueOf).toList();
        QueryWrapper<AurumProduct> qw = new QueryWrapper<>();
        qw.select("product_catalog_id AS catalogId", "COUNT(*) AS cnt")
                .in("product_catalog_id", idStrs)
                .groupBy("product_catalog_id");
        List<Map<String, Object>> rows = productMapper.selectMaps(qw);
        Map<Long, Integer> result = new HashMap<>();
        for (Map<String, Object> row : rows) {
            Object cid = row.get("catalogId");
            Object cnt = row.get("cnt");
            if (cid != null && cnt != null) {
                result.put(Long.valueOf(String.valueOf(cid)), ((Number) cnt).intValue());
            }
        }
        return result;
    }

    /** 统计单个目录挂载产品数 */
    private int countByCatalogId(String catalogId) {
        Long n = productMapper.selectCount(new LambdaQueryWrapper<AurumProduct>()
                .eq(AurumProduct::getProductCatalogId, catalogId));
        return n == null ? 0 : n.intValue();
    }

    /** 判断是否有直接子节点 */
    private boolean existsByParentId(String parentId) {
        Long n = catalogMapper.selectCount(new LambdaQueryWrapper<AurumProductCatalog>()
                .eq(AurumProductCatalog::getParentId, parentId));
        return n != null && n > 0;
    }

    private void sortRecursively(List<CatalogNodeVO> nodes) {
        nodes.sort(Comparator.comparing(n -> n.getSortOrder() == null ? "0" : n.getSortOrder()));
        for (CatalogNodeVO n : nodes) {
            if (n.getChildren() != null && !n.getChildren().isEmpty()) sortRecursively(n.getChildren());
        }
    }

    private int calcLevel(String parentId) {
        if (!StringUtils.hasText(parentId) || "0".equals(parentId)) return 1;
        AurumProductCatalog parent = catalogMapper.selectById(parentId);
        if (parent == null) throw new BizException(ErrorCodeEnum.CATALOG_PARENT_INVALID);
        int level = (parent.getLevel() == null ? 1 : parent.getLevel()) + 1;
        if (level > MAX_LEVEL) throw new BizException(ErrorCodeEnum.CATALOG_PARENT_INVALID);
        return level;
    }

    private void assertNoCycle(Long id, String parentId) {
        String cur = parentId;
        Set<String> visited = new HashSet<>();
        while (StringUtils.hasText(cur) && !"0".equals(cur)) {
            if (String.valueOf(id).equals(cur)) throw new BizException(ErrorCodeEnum.CATALOG_PARENT_INVALID);
            if (!visited.add(cur)) throw new BizException(ErrorCodeEnum.CATALOG_PARENT_INVALID);
            AurumProductCatalog p = catalogMapper.selectById(cur);
            if (p == null) throw new BizException(ErrorCodeEnum.CATALOG_PARENT_INVALID);
            cur = p.getParentId();
        }
    }
}
