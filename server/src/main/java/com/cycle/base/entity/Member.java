package com.cycle.base.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("t_member")
public class Member {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long tenantId;
    private String nickname;
    private String phone;
    private String avatar;
    private String source;
    private Long stationId;
    private String level;
    private BigDecimal totalWeight;
    private BigDecimal totalAmount;
    private Integer points;
    private String status;
    private LocalDateTime createdAt;
}
