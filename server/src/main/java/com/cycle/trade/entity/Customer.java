package com.cycle.trade.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("t_customer")
public class Customer {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long tenantId;
    private String name;
    private String type;
    private String creditCode;
    private String contact;
    private String phone;
    private String address;
    private String settleType;
    private Integer creditDays;
    private BigDecimal creditLimit;
    private Integer status;
    private LocalDateTime createdAt;
}
