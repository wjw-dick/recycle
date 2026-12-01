package com.cycle.trade.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("t_withdraw")
public class Withdraw {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long tenantId;
    private String withdrawNo;
    private String ownerType;
    private Long ownerId;
    private String ownerName;
    private BigDecimal amount;
    private String status;
    private String accountInfo;
    private String rejectReason;
    private LocalDateTime createdAt;
    private LocalDateTime reviewedAt;
}
