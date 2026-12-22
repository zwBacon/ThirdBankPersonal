package com.target.ufs.product.controller.dict;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.target.ufs.common.core.result.Result;
import com.target.ufs.product.common.context.UserContext;
import com.target.ufs.product.config.properties.ProductBizProperties;
import com.target.ufs.product.dto.request.dict.DictItemSaveRequest;
import com.target.ufs.product.dto.response.common.IdVO;
import com.target.ufs.product.entity.dict.AurumDictItem;
import com.target.ufs.product.entity.dict.AurumDictType;
import com.target.ufs.product.service.dict.DictItemService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/dicts")
@RequiredArgsConstructor
public class DictItemController {

    private final DictItemService dictItemService;
    private final UserContext userContext;
    private final ProductBizProperties bizProps;

    @GetMapping("/types/page")
    public Result<Page<AurumDictType>> pageTypes(
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(required = false) Integer pageSize,
            @RequestParam(required = false) String typeCode,
            @RequestParam(required = false) String typeName) {
        pageSize = (pageSize == null || pageSize <= 0) ? bizProps.getDefaultPageSize() : pageSize;
        return Result.ok(dictItemService.pageTypes(pageNum, pageSize, typeCode, typeName));
    }

    @GetMapping("/{typeCode}/items/page")
    public Result<Page<AurumDictItem>> pageItems(
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(required = false) Integer pageSize,
            @PathVariable String typeCode,
            @RequestParam(required = false) String itemCode,
            @RequestParam(required = false) String itemLabel,
            @RequestParam(required = false) String enabledFlag) {
        pageSize = (pageSize == null || pageSize <= 0) ? bizProps.getDefaultPageSize() : pageSize;
        return Result.ok(dictItemService.pageItems(pageNum, pageSize, typeCode, itemCode, itemLabel, enabledFlag));
    }

    @PostMapping("/items")
    public Result<IdVO> createItem(@Valid @RequestBody DictItemSaveRequest request) {
        return Result.ok(IdVO.of(dictItemService.createItem(request, userContext.getOperatorId())));
    }

    @PutMapping("/items/{id}")
    public Result<Boolean> updateItem(@PathVariable Long id, @Valid @RequestBody DictItemSaveRequest request) {
        dictItemService.updateItem(id, request, userContext.getOperatorId());
        return Result.ok(Boolean.TRUE);
    }

    @DeleteMapping("/items/{id}")
    public Result<Boolean> deleteItem(@PathVariable Long id) {
        dictItemService.deleteItem(id);
        return Result.ok(Boolean.TRUE);
    }
}
