package com.strayanimal.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.strayanimal.entity.User;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface UserMapper extends BaseMapper<User> {
}