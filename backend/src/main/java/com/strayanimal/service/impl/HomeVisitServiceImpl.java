package com.strayanimal.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.strayanimal.exception.BusinessException;
import com.strayanimal.common.constant.ErrorCode;
import com.strayanimal.entity.AdoptionApply;
import com.strayanimal.entity.Animal;
import com.strayanimal.entity.HomeVisitSignup;
import com.strayanimal.entity.HomeVisitVote;
import com.strayanimal.entity.VolunteerApply;
import com.strayanimal.mapper.AdoptionApplyMapper;
import com.strayanimal.mapper.AnimalMapper;
import com.strayanimal.service.AnimalService;
import com.strayanimal.mapper.HomeVisitSignupMapper;
import com.strayanimal.mapper.HomeVisitVoteMapper;
import com.strayanimal.mapper.VolunteerApplyMapper;
import com.strayanimal.security.SecurityUtil;
import com.strayanimal.service.HomeVisitService;
import com.strayanimal.service.MessageService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class HomeVisitServiceImpl extends ServiceImpl<HomeVisitSignupMapper, HomeVisitSignup> implements HomeVisitService {

    private final AdoptionApplyMapper adoptionApplyMapper;
    private final AnimalMapper animalMapper;
    private final VolunteerApplyMapper volunteerApplyMapper;
    private final MessageService messageService;
    private final AnimalService animalService;
    private final HomeVisitVoteMapper homeVisitVoteMapper;

    private void requireStaff() {
        Long userId = SecurityUtil.getCurrentUserId();
        VolunteerApply va = volunteerApplyMapper.selectOne(new LambdaQueryWrapper<VolunteerApply>()
                .eq(VolunteerApply::getUserId, userId)
                .eq(VolunteerApply::getStatus, "已通过")
                .last("LIMIT 1"));
        if (va == null) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "仅工作人员（志愿者申请已通过）可操作");
        }
    }

    private Map<String, Object> toVo(AdoptionApply a) {
        Map<String, Object> m = new HashMap<>();
        m.put("applyId", a.getId());
        m.put("animalId", a.getAnimalId());
        m.put("applicantName", a.getApplicantName());
        m.put("phone", a.getPhone());
        m.put("address", a.getAddress());
        m.put("visitTime", a.getVisitTime());
        m.put("visitNote", a.getVisitNote());
        m.put("visitStatus", a.getVisitStatus());
        m.put("status", a.getStatus());
        m.put("assigneeId", a.getVisitAssigneeId());
        Animal animal = a.getAnimalId() != null ? animalMapper.selectById(a.getAnimalId()) : null;
        m.put("animalName", animal != null ? animal.getName() : null);
        m.put("shelterLocation", animal != null ? animal.getShelterLocation() : null);
        return m;
    }

    @Override
    public Page<Map<String, Object>> queryOpenVisits(int page, int size) {
        requireStaff();
        Long userId = SecurityUtil.getCurrentUserId();
        List<Long> signed = list(new LambdaQueryWrapper<HomeVisitSignup>()
                        .eq(HomeVisitSignup::getUserId, userId)
                        .eq(HomeVisitSignup::getStatus, "已报名"))
                .stream().map(HomeVisitSignup::getApplyId).toList();
        Page<AdoptionApply> p = adoptionApplyMapper.selectPage(new Page<>(page, size),
                new LambdaQueryWrapper<AdoptionApply>()
                        .eq(AdoptionApply::getStatus, "家访中")
                        .orderByDesc(AdoptionApply::getVisitTime));
        Page<Map<String, Object>> out = new Page<>(p.getCurrent(), p.getSize(), p.getTotal());
        List<Map<String, Object>> records = new ArrayList<>();
        for (AdoptionApply a : p.getRecords()) {
            Map<String, Object> m = toVo(a);
            m.put("signed", signed.contains(a.getId()));
            m.put("isAssignee", userId.equals(a.getVisitAssigneeId()));
            records.add(m);
        }
        out.setRecords(records);
        return out;
    }

    @Override
    public Map<String, Object> queryMyTasks() {
        requireStaff();
        Long userId = SecurityUtil.getCurrentUserId();
        List<AdoptionApply> assigned = adoptionApplyMapper.selectList(new LambdaQueryWrapper<AdoptionApply>()
                .eq(AdoptionApply::getVisitAssigneeId, userId)
                .in(AdoptionApply::getStatus, "家访中", "家访通过")
                .orderByDesc(AdoptionApply::getVisitTime));
        List<Long> myApplyIds = list(new LambdaQueryWrapper<HomeVisitSignup>()
                        .eq(HomeVisitSignup::getUserId, userId)
                        .eq(HomeVisitSignup::getStatus, "已报名"))
                .stream().map(HomeVisitSignup::getApplyId).toList();
        List<AdoptionApply> joined = myApplyIds.isEmpty() ? new ArrayList<>()
                : adoptionApplyMapper.selectList(new LambdaQueryWrapper<AdoptionApply>()
                        .in(AdoptionApply::getId, myApplyIds)
                        .orderByDesc(AdoptionApply::getVisitTime));
        List<Map<String, Object>> assignedVo = new ArrayList<>();
        for (AdoptionApply a : assigned) assignedVo.add(toVo(a));
        List<Map<String, Object>> joinedVo = new ArrayList<>();
        for (AdoptionApply a : joined) {
            Map<String, Object> m = toVo(a);
            m.put("signed", true);
            joinedVo.add(m);
        }
        Map<String, Object> res = new HashMap<>();
        res.put("assigned", assignedVo);
        res.put("joined", joinedVo);
        return res;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void signup(Long applyId) {
        requireStaff();
        Long userId = SecurityUtil.getCurrentUserId();
        AdoptionApply apply = adoptionApplyMapper.selectById(applyId);
        if (apply == null || !"家访中".equals(apply.getStatus())) {
            throw new BusinessException(ErrorCode.BIZ_CONFLICT, "该家访不存在或已结束");
        }
        if (userId.equals(apply.getVisitAssigneeId())) {
            throw new BusinessException(ErrorCode.BIZ_CONFLICT, "您已被指派为本次家访主责人");
        }
        HomeVisitSignup exist = getOne(new LambdaQueryWrapper<HomeVisitSignup>()
                .eq(HomeVisitSignup::getApplyId, applyId)
                .eq(HomeVisitSignup::getUserId, userId)
                .last("LIMIT 1"));
        if (exist != null && "已报名".equals(exist.getStatus())) {
            throw new BusinessException(ErrorCode.BIZ_CONFLICT, "已报名该家访");
        }
        if (exist != null) {
            update(new LambdaUpdateWrapper<HomeVisitSignup>()
                    .eq(HomeVisitSignup::getId, exist.getId())
                    .set(HomeVisitSignup::getStatus, "已报名"));
        } else {
            HomeVisitSignup s = new HomeVisitSignup();
            s.setApplyId(applyId);
            s.setUserId(userId);
            s.setStatus("已报名");
            save(s);
        }
        try {
            if (apply.getVisitAssigneeId() != null) {
                messageService.sendMessage(apply.getVisitAssigneeId(), "家访有新志愿者报名",
                        "有工作人员报名参加您主责的家访（申请#" + applyId + "）。", "VOLUNTEER", applyId, "HOME_VISIT");
            }
            messageService.sendMessage(apply.getUserId(), "家访人员已就位",
                    "您申请的家访（申请#" + applyId + "）已有工作人员报名参加。", "ADOPTION", applyId, "ADOPTION_APPLY");
        } catch (Exception e) {
            log.warn("发送家访报名消息失败: applyId={}", applyId, e);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void cancelSignup(Long applyId) {
        Long userId = SecurityUtil.getCurrentUserId();
        boolean ok = update(new LambdaUpdateWrapper<HomeVisitSignup>()
                .eq(HomeVisitSignup::getApplyId, applyId)
                .eq(HomeVisitSignup::getUserId, userId)
                .eq(HomeVisitSignup::getStatus, "已报名")
                .set(HomeVisitSignup::getStatus, "已取消"));
        if (!ok) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "未找到可取消的报名记录");
        }
    }

    @Override
    public List<HomeVisitSignup> listSignups(Long applyId) {
        return list(new LambdaQueryWrapper<HomeVisitSignup>()
                .eq(HomeVisitSignup::getApplyId, applyId)
                .eq(HomeVisitSignup::getStatus, "已报名"));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void submitVisitResult(Long applyId, boolean passed, String note) {
        Long userId = SecurityUtil.getCurrentUserId();
        AdoptionApply apply = adoptionApplyMapper.selectById(applyId);
        if (apply == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "领养申请不存在");
        }
        if (!"家访中".equals(apply.getStatus())) {
            throw new BusinessException(ErrorCode.BIZ_CONFLICT, "当前状态无法录入家访结果");
        }
        boolean isAssignee = userId.equals(apply.getVisitAssigneeId());
        List<HomeVisitSignup> signups = list(new LambdaQueryWrapper<HomeVisitSignup>()
                .eq(HomeVisitSignup::getApplyId, applyId)
                .eq(HomeVisitSignup::getStatus, "已报名"));
        boolean joined = signups.stream().anyMatch(s -> userId.equals(s.getUserId()));
        if (!isAssignee && !joined) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "仅参与本次家访的工作人员可投票");
        }

        // 一人一票，可改票
        HomeVisitVote exist = homeVisitVoteMapper.selectOne(new LambdaQueryWrapper<HomeVisitVote>()
                .eq(HomeVisitVote::getApplyId, applyId)
                .eq(HomeVisitVote::getUserId, userId)
                .last("LIMIT 1"));
        if (exist != null) {
            exist.setPassed(passed ? 1 : 0);
            exist.setNote(note);
            homeVisitVoteMapper.updateById(exist);
        } else {
            HomeVisitVote vote = new HomeVisitVote();
            vote.setApplyId(applyId);
            vote.setUserId(userId);
            vote.setPassed(passed ? 1 : 0);
            vote.setNote(note);
            homeVisitVoteMapper.insert(vote);
        }

        // 预期投票人：主责 + 已报名（去重）
        java.util.Set<Long> expected = new java.util.LinkedHashSet<>();
        if (apply.getVisitAssigneeId() != null) {
            expected.add(apply.getVisitAssigneeId());
        }
        for (HomeVisitSignup s : signups) {
            expected.add(s.getUserId());
        }
        if (expected.isEmpty()) {
            expected.add(userId);
        }

        List<HomeVisitVote> votes = homeVisitVoteMapper.selectList(new LambdaQueryWrapper<HomeVisitVote>()
                .eq(HomeVisitVote::getApplyId, applyId));
        long yes = votes.stream().filter(v -> Integer.valueOf(1).equals(v.getPassed())).count();
        long no = votes.stream().filter(v -> Integer.valueOf(0).equals(v.getPassed())).count();
        int total = expected.size();
        int voted = (int) votes.stream().filter(v -> expected.contains(v.getUserId())).count();

        // 多数决：通过票 > 总人数/2 → 通过；不通过票 >= 总人数/2 → 不通过
        boolean decided = false;
        String next = null;
        String visitStatus = null;
        String userTitle = null;
        String userContent = null;

        if (yes * 2 > total) {
            decided = true;
            next = "家访通过";
            visitStatus = "通过";
            userTitle = "家访通过";
            userContent = "恭喜！家访多数通过，请继续完成协议签署。";
        } else if (no * 2 > total) {
            decided = true;
            next = "已拒绝";
            visitStatus = "不通过";
            userTitle = "家访未通过";
            userContent = "很遗憾，家访未通过。" + (note != null && !note.isBlank() ? "意见：" + note : "");
        } else if (voted >= total && yes == no) {
            // 平票 → 交管理员裁决，状态保持家访中
            try {
                messageService.sendMessage(1L, "家访投票平票，待裁决",
                        "领养申请#" + applyId + " 家访投票 " + yes + ":" + no + " 平票，请管理端裁决。",
                        "ADOPTION", applyId, "ADOPTION_APPLY");
            } catch (Exception e) {
                log.warn("发送平票通知失败: applyId={}", applyId, e);
            }
        }

        if (decided) {
            String reason = votes.stream()
                    .filter(v -> Integer.valueOf(0).equals(v.getPassed()) && v.getNote() != null && !v.getNote().isBlank())
                    .map(HomeVisitVote::getNote)
                    .findFirst()
                    .orElse(note);
            boolean ok = adoptionApplyMapper.update(null,
                    new com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper<AdoptionApply>()
                            .eq(AdoptionApply::getId, applyId)
                            .eq(AdoptionApply::getStatus, "家访中")
                            .set(AdoptionApply::getStatus, next)
                            .set(AdoptionApply::getVisitStatus, visitStatus)
                            .set(AdoptionApply::getVisitNote, reason)) > 0;
            if (ok) {
                if ("已拒绝".equals(next)) {
                    animalService.markAvailableIfAdopted(apply.getAnimalId());
                }
                try {
                    messageService.sendMessage(apply.getUserId(), userTitle, userContent,
                            "ADOPTION", applyId, "ADOPTION_APPLY");
                } catch (Exception e) {
                    log.warn("发送家访结果消息失败: applyId={}", applyId, e);
                }
            }
        } else {
            log.info("家访投票未决: applyId={} yes={} no={} voted={}/{}", applyId, yes, no, voted, total);
        }
    }
}
