package com.blog.vo;

import lombok.Data;

/** 访客地域分布条目（仅地区名与计数，绝不暴露 IP / 访客明细） */
@Data
public class RegionCountVO {
    private String region;
    private Long count;
}
