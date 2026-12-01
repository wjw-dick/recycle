package com.cycle.trade.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("t_stock")
public class Stock {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long tenantId;
    private Long stationId;
    private Long categoryId;
    private String categoryName;
    private BigDecimal inWeight;
    private BigDecimal packedWeight;
    private BigDecimal outWeight;
    private BigDecimal availableWeight;
    private BigDecimal inAmount;
    private BigDecimal avgCost;
    private LocalDateTime updatedAt;
}
