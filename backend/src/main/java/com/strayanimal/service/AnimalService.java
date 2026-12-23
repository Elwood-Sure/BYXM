package com.strayanimal.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.strayanimal.dto.AnimalPageQuery;
import com.strayanimal.dto.AnimalSaveDTO;
import com.strayanimal.entity.Animal;

import java.util.List;

public interface AnimalService extends IService<Animal> {

    Page<Animal> queryPage(AnimalPageQuery query);

    /**
     * 在当前事务内对动物加行锁后查询，用于领养申请防重复提交的并发串行化。
     */
    Animal getByIdForUpdate(Long id);

    Animal saveAnimal(AnimalSaveDTO dto);

    Animal updateAnimal(Long id, AnimalSaveDTO dto);

    void updateStatus(Long id, String status);

    /**
     * 将动物标记为已领养（并发防护版）。
     * 仅当动物当前状态为「待领养」时才流转为「已领养」，
     * 通过条件更新保证并发下只有一条申请能成功占用动物。
     *
     * @param id 动物 id
     * @return true=状态流转成功；false=动物不存在或当前状态非「待领养」（已被其他申请领养）
     */
    boolean markAdoptedIfPending(Long id);

    /** 拒绝/失败时把动物退回待领养，允许重新申请 */
    boolean markAvailableIfAdopted(Long id);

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
