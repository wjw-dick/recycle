package com.cycle.trade.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

public class TradeDtos {

    @Data
    public static class OrderCreateReq {
        private String type = "HOME";
        private Long memberId;
        private Long stationId;
        private String contact;
        private String phone;
        private String address;
        private String appointmentStart;
        private String remark;
        @NotEmpty(message = "请至少选择一个品类")
        private List<OrderItemReq> items;
    }

    @Data
    public static class OrderItemReq {
        @NotNull(message = "品类不能为空")
        private Long categoryId;
        private BigDecimal estimatedWeight = BigDecimal.ZERO;
    }

    @Data
    public static class AssignReq {
        @NotNull(message = "请选择回收员")
        private Long collectorId;
    }

    @Data
    public static class ActionReq {
        @NotBlank(message = "请指定操作")
        private String action;
        private String reason;
    }

    @Data
    public static class WeighReq {
        private String signature;
        private String source = "MANUAL";
        private String operator;
        @NotEmpty(message = "称重明细不能为空")
        private List<WeighItemReq> items;
    }

    @Data
    public static class WeighItemReq {
        @NotNull(message = "明细不能为空")
        private Long itemId;
        @NotNull(message = "请输入毛重")
        private BigDecimal grossWeight;
        private BigDecimal tareWeight = BigDecimal.ZERO;
        private BigDecimal deductRate = BigDecimal.ZERO;
        private String photos;
    }

    @Data
    public static class PackReq {
        @NotNull(message = "请选择站点")
        private Long stationId;
        @NotNull(message = "请选择品类")
        private Long categoryId;
        @NotNull(message = "请输入打包净重")
        private BigDecimal weight;
        private String packer;
        private String photos;
    }

    @Data
    public static class SaleReq {
        @NotNull(message = "请选择批次")
        private Long batchId;
        @NotNull(message = "请选择客户")
        private Long customerId;
        @NotNull(message = "请输入出货重量")
        private BigDecimal weight;
        @NotNull(message = "请输入销售单价")
        private BigDecimal price;
        private BigDecimal freight = BigDecimal.ZERO;
    }

    @Data
    public static class CustomerReq {
        @NotBlank(message = "请输入客户名称")
        private String name;
        private String type = "SCRAP";
        private String creditCode;
        private String contact;
        private String phone;
        private String address;
        private String settleType = "CASH";
        private Integer creditDays = 0;
        private BigDecimal creditLimit = BigDecimal.ZERO;
        private Integer status = 1;
    }

    @Data
    public static class AdjustReq {
        @NotNull(message = "请输入调账金额")
        private BigDecimal amount;
        private String remark;
    }

    @Data
    public static class WithdrawApplyReq {
        private String ownerType = "MEMBER";
        @NotNull(message = "请选择钱包")
        private Long ownerId;
        @NotNull(message = "请输入提现金额")
        private BigDecimal amount;
        private String accountInfo = "微信零钱";
    }
}
