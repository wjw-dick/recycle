package com.cycle.trade.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("t_inbound")
public class Inbound {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long tenantId;
    private String inboundNo;
    private Long stationId;
    private Long categoryId;
    private String categoryName;
    private String sourceType;
    private String sourceNo;
    private BigDecimal weight;
    private BigDecimal unitPrice;
    private BigDecimal amount;
    private String status;
    private LocalDateTime createdAt;
}
