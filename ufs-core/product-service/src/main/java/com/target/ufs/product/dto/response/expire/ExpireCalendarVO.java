package com.target.ufs.product.dto.response.expire;

import lombok.Data;
import java.util.List;

/** 文档 3.15.3 到期日历 */
@Data
public class ExpireCalendarVO {
    private String year;
    private String month;
    private List<Day> days;

    @Data
    public static class Day {
        private String date;
        private String count;
        private String amount;
        private String maxLevel;
        private List<String> productNames;
    }
}