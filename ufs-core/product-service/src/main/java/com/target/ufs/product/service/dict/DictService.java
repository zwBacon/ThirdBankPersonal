package com.target.ufs.product.service.dict;


import com.target.ufs.product.dto.response.dict.DictItemVO;

import java.util.List;

public interface DictService {
    List<DictItemVO> getDictItems(String typeCode);
}