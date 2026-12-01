package com.cycle.base.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("t_sys_config")
public class SysConfig {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long tenantId;
    private String configKey;
    private String configValue;
    private String groupName;
    private String remark;
    private LocalDateTime updatedAt;
}
