package com.cycle.platform.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("platform_tenant")
public class PlatformTenant {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String tenantCode;
    private String name;
    private String industry;
    private String contact;
    private String phone;
    private Long planId;
    private String status;
    private LocalDateTime expireAt;
    private Integer seatLimit;
    private Integer storeLimit;
    private Integer storageGb;
    private Integer smsQuota;
    private Integer apiQuota;
    private Integer usedSeat;
    private Integer usedStore;
    private Integer usedStorage;
    private Integer usedSms;
    private Integer usedApi;
    private String adminUsername;
    private LocalDateTime createdAt;
}
