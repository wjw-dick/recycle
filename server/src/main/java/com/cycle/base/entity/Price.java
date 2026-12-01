package com.cycle.base.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("t_price")
public class Price {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long tenantId;
    private Long categoryId;
    private Long stationId;
    private BigDecimal price;
    private Integer version;
    private Integer status;
    private LocalDateTime effectiveAt;
    private LocalDateTime createdAt;
}
