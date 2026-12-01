package com.cycle.trade.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("t_sales")
public class Sales {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long tenantId;
    private String salesNo;
    private Long customerId;
    private String customerName;
    private Long stationId;
    private Long batchId;
    private String batchNo;
    private String categoryName;
    private BigDecimal weight;
    private BigDecimal price;
    private BigDecimal amount;
    private BigDecimal freight;
    private BigDecimal costAmount;
    private BigDecimal profit;
    private String status;
    private LocalDateTime soldAt;
    private LocalDateTime createdAt;
}
