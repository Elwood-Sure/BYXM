package com.strayanimal.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.strayanimal.dto.NewsPageQuery;
import com.strayanimal.dto.NewsSaveDTO;
import com.strayanimal.entity.News;

import java.util.List;

public interface NewsService extends IService<News> {

    /**
     * 分页查询资讯列表
     * @param publicOnly 仅查询已发布（公开端）
     */
    Page<News> queryPage(NewsPageQuery query, boolean publicOnly);

    /**
     * 新增资讯（默认状态为发布）
     */
    News saveNews(NewsSaveDTO dto);

    /**
     * 更新资讯
     */
    News updateNews(Long id, NewsSaveDTO dto);

    /**
     * 更新资讯状态（发布/下架）
     */
    void updateStatus(Long id, String status);

    /**
     * 删除资讯（逻辑删除）
     */
    void deleteNews(Long id);

    /**
     * 批量删除资讯（逻辑删除）
     */
    void batchRemove(List<Long> ids);

    /**
     * 批量更新资讯状态
     */
    void batchUpdateStatus(List<Long> ids, String status);
}
