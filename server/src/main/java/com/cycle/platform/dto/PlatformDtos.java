package com.cycle.platform.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

public class PlatformDtos {

    @Data
    public static class TenantCreateReq {
        @NotBlank(message = "请输入企业名称")
        private String name;
        private String industry = "综合回收";
        private String contact;
        private String phone;
        @NotNull(message = "请选择套餐")
        private Long planId;
        private String adminUsername = "admin";
        private String adminPassword = "Admin@123";
        private Integer trialDays;
    }

    @Data
    public static class TenantStatusReq {
        @NotBlank(message = "请选择状态")
        private String status;
        private String reason;
    }

    @Data
    public static class RenewReq {
        @NotNull(message = "请输入续期月数")
        private Integer months;
    }

    @Data
    public static class ResetPwdReq {
        @NotBlank(message = "请输入新密码")
        private String newPassword;
    }

    @Data
    public static class BillGenerateReq {
        private String period;
    }

    @Data
    public static class BillPayReq {
        private String payMethod = "对公转账";
    }
}
