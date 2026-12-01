package com.cycle.base.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("t_collector")
public class Collector {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long tenantId;
    private String name;
    private String phone;
    private Long stationId;
    private String vehicle;
    private String categories;
    private Integer status;
    private Integer creditScore;
    private Integer totalOrders;
    private BigDecimal totalWeight;
    private LocalDateTime createdAt;
}
