package com.blog.vo;

import lombok.Data;

/** 观测台月度 PV 趋势条目 */
@Data
public class MonthlyPvVO {
    /** 月份，格式 yyyy-MM */
    private String month;
    /** 该月日 PV 累计 */
    private Long pv;
}
