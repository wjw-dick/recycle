package com.cycle.trade.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("t_batch")
public class Batch {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long tenantId;
    private String batchNo;
    private Long stationId;
    private Long categoryId;
    private String categoryName;
    private BigDecimal weight;
    private BigDecimal soldWeight;
    private BigDecimal avgCost;
    private BigDecimal costAmount;
    private BigDecimal profitAmount;
    private String packer;
    private String photos;
    private String status;
    private LocalDateTime createdAt;
}
