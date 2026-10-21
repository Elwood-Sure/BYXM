package com.strayanimal.service.impl;

import com.strayanimal.common.constant.ErrorCode;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.strayanimal.dto.FavoriteVO;
import com.strayanimal.entity.Animal;
import com.strayanimal.entity.Favorite;
import com.strayanimal.exception.BusinessException;
import com.strayanimal.mapper.FavoriteMapper;
import com.strayanimal.service.AnimalService;
import com.strayanimal.service.FavoriteService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 收藏服务实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class FavoriteServiceImpl extends ServiceImpl<FavoriteMapper, Favorite> implements FavoriteService {

    private final AnimalService animalService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void add(Long userId, Long animalId) {
        Animal animal = animalService.getById(animalId);
        if (animal == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "动物不存在");
        }
        Long count = lambdaQuery()
                .eq(Favorite::getUserId, userId)
                .eq(Favorite::getAnimalId, animalId)
                .count();
        if (count > 0) {
            throw new BusinessException(ErrorCode.BIZ_CONFLICT, "该动物已在收藏夹中");
        }
        Favorite favorite = new Favorite();
        favorite.setUserId(userId);
        favorite.setAnimalId(animalId);
        save(favorite);
        log.info("收藏动物: userId={}, animalId={}", userId, animalId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void remove(Long userId, Long animalId) {
        boolean removed = lambdaUpdate()
                .eq(Favorite::getUserId, userId)
                .eq(Favorite::getAnimalId, animalId)
                .remove();
        if (!removed) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "收藏记录不存在");
        }
        log.info("取消收藏: userId={}, animalId={}", userId, animalId);
    }

    @Override
    public Page<FavoriteVO> queryMyPage(Long userId, int page, int size) {
        Page<Favorite> favoritePage = lambdaQuery()
                .eq(Favorite::getUserId, userId)
                .orderByDesc(Favorite::getCreateTime)
                .page(new Page<>(page, size));

        Page<FavoriteVO> result = new Page<>(favoritePage.getCurrent(), favoritePage.getSize(), favoritePage.getTotal());
        List<Favorite> records = favoritePage.getRecords();
        if (records == null || records.isEmpty()) {
            result.setRecords(List.of());
            return result;
        }

        // 批量取动物，避免 N+1
        List<Long> animalIds = records.stream().map(Favorite::getAnimalId).collect(Collectors.toList());
        Map<Long, Animal> animalMap = animalService.listByIds(animalIds).stream()
                .collect(Collectors.toMap(Animal::getId, Function.identity()));

        List<FavoriteVO> voList = records.stream()
                .map(fav -> toVO(fav, animalMap.get(fav.getAnimalId())))
                .collect(Collectors.toList());
        result.setRecords(voList);
        return result;
    }

    @Override
    public boolean isFavorite(Long userId, Long animalId) {
        return lambdaQuery()
                .eq(Favorite::getUserId, userId)
                .eq(Favorite::getAnimalId, animalId)
                .count() > 0;
    }

    private FavoriteVO toVO(Favorite favorite, Animal animal) {
        FavoriteVO vo = new FavoriteVO();
        vo.setFavoriteId(favorite.getId());
        vo.setAnimalId(favorite.getAnimalId());
        vo.setCreateTime(favorite.getCreateTime());
        if (animal != null) {
            vo.setName(animal.getName());
            vo.setSpecies(animal.getSpecies());
            vo.setBreed(animal.getBreed());
            vo.setAge(animal.getAge());
            vo.setGender(animal.getGender());
            vo.setHealthStatus(animal.getHealthStatus());
            vo.setCoverUrl(firstImage(animal.getImageUrls()));
            vo.setStatus(animal.getStatus());
        }
        return vo;
    }

    private String firstImage(String imageUrls) {
        if (StringUtils.hasText(imageUrls)) {
            return imageUrls.split(",")[0];
        }
        return null;
    }
}
