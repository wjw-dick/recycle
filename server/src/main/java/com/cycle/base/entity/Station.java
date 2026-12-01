package com.cycle.base.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("t_station")
public class Station {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long tenantId;
    private String name;
    private String address;
    private BigDecimal lng;
    private BigDecimal lat;
    private Integer serviceRadius;
    private String businessHours;
    private String manager;
    private String phone;
    private Integer status;
    private LocalDateTime createdAt;
}
