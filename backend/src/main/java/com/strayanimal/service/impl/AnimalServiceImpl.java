package com.strayanimal.service.impl;

import com.strayanimal.common.constant.ErrorCode;

import com.strayanimal.common.constant.AnimalStatus;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.strayanimal.common.RedisService;
import com.strayanimal.dto.AnimalPageQuery;
import com.strayanimal.dto.AnimalSaveDTO;
import com.strayanimal.entity.Animal;
import com.strayanimal.exception.BusinessException;
import com.strayanimal.mapper.AnimalMapper;
import com.strayanimal.service.AnimalService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.util.List;

/**
 * 动物服务实现。
 * <p>
 * 动物列表（queryPage）接入 Redis 热点缓存：
 * - 查询时以 分页参数+筛选条件 为 key 读取缓存，命中直接返回；
 * - 未命中查库并把结果写入缓存（TTL 5 分钟），减轻数据库压力；
 * - 写操作（新增/编辑/状态变更/删除）后按通配模式失效整个列表缓存，保证数据一致。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AnimalServiceImpl extends ServiceImpl<AnimalMapper, Animal> implements AnimalService {

    /** 动物列表缓存前缀 */
    private static final String LIST_CACHE_PREFIX = "animal:list:";

    /** 列表缓存时长（秒） */
    private static final long LIST_CACHE_TTL = 300;

    private final RedisService redisService;
    private final ObjectMapper objectMapper;

    @Override
    public Page<Animal> queryPage(AnimalPageQuery query) {
        String cacheKey = buildCacheKey(query);

        // 1. 尝试命中缓存（关键词搜索不缓存，cacheKey 为 null）
        if (cacheKey != null) {
            String cached = redisService.get(cacheKey);
            if (cached != null) {
                try {
                    Page<Animal> cachedPage = objectMapper.readValue(cached, new TypeReference<Page<Animal>>() {});
                    log.debug("动物列表缓存命中: key={}", cacheKey);
                    return cachedPage;
                } catch (Exception e) {
                    log.warn("动物列表缓存反序列化失败，回源数据库: {}", e.getMessage());
                }
            }
        }

        // 2. 未命中 → 查数据库
        LambdaQueryWrapper<Animal> wrapper = new LambdaQueryWrapper<Animal>()
                .eq(StringUtils.hasText(query.getStatus()), Animal::getStatus, query.getStatus())
                .eq(StringUtils.hasText(query.getSpecies()), Animal::getSpecies, query.getSpecies())
                .like(StringUtils.hasText(query.getKeyword()), Animal::getName, query.getKeyword())
                .eq(StringUtils.hasText(query.getUrgency()), Animal::getUrgency, query.getUrgency())
                .orderByDesc(Animal::getCreateTime);
        Page<Animal> result = page(new Page<>(query.getPage(), query.getSize()), wrapper);

        // 3. 写入缓存
        if (cacheKey != null) {
            try {
                redisService.set(cacheKey, objectMapper.writeValueAsString(result), LIST_CACHE_TTL);
                log.debug("动物列表缓存写入: key={}, total={}", cacheKey, result.getTotal());
            } catch (Exception e) {
                log.warn("动物列表缓存序列化失败: {}", e.getMessage());
            }
        }
        return result;
    }

    @Override
    public Animal getByIdForUpdate(Long id) {
        return baseMapper.selectByIdForUpdate(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Animal saveAnimal(AnimalSaveDTO dto) {
        Animal animal = new Animal();
        BeanUtils.copyProperties(dto, animal);
        animal.setStatus(AnimalStatus.AVAILABLE); // 新增默认为待领养
        save(animal);
        evictListCache();
        log.info("新增动物: id={}, name={}", animal.getId(), animal.getName());
        return animal;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Animal updateAnimal(Long id, AnimalSaveDTO dto) {
        Animal existing = getById(id);
        if (existing == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "动物不存在");
        }
        String keepStatus = existing.getStatus();
        BeanUtils.copyProperties(dto, existing);
        existing.setId(id);
        // status 不随编辑表单变更，避免 null 覆盖或绕过状态机
        existing.setStatus(keepStatus);
        updateById(existing);
        evictListCache();
        log.info("更新动物: id={}", id);
        return existing;
    }

    private void assertAnimalStatus(String status) {
        if (!AnimalStatus.AVAILABLE.equals(status) && !AnimalStatus.ADOPTED.equals(status)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "无效的动物状态: " + status);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateStatus(Long id, String status) {
        assertAnimalStatus(status);
        Animal animal = getById(id);
        if (animal == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "动物不存在");
        }
        animal.setStatus(status);
        updateById(animal);
        evictListCache();
        log.info("更新动物状态: id={}, status={}", id, status);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean markAvailableIfAdopted(Long id) {
        boolean updated = lambdaUpdate()
                .eq(Animal::getId, id)
                .eq(Animal::getStatus, AnimalStatus.ADOPTED)
                .set(Animal::getStatus, AnimalStatus.AVAILABLE)
                .update();
        if (updated) {
            evictListCache();
            log.info("动物退回待领养（申请被拒/家访未通过）: id={}", id);
        }
        return updated;
    }

    @Override
    public boolean markAdoptedIfPending(Long id) {
        boolean updated = lambdaUpdate()
                .eq(Animal::getId, id)
                .eq(Animal::getStatus, AnimalStatus.AVAILABLE)
                .set(Animal::getStatus, AnimalStatus.ADOPTED)
                .update();
        if (updated) {
            evictListCache();
            log.info("动物状态流转为已领养（并发校验通过）: id={}", id);
        } else {
            log.warn("动物状态流转失败，当前状态非「待领养」: id={}", id);
        }
        return updated;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void removeAnimal(Long id) {
        removeById(id);
        evictListCache();
        log.info("逻辑删除动物: id={}", id);
    }

    /**
     * 失效整个动物列表缓存（写操作后调用）。
     * 事务内延迟到 afterCommit，避免提交前并发读把旧数据回填缓存。
     */
    private void evictListCache() {
        if (org.springframework.transaction.support.TransactionSynchronizationManager.isSynchronizationActive()) {
            org.springframework.transaction.support.TransactionSynchronizationManager.registerSynchronization(
                    new org.springframework.transaction.support.TransactionSynchronization() {
                        @Override
                        public void afterCommit() {
                            evictListCacheNow();
                        }
                    });
            return;
        }
        evictListCacheNow();
    }

    private void evictListCacheNow() {
        redisService.deleteByPattern(LIST_CACHE_PREFIX + "*");
        log.debug("动物列表缓存已失效");
    }

    /**
     * 按查询条件构建缓存 key。
     * 用户输入统一做归一化后哈希，不回显任何原始参数，避免分隔符冲突、长关键词截断碰撞与缓存污染。
     * 关键词搜索结果分散、命中率低，且可被随机关键词刷爆 Redis，因此不参与缓存。
     */
    private String buildCacheKey(AnimalPageQuery query) {
        if (StringUtils.hasText(query.getKeyword())) {
            return null;
        }
        String raw = query.getPage() + "|" + query.getSize() + "|"
                + normalizeFilter(query.getStatus()) + "|"
                + normalizeFilter(query.getSpecies()) + "|"
                + normalizeFilter(query.getUrgency());
        return LIST_CACHE_PREFIX + sha256Hex(raw);
    }

    private String normalizeFilter(String value) {
        return StringUtils.hasText(value) ? value.trim() : "-";
    }

    private String sha256Hex(String value) {
        try {
            java.security.MessageDigest digest = java.security.MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(value.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder(hash.length * 2);
            for (byte b : hash) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (java.security.NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 unavailable", e);
        }
    }

    @Override
    public Page<Animal> queryPublicPage(AnimalPageQuery query) {
        // status 为空表示查询全部（含已领养），由调用方决定是否筛选
        return queryPage(query);
    }

    @Override
    public Animal getPublicDetail(Long id) {
        Animal animal = getById(id);
        if (animal == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "动物不存在");
        }
        return animal;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void batchRemove(List<Long> ids) {
        if (CollectionUtils.isEmpty(ids)) {
            return;
        }
        removeByIds(ids);
        evictListCache();
        log.info("批量删除动物: ids={}, count={}", ids, ids.size());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void batchUpdateStatus(List<Long> ids, String status) {
        if (CollectionUtils.isEmpty(ids)) {
            return;
        }
        assertAnimalStatus(status);
        List<Animal> animals = listByIds(ids);
        animals.forEach(a -> a.setStatus(status));
        updateBatchById(animals);
        evictListCache();
        log.info("批量更新动物状态: ids={}, status={}, count={}", ids, status, ids.size());
    }
}