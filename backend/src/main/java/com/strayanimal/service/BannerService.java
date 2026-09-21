package com.strayanimal.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.strayanimal.entity.Banner;

import java.util.List;

public interface BannerService extends IService<Banner> {

    /**
     * 分页查询轮播图列表
     */
    Page<Banner> queryPage(int page, int size, String status, String position);

    /**
     * 获取启用的轮播图列表（按sort_order升序）
     */
    List<Banner> getEnabledList(String position);

    /**
     * 新增轮播图
     */
    Banner saveBanner(Banner banner);

    /**
     * 更新轮播图
     */
    Banner updateBanner(Long id, Banner banner);

    /**
     * 更新轮播图状态
     */
    void updateStatus(Long id, String status);

    /**
     * 删除轮播图
     */
    void removeBanner(Long id);
}
