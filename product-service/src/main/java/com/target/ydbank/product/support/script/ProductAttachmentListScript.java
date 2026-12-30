package com.target.ydbank.product.support.script;

import com.target.ydbank.product.entity.PrdAttachType;
import com.target.ydbank.product.entity.PrdGenDetail;
import com.target.ydbank.product.mapper.PrdAttachTypeMapper;
import com.target.ydbank.product.mapper.PrdGenDetailMapper;
import com.target.ydbank.product.support.DocDataScript;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 内置脚本：产品附件清单取数。
 * <p>
 * 按产品 ID 参数绑定读取 {@code prd_gen_detail} 与 {@code prd_attach_type}，
 * 输出附件类型与最新附件文件 ID（R-029、R-030）。
 */
@Component
public class ProductAttachmentListScript implements DocDataScript {

    /** 脚本编码 */
    public static final String SCRIPT_CODE = "PRODUCT_ATTACHMENTS";

    /** 产品 ID 参数 */
    public static final String PARAM_PRODUCT_ID = "productId";

    private final PrdGenDetailMapper prdGenDetailMapper;

    private final PrdAttachTypeMapper prdAttachTypeMapper;

    public ProductAttachmentListScript(PrdGenDetailMapper prdGenDetailMapper,
                                       PrdAttachTypeMapper prdAttachTypeMapper) {
        this.prdGenDetailMapper = prdGenDetailMapper;
        this.prdAttachTypeMapper = prdAttachTypeMapper;
    }

    @Override
    public String getCode() {
        return SCRIPT_CODE;
    }

    @Override
    public String getName() {
        return "产品附件清单";
    }

    @Override
    public String getDescription() {
        return "按产品 ID 取当前可用附件清单，输出 attachCode 与对应附件名称、文件 ID";
    }

    @Override
    public List<String> getParamCodes() {
        return List.of(PARAM_PRODUCT_ID);
    }

    @Override
    public List<String> getOutputFields() {
        return List.of("attachList", "attachCount");
    }

    @Override
    public List<String> getWhitelistedTables() {
        return List.of("prd_gen_detail", "prd_attach_type");
    }

    @Override
    public Map<String, String> execute(Map<String, String> params) {
        Long productId = Long.valueOf(params.get(PARAM_PRODUCT_ID));
        Map<String, Long> attachTypeIds = new LinkedHashMap<>();
        for (PrdAttachType type : prdAttachTypeMapper.selectList(null)) {
            attachTypeIds.put(type.getAttachCode(), type.getId());
        }
        Map<String, PrdGenDetail> latest = new LinkedHashMap<>();
        for (PrdGenDetail detail : prdGenDetailMapper.selectSuccessByProduct(productId)) {
            if (detail.getAttachCode() != null) {
                latest.putIfAbsent(detail.getAttachCode(), detail);
            }
        }
        StringBuilder names = new StringBuilder();
        for (String attachCode : latest.keySet()) {
            if (!names.isEmpty()) {
                names.append('、');
            }
            names.append(attachCode);
        }
        Map<String, String> values = new LinkedHashMap<>();
        values.put("attachList", names.toString());
        values.put("attachCount", String.valueOf(latest.size()));
        return values;
    }
}
