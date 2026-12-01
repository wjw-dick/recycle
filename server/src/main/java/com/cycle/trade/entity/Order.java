package com.cycle.trade.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("t_order")
public class Order {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long tenantId;
    private String orderNo;
    private String type;
    private Long memberId;
    private Long stationId;
    private Long collectorId;
    private String contact;
    private String phone;
    private String address;
    private LocalDateTime appointmentStart;
    private LocalDateTime appointmentEnd;
    private String status;
    private Integer itemCount;
    private BigDecimal estWeight;
    private BigDecimal totalWeight;
    private BigDecimal totalAmount;
    private String priceSnapshot;
    private String remark;
    private String source;
    private String cancelReason;
    private Integer version;
    private LocalDateTime acceptedAt;
    private LocalDateTime completedAt;
    private LocalDateTime createdAt;
}
