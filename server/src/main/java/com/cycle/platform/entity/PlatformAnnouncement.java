package com.cycle.platform.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("platform_announcement")
public class PlatformAnnouncement {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String title;
    private String content;
    private String targetType;
    private String targetValue;
    private Integer pinned;
    private String status;
    private LocalDateTime publishAt;
    private LocalDateTime createdAt;
}
