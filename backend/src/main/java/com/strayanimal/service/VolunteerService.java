package com.strayanimal.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.strayanimal.entity.VolunteerApply;

public interface VolunteerService extends IService<VolunteerApply> {
    void apply(VolunteerApply apply);
    Page<VolunteerApply> queryMyPage(int page, int size);
    Page<VolunteerApply> queryAdminPage(int page, int size, String status);
    void review(Long id, String status, String comment);
}
