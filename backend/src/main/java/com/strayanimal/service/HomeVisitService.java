package com.strayanimal.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.strayanimal.entity.HomeVisitSignup;

import java.util.List;
import java.util.Map;

public interface HomeVisitService extends IService<HomeVisitSignup> {

    /** 可报名的家访（状态=家访中，且本人未报名或已取消） */
    Page<Map<String, Object>> queryOpenVisits(int page, int size);

    /** 我的任务：被指派 + 已报名 */
    Map<String, Object> queryMyTasks();

    /** 报名参加家访 */
    void signup(Long applyId);

    /** 取消报名 */
    void cancelSignup(Long applyId);

    /** 某次家访的报名名单 */
    List<HomeVisitSignup> listSignups(Long applyId);

    /** 去家访的人录入结果 */
    void submitVisitResult(Long applyId, boolean passed, String note);
}
