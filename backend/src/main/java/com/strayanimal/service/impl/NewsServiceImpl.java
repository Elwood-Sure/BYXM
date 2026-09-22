package com.strayanimal.service.impl;

import com.strayanimal.common.constant.ErrorCode;

import com.strayanimal.common.constant.NewsStatus;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.strayanimal.dto.NewsPageQuery;
import com.strayanimal.dto.NewsSaveDTO;
import com.strayanimal.entity.News;
import com.strayanimal.exception.BusinessException;
import com.strayanimal.mapper.NewsMapper;
import com.strayanimal.service.NewsService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
public class NewsServiceImpl extends ServiceImpl<NewsMapper, News> implements NewsService {

    @Override
    public Page<News> queryPage(NewsPageQuery query, boolean publicOnly) {
        LambdaQueryWrapper<News> wrapper = new LambdaQueryWrapper<News>()
                .eq(StringUtils.hasText(query.getStatus()), News::getStatus, query.getStatus())
                .like(StringUtils.hasText(query.getKeyword()), News::getTitle, query.getKeyword())
                .orderByDesc(News::getCreateTime);
        if (publicOnly) {
            // 公开端仅展示已发布资讯
            wrapper.eq(News::getStatus, NewsStatus.PUBLISHED);
        }
        return page(new Page<>(query.getPage(), query.getSize()), wrapper);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public News saveNews(NewsSaveDTO dto) {
        News news = new News();
        BeanUtils.copyProperties(dto, news);
        news.setStatus(NewsStatus.PUBLISHED); // 新增资讯默认发布
        save(news);
        log.info("新增资讯: id={}, title={}", news.getId(), news.getTitle());
        return news;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public News updateNews(Long id, NewsSaveDTO dto) {
        News news = getById(id);
        if (news == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "资讯不存在");
        }
        BeanUtils.copyProperties(dto, news);
        news.setId(id); // 防止id被覆盖
        updateById(news);
        log.info("更新资讯: id={}", id);
        return news;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateStatus(Long id, String status) {
        if (!NewsStatus.PUBLISHED.equals(status) && !NewsStatus.OFF_SHELF.equals(status)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "资讯状态只能为：发布/下架");
        }
        News news = getById(id);
        if (news == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "资讯不存在");
        }
        news.setStatus(status);
        updateById(news);
        log.info("更新资讯状态: id={}, status={}", id, status);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteNews(Long id) {
        News news = getById(id);
        if (news == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "资讯不存在");
        }
        removeById(id);
        log.info("删除资讯: id={}", id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void batchRemove(List<Long> ids) {
        if (CollectionUtils.isEmpty(ids)) {
            return;
        }
        removeByIds(ids);
        log.info("批量删除资讯: ids={}, count={}", ids, ids.size());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void batchUpdateStatus(List<Long> ids, String status) {
        if (CollectionUtils.isEmpty(ids)) {
            return;
        }
        if (!NewsStatus.PUBLISHED.equals(status) && !NewsStatus.OFF_SHELF.equals(status)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "资讯状态只能为：发布/下架");
        }
        List<News> list = ids.stream().map(id -> {
            News news = new News();
            news.setId(id);
            news.setStatus(status);
            return news;
        }).collect(Collectors.toList());
        updateBatchById(list);
        log.info("批量更新资讯状态: ids={}, status={}, count={}", ids, status, ids.size());
    }
}