package com.target.ufs.product.controller.dict;

import com.target.ufs.common.core.result.Result;
import com.target.ufs.product.dto.response.dict.DictItemVO;
import com.target.ufs.product.service.dict.DictService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/dicts")
@RequiredArgsConstructor
public class DictController {

    private final DictService dictService;

    @GetMapping("/{typeCode}")
    public Result<List<DictItemVO>> getItems(@PathVariable String typeCode) {
        return Result.ok(dictService.getDictItems(typeCode));
    }
}
