package com.strayanimal.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.strayanimal.entity.Animal;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface AnimalMapper extends BaseMapper<Animal> {
}