package com.strayanimal.task;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.strayanimal.common.constant.AdoptionApplyStatus;
import com.strayanimal.entity.AdoptionApply;
import com.strayanimal.entity.AdoptionFollowUp;
import com.strayanimal.mapper.AdoptionApplyMapper;
import com.strayanimal.mapper.AdoptionFollowUpMapper;
import com.strayanimal.service.MessageService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 回访提醒：接宠后长期未回访则提醒用户/管理员，配合归档形成闭环。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class FollowUpReminderTask {

    private final AdoptionApplyMapper adoptionApplyMapper;
    private final AdoptionFollowUpMapper adoptionFollowUpMapper;
    private final MessageService messageService;

    /** 每天 09:30 扫描 */
    @Scheduled(cron = "0 30 9 * * *")
    public void remindFollowUp() {
        LocalDateTime now = LocalDateTime.now();
        List<AdoptionApply> list = adoptionApplyMapper.selectList(new LambdaQueryWrapper<AdoptionApply>()
                .in(AdoptionApply::getStatus, AdoptionApplyStatus.PICKED_UP, AdoptionApplyStatus.FOLLOW_UP)
                .isNotNull(AdoptionApply::getPickTime));
        if (list.isEmpty()) {
            return;
        }
        List<AdoptionFollowUp> fus = adoptionFollowUpMapper.selectList(null);
        Map<Long, LocalDateTime> lastFu = fus.stream()
                .filter(f -> f.getApplyId() != null && f.getCreateTime() != null)
                .collect(Collectors.toMap(AdoptionFollowUp::getApplyId,
                        AdoptionFollowUp::getCreateTime,
                        (a, b) -> a.isAfter(b) ? a : b));

        int sent = 0;
        for (AdoptionApply a : list) {
            LocalDateTime baseTime = lastFu.containsKey(a.getId()) ? lastFu.get(a.getId()) : a.getPickTime();
            if (baseTime == null) {
                continue;
            }
            long days = java.time.Duration.between(baseTime, now).toDays();
            try {
                if (days >= 7 && days < 15) {
                    messageService.sendMessage(a.getUserId(), "回访提醒",
                            "您领养的宠物（申请#" + a.getId() + "）已有 " + days + " 天未提交回访，请在平台填写近况。",
                            "ADOPTION", a.getId(), "ADOPTION_APPLY");
                    sent++;
                } else if (days >= 15) {
                    messageService.sendMessage(a.getUserId(), "回访逾期提醒",
                            "申请#" + a.getId() + " 已 " + days + " 天未回访，请尽快反馈宠物近况。",
                            "ADOPTION", a.getId(), "ADOPTION_APPLY");
                    messageService.sendMessage(1L, "领养回访逾期",
                            "申请#" + a.getId() + " 接宠后已 " + days + " 天未完成回访/归档，请跟进。",
                            "ADOPTION", a.getId(), "ADOPTION_APPLY");
                    sent += 2;
                }
            } catch (Exception e) {
                log.warn("回访提醒失败: applyId={}", a.getId(), e);
            }
        }
        log.info("回访提醒完成: 待回访 {} 条, 发送 {} 条", list.size(), sent);
    }
}
