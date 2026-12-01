package com.cycle.common.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

public class AuthDtos {

    @Data
    public static class LoginReq {
        @NotBlank(message = "请选择登录端")
        private String userType;
        @NotBlank(message = "请输入账号")
        private String username;
        @NotBlank(message = "请输入密码")
        private String password;
        private String tenantCode;
        @NotBlank(message = "请输入验证码")
        private String captchaCode;
        @NotBlank(message = "验证码已失效")
        private String captchaKey;
    }

    @Data
    public static class LoginResp {
        private String token;
        private Object user;
    }
}
