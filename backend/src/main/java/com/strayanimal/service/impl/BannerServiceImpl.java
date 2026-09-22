package com.strayanimal.service.impl;

import com.strayanimal.common.constant.ErrorCode;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.strayanimal.entity.Banner;
import com.strayanimal.exception.BusinessException;
import com.strayanimal.mapper.BannerMapper;
import com.strayanimal.service.BannerService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;

@Slf4j
@Service
public class BannerServiceImpl extends ServiceImpl<BannerMapper, Banner> implements BannerService {

    @Override
    public Page<Banner> queryPage(int page, int size, String status, String position) {
        LambdaQueryWrapper<Banner> wrapper = new LambdaQueryWrapper<Banner>()
                .eq(StringUtils.hasText(status), Banner::getStatus, status)
                .eq(StringUtils.hasText(position), Banner::getPosition, position)
                .orderByAsc(Banner::getSortOrder)
                .orderByDesc(Banner::getCreateTime);
        return page(new Page<>(page, size), wrapper);
    }

    @Override
    public List<Banner> getEnabledList(String position) {
        LambdaQueryWrapper<Banner> wrapper = new LambdaQueryWrapper<Banner>()
                .eq(Banner::getStatus, "启用")
                .eq(StringUtils.hasText(position), Banner::getPosition, position)
                .orderByAsc(Banner::getSortOrder);
        return list(wrapper);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Banner saveBanner(Banner banner) {
        if (banner.getSortOrder() == null) {
            banner.setSortOrder(0);
        }
        if (!StringUtils.hasText(banner.getStatus())) {
            banner.setStatus("启用");
        }
        save(banner);
        log.info("新增轮播图: id={}, title={}", banner.getId(), banner.getTitle());
        return banner;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Banner updateBanner(Long id, Banner banner) {
        Banner existing = getById(id);
        if (existing == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "轮播图不存在");
        }
        banner.setId(id);
        updateById(banner);
        log.info("更新轮播图: id={}", id);
        return banner;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateStatus(Long id, String status) {
        if (!"启用".equals(status) && !"禁用".equals(status)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "轮播图状态只能为：启用/禁用");
        }
        Banner banner = getById(id);
        if (banner == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "轮播图不存在");
        }
        banner.setStatus(status);
        updateById(banner);
        log.info("更新轮播图状态: id={}, status={}", id, status);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void removeBanner(Long id) {
        Banner banner = getById(id);
        if (banner == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "轮播图不存在");
        }
        removeById(id);
        log.info("删除轮播图: id={}", id);
    }
}
