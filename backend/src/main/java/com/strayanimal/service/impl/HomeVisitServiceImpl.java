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
import com.strayanimal.entity.VolunteerApply;
import com.strayanimal.mapper.AdoptionApplyMapper;
import com.strayanimal.mapper.AnimalMapper;
import com.strayanimal.mapper.HomeVisitSignupMapper;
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
        Long cnt = count(new LambdaQueryWrapper<HomeVisitSignup>()
                .eq(HomeVisitSignup::getApplyId, applyId)
                .eq(HomeVisitSignup::getUserId, userId)
                .eq(HomeVisitSignup::getStatus, "已报名"));
        if (!isAssignee && (cnt == null || cnt == 0)) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "仅参与本次家访的工作人员可录入结果");
        }
        String next = passed ? "家访通过" : "已拒绝";
        String visitStatus = passed ? "通过" : "不通过";
        boolean ok = adoptionApplyMapper.update(null, new com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper<AdoptionApply>()
                .eq(AdoptionApply::getId, applyId)
                .eq(AdoptionApply::getStatus, "家访中")
                .set(AdoptionApply::getStatus, next)
                .set(AdoptionApply::getVisitStatus, visitStatus)
                .set(AdoptionApply::getVisitNote, note)) > 0;
        if (!ok) {
            throw new BusinessException(ErrorCode.BIZ_CONFLICT, "状态已变更，请刷新后重试");
        }
        try {
            messageService.sendMessage(apply.getUserId(), passed ? "家访通过" : "家访未通过",
                    passed ? "恭喜！家访通过，请继续完成协议签署。" : ("很遗憾，家访未通过。" + (note != null && !note.isBlank() ? "原因：" + note : "")),
                    "ADOPTION", applyId, "ADOPTION_APPLY");
        } catch (Exception e) {
            log.warn("发送家访结果消息失败: applyId={}", applyId, e);
        }
    }
}
