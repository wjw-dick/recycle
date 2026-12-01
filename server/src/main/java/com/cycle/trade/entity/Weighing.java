package com.cycle.trade.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("t_weighing")
public class Weighing {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long tenantId;
    private Long orderId;
    private Long itemId;
    private String orderNo;
    private String categoryName;
    private BigDecimal grossWeight;
    private BigDecimal tareWeight;
    private BigDecimal netWeight;
    private BigDecimal deductRate;
    private BigDecimal unitPrice;
    private BigDecimal amount;
    private String source;
    private String photos;
    private String signature;
    private String operator;
    private LocalDateTime createdAt;
}
