package com.cycle.platform.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("platform_plan")
public class PlatformPlan {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String name;
    private Integer seatLimit;
    private Integer storeLimit;
    private Integer storageGb;
    private Integer smsQuota;
    private Integer apiQuota;
    private BigDecimal priceMonth;
    private BigDecimal priceYear;
    private Integer trialDays;
    private Integer status;
    private Integer isDefault;
    private LocalDateTime createdAt;
}
