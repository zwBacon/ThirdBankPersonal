package com.target.ufs.product.dto.response.fee;

import lombok.Data;
import java.util.List;

@Data
public class FeeSimulateResultVO {
    private List<Item> items;
    private String totalBase;
    private String totalActual;
    private String totalWaived;
    private String savingsRatio;

    @Data
    public static class Item {
        private String feeName;
        private String baseAmount;
        private String waivedAmount;
        private String actualAmount;
    }
}