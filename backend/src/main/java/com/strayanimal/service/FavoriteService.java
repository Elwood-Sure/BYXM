package com.strayanimal.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.strayanimal.dto.FavoriteVO;
import com.strayanimal.entity.Favorite;

public interface FavoriteService extends IService<Favorite> {

    /**
     * 添加收藏（校验动物存在、防重复）
     */
    void add(Long userId, Long animalId);

    /**
     * 取消收藏
     */
    void remove(Long userId, Long animalId);

    /**
     * 我的收藏分页（联查动物信息）
     */
    Page<FavoriteVO> queryMyPage(Long userId, int page, int size);

    /**
     * 是否已收藏
     */
    boolean isFavorite(Long userId, Long animalId);
}
