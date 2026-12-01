package com.cycle.trade.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("t_wallet_txn")
public class WalletTxn {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long tenantId;
    private Long walletId;
    private String txnNo;
    private String type;
    private BigDecimal amount;
    private BigDecimal balanceAfter;
    private String refType;
    private Long refId;
    private String remark;
    private LocalDateTime createdAt;
}
