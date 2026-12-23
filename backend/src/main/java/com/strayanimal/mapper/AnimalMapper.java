package com.strayanimal.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.strayanimal.entity.Animal;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface AnimalMapper extends BaseMapper<Animal> {

    /**
     * 行级锁定查询（SELECT ... FOR UPDATE），用于串行化同一动物的领养/救助并发操作。
     * 必须在事务内调用。
     */
    @Select("SELECT * FROM animal WHERE id = #{id} AND is_deleted = 0 FOR UPDATE")
    Animal selectByIdForUpdate(@Param("id") Long id);
}