package com.cycle.trade.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.cycle.trade.entity.Order;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface OrderMapper extends BaseMapper<Order> {
}
