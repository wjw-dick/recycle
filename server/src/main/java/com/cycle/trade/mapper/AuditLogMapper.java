package com.cycle.trade.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.cycle.trade.entity.AuditLog;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface AuditLogMapper extends BaseMapper<AuditLog> {
}
