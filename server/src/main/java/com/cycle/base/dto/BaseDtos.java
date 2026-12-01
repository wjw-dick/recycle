package com.cycle.base.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

public class BaseDtos {

    @Data
    public static class PriceBatchReq {
        private Long stationId = 0L;
        private String reason;
        @NotNull(message = "调价明细不能为空")
        private List<PriceItem> items;
    }

    @Data
    public static class PriceItem {
        @NotNull(message = "品类不能为空")
        private Long categoryId;
        @NotNull(message = "价格不能为空")
        private BigDecimal price;
    }

    @Data
    public static class MemberReq {
        @NotBlank(message = "请输入昵称")
        private String nickname;
        @NotBlank(message = "请输入手机号")
        private String phone;
        private Long stationId;
        private String source = "ADMIN";
    }

    @Data
    public static class CollectorReq {
        @NotBlank(message = "请输入姓名")
        private String name;
        @NotBlank(message = "请输入手机号")
        private String phone;
        private Long stationId;
        private String vehicle;
        private String categories;
        private Integer status = 1;
    }

    @Data
    public static class StationReq {
        @NotBlank(message = "请输入站点名称")
        private String name;
        private String address;
        private BigDecimal lng;
        private BigDecimal lat;
        private Integer serviceRadius = 5000;
        private String businessHours = "08:00-18:00";
        private String manager;
        private String phone;
        private Integer status = 1;
    }
}
