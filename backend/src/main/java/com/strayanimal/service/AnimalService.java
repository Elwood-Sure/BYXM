package com.strayanimal.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.strayanimal.dto.AnimalPageQuery;
import com.strayanimal.dto.AnimalSaveDTO;
import com.strayanimal.entity.Animal;

import java.util.List;

public interface AnimalService extends IService<Animal> {

    Page<Animal> queryPage(AnimalPageQuery query);

    Animal saveAnimal(AnimalSaveDTO dto);

    Animal updateAnimal(Long id, AnimalSaveDTO dto);

    void updateStatus(Long id, String status);

    void removeAnimal(Long id);

    /**
     * 公开端分页查询（仅待领养）
     */
    Page<Animal> queryPublicPage(AnimalPageQuery query);

    /**
     * 公开端详情
     */
    Animal getPublicDetail(Long id);

    /**
     * 批量删除动物（逻辑删除）
     */
    void batchRemove(List<Long> ids);

    /**
     * 批量更新动物状态
     */
    void batchUpdateStatus(List<Long> ids, String status);
}
