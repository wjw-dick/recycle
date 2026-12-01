package com.cycle.base.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.cycle.base.entity.Category;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface CategoryMapper extends BaseMapper<Category> {
}
