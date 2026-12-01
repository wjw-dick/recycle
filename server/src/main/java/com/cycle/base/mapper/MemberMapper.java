package com.cycle.base.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.cycle.base.entity.Member;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface MemberMapper extends BaseMapper<Member> {
}
