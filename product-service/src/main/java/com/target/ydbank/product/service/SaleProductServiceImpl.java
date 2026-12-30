package com.target.ydbank.product.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.target.ydbank.iam.core.BizException;
import com.target.ydbank.iam.core.ErrorCode;
import com.target.ydbank.iam.core.contract.dto.SaleProductDTO;
import com.target.ydbank.product.dto.SaleProductQueryDTO;
import com.target.ydbank.product.dto.SaleProductVO;
import com.target.ydbank.product.entity.PrdProduct;
import com.target.ydbank.product.entity.PrdProductChannel;
import com.target.ydbank.product.entity.PrdProductSaleOrg;
import com.target.ydbank.product.entity.PrdType;
import com.target.ydbank.product.enums.ProductStatus;
import com.target.ydbank.product.enums.PublishStatus;
import com.target.ydbank.product.enums.ShelfStatus;
import com.target.ydbank.product.mapper.PrdProductChannelMapper;
import com.target.ydbank.product.mapper.PrdProductMapper;
import com.target.ydbank.product.mapper.PrdProductSaleOrgMapper;
import com.target.ydbank.product.mapper.PrdTypeMapper;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 可售产品视图实现：只读查询，不提供任何写能力。
 * <p>
 * 依据《产品中心》11.9 与 R-036：其他服务消费产品要素只经本服务契约，禁止跨服务直连数据库。
 */
@Service
public class SaleProductServiceImpl implements SaleProductService {

    private final PrdProductMapper prdProductMapper;

    private final PrdProductChannelMapper prdProductChannelMapper;

    private final PrdProductSaleOrgMapper prdProductSaleOrgMapper;

    private final PrdTypeMapper prdTypeMapper;

    public SaleProductServiceImpl(PrdProductMapper prdProductMapper,
                                  PrdProductChannelMapper prdProductChannelMapper,
                                  PrdProductSaleOrgMapper prdProductSaleOrgMapper, PrdTypeMapper prdTypeMapper) {
        this.prdProductMapper = prdProductMapper;
        this.prdProductChannelMapper = prdProductChannelMapper;
        this.prdProductSaleOrgMapper = prdProductSaleOrgMapper;
        this.prdTypeMapper = prdTypeMapper;
    }

    @Override
    public Page<SaleProductVO> page(SaleProductQueryDTO query) {
        LambdaQueryWrapper<PrdProduct> wrapper = buildQuery(query);
        if (wrapper == null) {
            return new Page<>(query.getPageNum(), query.getPageSize(), 0);
        }
        Page<PrdProduct> page = prdProductMapper.selectPage(
                new Page<>(query.getPageNum(), query.getPageSize()), wrapper);
        Page<SaleProductVO> result = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        result.setRecords(toVOList(page.getRecords()));
        return result;
    }

    @Override
    public SaleProductVO detail(Long productId) {
        PrdProduct product = productId == null ? null : prdProductMapper.selectById(productId);
        if (product == null || !isOnShelf(product)) {
            throw new BizException(ErrorCode.PRODUCT_SALE_UNAVAILABLE);
        }
        Map<Long, String> typeNames = loadTypeNames(List.of(product));
        Map<Long, List<String>> channelCodes = loadChannelCodes(List.of(product));
        Map<Long, List<String>> orgCodes = loadOrgCodes(List.of(product));
        return buildVO(product, typeNames.get(product.getProdTypeId()),
                channelCodes.getOrDefault(product.getId(), List.of()),
                orgCodes.getOrDefault(product.getId(), List.of()));
    }

    @Override
    public List<SaleProductDTO> listForInternal(String channelCode, String orgCode) {
        LambdaQueryWrapper<PrdProduct> wrapper = buildQuery(channelCode, orgCode);
        if (wrapper == null) {
            return List.of();
        }
        List<PrdProduct> products = prdProductMapper.selectList(wrapper);
        if (products.isEmpty()) {
            return List.of();
        }
        Map<Long, List<String>> channelCodes = loadChannelCodes(products);
        List<SaleProductDTO> result = new ArrayList<>(products.size());
        for (PrdProduct product : products) {
            result.add(buildDTO(product, channelCodes.getOrDefault(product.getId(), List.of())));
        }
        return result;
    }

    @Override
    public SaleProductDTO getForInternal(Long productId) {
        PrdProduct product = productId == null ? null : prdProductMapper.selectById(productId);
        if (product == null || !isOnShelf(product)) {
            throw new BizException(ErrorCode.PRODUCT_SALE_UNAVAILABLE);
        }
        return buildDTO(product, loadChannelCodes(List.of(product)).getOrDefault(product.getId(), List.of()));
    }

    private SaleProductDTO buildDTO(PrdProduct product, List<String> channelCodes) {
        SaleProductDTO dto = new SaleProductDTO();
        dto.setProductId(product.getId());
        dto.setProdCode(product.getProdCode());
        dto.setProdName(product.getProdName());
        dto.setProdTypeCode(product.getProdTypeCode());
        dto.setCurrency(product.getCurrency());
        dto.setMinAmount(product.getMinAmount());
        dto.setExecRate(product.getExecRate());
        dto.setTermValue(product.getTermValue());
        dto.setTermUnit(product.getTermUnit());
        dto.setSaleStartDate(product.getSaleStartDate());
        dto.setSaleEndDate(product.getSaleEndDate());
        dto.setValueDate(product.getValueDate());
        dto.setMaturityDate(product.getMaturityDate());
        dto.setChannelCodes(channelCodes);
        return dto;
    }

    /**
     * 组装可售查询条件：已上架 + 渠道已发布 + 机构范围；渠道或机构无匹配产品时返回 null 表示空结果。
     */
    private LambdaQueryWrapper<PrdProduct> buildQuery(SaleProductQueryDTO query) {
        return buildQuery(query.getChannelCode(), query.getOrgCode(), query);
    }

    private LambdaQueryWrapper<PrdProduct> buildQuery(String channelCode, String orgCode) {
        return buildQuery(channelCode, orgCode, null);
    }

    private LambdaQueryWrapper<PrdProduct> buildQuery(String channelCode, String orgCode, SaleProductQueryDTO query) {
        LambdaQueryWrapper<PrdProduct> wrapper = Wrappers.<PrdProduct>lambdaQuery()
                .eq(PrdProduct::getProdStatus, ProductStatus.ON_SHELF.name())
                .eq(PrdProduct::getShelfStatus, ShelfStatus.ON_SHELF.name())
                .orderByDesc(PrdProduct::getUpdateTime)
                .orderByDesc(PrdProduct::getId);
        if (query != null) {
            wrapper.like(StringUtils.hasText(query.getProdName()), PrdProduct::getProdName, query.getProdName())
                    .like(StringUtils.hasText(query.getProdCode()), PrdProduct::getProdCode, query.getProdCode())
                    .eq(query.getProdTypeId() != null, PrdProduct::getProdTypeId, query.getProdTypeId());
        }
        if (StringUtils.hasText(channelCode)) {
            List<Long> productIds = prdProductChannelMapper.selectProductIdsByChannel(channelCode.trim());
            if (productIds.isEmpty()) {
                return null;
            }
            wrapper.in(PrdProduct::getId, productIds);
        }
        if (StringUtils.hasText(orgCode)) {
            List<Long> productIds = prdProductSaleOrgMapper.selectProductIdsByOrg(orgCode.trim());
            if (productIds.isEmpty()) {
                return null;
            }
            wrapper.in(PrdProduct::getId, productIds);
        }
        return wrapper;
    }

    private List<SaleProductVO> toVOList(List<PrdProduct> products) {
        if (products == null || products.isEmpty()) {
            return List.of();
        }
        Map<Long, String> typeNames = loadTypeNames(products);
        Map<Long, List<String>> channelCodes = loadChannelCodes(products);
        Map<Long, List<String>> orgCodes = loadOrgCodes(products);
        List<SaleProductVO> result = new ArrayList<>(products.size());
        for (PrdProduct product : products) {
            result.add(buildVO(product, typeNames.get(product.getProdTypeId()),
                    channelCodes.getOrDefault(product.getId(), List.of()),
                    orgCodes.getOrDefault(product.getId(), List.of())));
        }
        return result;
    }

    private SaleProductVO buildVO(PrdProduct product, String prodTypeName, List<String> channelCodes,
                                  List<String> orgCodes) {
        SaleProductVO vo = new SaleProductVO();
        vo.setId(product.getId());
        vo.setProdCode(product.getProdCode());
        vo.setProdName(product.getProdName());
        vo.setProdTypeCode(product.getProdTypeCode());
        vo.setProdTypeName(prodTypeName);
        vo.setCurrency(product.getCurrency());
        vo.setMinAmount(product.getMinAmount());
        vo.setExecRate(product.getExecRate());
        vo.setTermValue(product.getTermValue());
        vo.setTermUnit(product.getTermUnit());
        vo.setSaleStartDate(product.getSaleStartDate());
        vo.setSaleEndDate(product.getSaleEndDate());
        vo.setValueDate(product.getValueDate());
        vo.setMaturityDate(product.getMaturityDate());
        vo.setChannelCodes(channelCodes);
        vo.setOrgCodes(orgCodes);
        return vo;
    }

    private boolean isOnShelf(PrdProduct product) {
        return ProductStatus.ON_SHELF.name().equals(product.getProdStatus())
                && ShelfStatus.ON_SHELF.name().equals(product.getShelfStatus());
    }

    private Map<Long, String> loadTypeNames(List<PrdProduct> products) {
        Set<Long> ids = new LinkedHashSet<>();
        for (PrdProduct product : products) {
            if (product.getProdTypeId() != null) {
                ids.add(product.getProdTypeId());
            }
        }
        Map<Long, String> names = new LinkedHashMap<>();
        if (ids.isEmpty()) {
            return names;
        }
        for (PrdType type : prdTypeMapper.selectBatchIds(ids)) {
            names.put(type.getId(), type.getProdTypeName());
        }
        return names;
    }

    private Map<Long, List<String>> loadChannelCodes(List<PrdProduct> products) {
        Set<Long> ids = new LinkedHashSet<>();
        for (PrdProduct product : products) {
            ids.add(product.getId());
        }
        Map<Long, List<String>> codes = new LinkedHashMap<>();
        if (ids.isEmpty()) {
            return codes;
        }
        for (PrdProductChannel channel : prdProductChannelMapper.selectByProducts(ids)) {
            if (!PublishStatus.PUBLISHED.name().equals(channel.getPublishStatus())) {
                continue;
            }
            codes.computeIfAbsent(channel.getProductId(), key -> new ArrayList<>()).add(channel.getChannelCode());
        }
        return codes;
    }

    private Map<Long, List<String>> loadOrgCodes(List<PrdProduct> products) {
        Map<Long, List<String>> codes = new LinkedHashMap<>();
        for (PrdProduct product : products) {
            List<String> productCodes = new ArrayList<>();
            for (PrdProductSaleOrg org : prdProductSaleOrgMapper.selectByProduct(product.getId())) {
                productCodes.add(org.getOrgCode());
            }
            codes.put(product.getId(), productCodes);
        }
        return codes;
    }
}
