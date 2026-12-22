package com.target.ufs.iam.controller;

import com.target.ufs.common.core.result.PageResult;
import com.target.ufs.common.core.result.Result;
import com.target.ufs.iam.dto.CfgRequests;
import com.target.ufs.iam.entity.DictItemEntity;
import com.target.ufs.iam.entity.DictTypeEntity;
import com.target.ufs.iam.service.DictService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 数据字典（类型统一管理，值分库）。
 */
@RestController
@RequestMapping("/dicts")
@RequiredArgsConstructor
public class DictController {

    private final DictService dictService;

    @GetMapping("/types")
    public Result<List<DictTypeEntity>> listTypes(@RequestParam(required = false) String appCode) {
        return Result.ok(dictService.listTypes(appCode));
    }

    @GetMapping("/types/page")
    public Result<PageResult<DictTypeEntity>> pageTypes(@RequestParam(defaultValue = "1") int pageNum,
                                                        @RequestParam(defaultValue = "10") int pageSize,
                                                        @RequestParam(required = false) String appCode,
                                                        @RequestParam(required = false) String keyword) {
        return Result.ok(dictService.pageTypes(pageNum, pageSize, appCode, keyword));
    }

    @PostMapping("/types")
    public Result<DictTypeEntity> createType(@Valid @RequestBody CfgRequests.DictTypeSaveRequest request) {
        return Result.ok(dictService.createType(request));
    }

    @PutMapping("/types/{id}")
    public Result<DictTypeEntity> updateType(@PathVariable Long id,
                                             @Valid @RequestBody CfgRequests.DictTypeSaveRequest request) {
        return Result.ok(dictService.updateType(id, request));
    }

    @DeleteMapping("/types/{id}")
    public Result<Boolean> deleteType(@PathVariable Long id) {
        dictService.deleteType(id);
        return Result.ok(Boolean.TRUE);
    }

    @GetMapping("/types/{typeCode}/items")
    public Result<List<DictItemEntity>> listItems(@PathVariable String typeCode) {
        return Result.ok(dictService.listItems(typeCode));
    }

    @PostMapping("/types/{typeCode}/items")
    public Result<DictItemEntity> createItem(@PathVariable String typeCode,
                                             @Valid @RequestBody CfgRequests.DictItemSaveRequest request) {
        return Result.ok(dictService.createItem(typeCode, request));
    }

    @PutMapping("/items/{id}")
    public Result<DictItemEntity> updateItem(@PathVariable Long id,
                                             @Valid @RequestBody CfgRequests.DictItemSaveRequest request) {
        return Result.ok(dictService.updateItem(id, request));
    }

    @DeleteMapping("/items/{id}")
    public Result<Boolean> deleteItem(@PathVariable Long id) {
        dictService.deleteItem(id);
        return Result.ok(Boolean.TRUE);
    }
}
