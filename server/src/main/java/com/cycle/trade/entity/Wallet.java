package com.cycle.trade.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("t_wallet")
public class Wallet {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long tenantId;
    private String ownerType;
    private Long ownerId;
    private String ownerName;
    private BigDecimal balance;
    private BigDecimal frozen;
    private BigDecimal totalIncome;
    private Integer version;
    private LocalDateTime createdAt;
}
