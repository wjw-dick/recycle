package com.cycle.trade.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;

@Data
@TableName("t_order_item")
public class OrderItem {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long tenantId;
    private Long orderId;
    private Long categoryId;
    private String categoryName;
    private String unit;
    private BigDecimal price;
    private BigDecimal estimatedWeight;
    private BigDecimal weight;
    private BigDecimal tareWeight;
    private BigDecimal netWeight;
    private BigDecimal deductRate;
    private BigDecimal amount;
    private String status;
}
