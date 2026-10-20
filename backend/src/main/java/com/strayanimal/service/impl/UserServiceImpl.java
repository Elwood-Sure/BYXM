package com.strayanimal.service.impl;

import com.strayanimal.common.constant.ErrorCode;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.strayanimal.dto.LoginRequest;
import com.strayanimal.dto.RegisterRequest;
import com.strayanimal.entity.User;
import com.strayanimal.exception.AuthException;
import com.strayanimal.exception.BusinessException;
import com.strayanimal.mapper.UserMapper;
import com.strayanimal.security.JwtUtil;
import com.strayanimal.security.SecurityUtil;
import com.strayanimal.security.UserAuthCache;
import com.strayanimal.service.MessageService;
import com.strayanimal.service.UserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 用户服务实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class UserServiceImpl extends ServiceImpl<UserMapper, User> implements UserService {

    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;
    private final MessageService messageService;
    private final UserAuthCache userAuthCache;

    @Override
    public Map<String, Object> login(LoginRequest request) {
        // 按用户名查询用户
        User user = getOne(new LambdaQueryWrapper<User>()
                .eq(User::getUsername, request.getUsername()));
        if (user == null) {
            throw new AuthException("用户名或密码错误");
        }

        // 检查账号状态
        if ("禁用".equals(user.getStatus())) {
            throw new AuthException("账号已被禁用，请联系管理员");
        }

        // 校验密码
        if (!passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            throw new AuthException("用户名或密码错误");
        }

        // 更新最后登录时间
        user.setLastLoginTime(LocalDateTime.now());
        updateById(user);

        // 构建返回数据
        Map<String, Object> result = new HashMap<>();
        String token = jwtUtil.generateToken(user.getId(), user.getUsername(), user.getRole());
        result.put("token", token);
        result.put("userInfo", user);
        // 脱敏：不返回密码
        user.setPassword(null);
        return result;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void register(RegisterRequest request) {
        // 检查用户名是否已存在
        long count = count(new LambdaQueryWrapper<User>()
                .eq(User::getUsername, request.getUsername()));
        if (count > 0) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "用户名已存在");
        }
        if (request.getPhone() != null && !request.getPhone().isBlank()) {
            Long phoneCount = count(new LambdaQueryWrapper<User>()
                    .eq(User::getPhone, request.getPhone()));
            if (phoneCount != null && phoneCount > 0) {
                throw new BusinessException(ErrorCode.BIZ_CONFLICT, "该手机号已注册");
            }
        }
        if (request.getEmail() != null && !request.getEmail().isBlank()) {
            Long emailCount = count(new LambdaQueryWrapper<User>()
                    .eq(User::getEmail, request.getEmail()));
            if (emailCount != null && emailCount > 0) {
                throw new BusinessException(ErrorCode.BIZ_CONFLICT, "该邮箱已注册");
            }
        }

        User user = new User();
        user.setUsername(request.getUsername());
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setPhone(request.getPhone());
        user.setEmail(request.getEmail());
        user.setRole("USER");
        user.setStatus("正常");

        save(user);
        log.info("新用户注册: username={}, id={}", request.getUsername(), user.getId());

        // 发送欢迎消息
        try {
            messageService.sendMessage(user.getId(), "欢迎加入",
                    "欢迎注册流浪动物救助平台，感谢您对流浪动物的关注与支持！",
                    "SYSTEM", null, null);
        } catch (Exception e) {
            log.warn("发送欢迎消息失败: userId={}", user.getId(), e);
        }
    }

    @Override
    public User getUserById(Long id) {
        User user = getById(id);
        if (user == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "用户不存在");
        }
        user.setPassword(null); // 不暴露密码
        return user;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public User updateUser(Long userId, User user) {
        User existing = getById(userId);
        if (existing == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "用户不存在");
        }
        // 仅更新允许修改的字段
        if (user.getPhone() != null) {
            existing.setPhone(user.getPhone());
        }
        if (user.getEmail() != null) {
            existing.setEmail(user.getEmail());
        }
        if (user.getAvatarUrl() != null) {
            existing.setAvatarUrl(user.getAvatarUrl());
        }
        updateById(existing);
        existing.setPassword(null);
        log.info("用户更新个人信息: userId={}", userId);
        return existing;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updatePassword(Long userId, String oldPassword, String newPassword) {
        User user = getById(userId);
        if (user == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "用户不存在");
        }
        if (!passwordEncoder.matches(oldPassword, user.getPassword())) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "旧密码错误");
        }
        user.setPassword(passwordEncoder.encode(newPassword));
        updateById(user);
        userAuthCache.evict(userId);
        log.info("用户修改密码: userId={}", userId);
    }

    @Override
    public Page<User> queryUserPage(int page, int size, String keyword) {
        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<User>()
                .orderByDesc(User::getCreateTime);
        // 关键词为 null 或空时不额外加条件
        if (StringUtils.hasText(keyword)) {
            wrapper.and(w -> w.like(User::getUsername, keyword)
                    .or()
                    .like(User::getPhone, keyword));
        }
        wrapper.select(User.class, u -> !"password".equals(u.getProperty()));
        return page(new Page<>(page, size), wrapper);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateUserStatus(Long id, String status) {
        User user = getById(id);
        if (user == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "用户不存在");
        }
        if (!"正常".equals(status) && !"禁用".equals(status)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "无效的用户状态，仅支持 '正常' 或 '禁用'");
        }
        String currentRole = SecurityUtil.getCurrentRole();
        if ("ADMIN".equals(currentRole) && "SUPER_ADMIN".equals(user.getRole())) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "无权操作超级管理员账号");
        }
        if ("禁用".equals(status) && "SUPER_ADMIN".equals(user.getRole())) {
            long enabledSuper = count(new LambdaQueryWrapper<User>()
                    .eq(User::getRole, "SUPER_ADMIN")
                    .eq(User::getStatus, "正常"));
            if (enabledSuper <= 1) {
                throw new BusinessException(ErrorCode.BAD_REQUEST, "不能禁用最后一个可用超级管理员");
            }
        }
        user.setStatus(status);
        updateById(user);
        userAuthCache.evict(id);
        log.info("管理员 {} 变更用户状态: userId={}, status={}", SecurityUtil.getCurrentUserId(), id, status);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void resetUserPassword(Long id, String newPassword) {
        User user = getById(id);
        if (user == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "用户不存在");
        }
        if (newPassword == null || newPassword.length() < 6) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "新密码长度不能少于6位");
        }
        user.setPassword(passwordEncoder.encode(newPassword));
        updateById(user);
        userAuthCache.evict(id);
        log.info("管理员 {} 重置用户密码: userId={}", SecurityUtil.getCurrentUserId(), id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public User createAdmin(User user, String password) {
        // 检查用户名是否已存在
        long count = count(new LambdaQueryWrapper<User>()
                .eq(User::getUsername, user.getUsername()));
        if (count > 0) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "用户名已存在");
        }
        if (password == null || password.length() < 6) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "密码长度不能少于6位");
        }
        String role = user.getRole();
        if (!"ADMIN".equals(role) && !"SUPER_ADMIN".equals(role)) {
            role = "ADMIN";
        }
        User admin = new User();
        admin.setUsername(user.getUsername());
        admin.setPassword(passwordEncoder.encode(password));
        admin.setPhone(user.getPhone());
        admin.setEmail(user.getEmail());
        admin.setAvatarUrl(user.getAvatarUrl());
        admin.setRole(role);
        admin.setStatus("正常");
        save(admin);
        admin.setPassword(null);
        log.info("超级管理员 {} 新增管理员: username={}, role={}",
                SecurityUtil.getCurrentUsername(), admin.getUsername(), role);
        return admin;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void batchUpdateStatus(List<Long> ids, String status) {
        if (CollectionUtils.isEmpty(ids)) {
            return;
        }
        if (!"正常".equals(status) && !"禁用".equals(status)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "无效的用户状态，仅支持 '正常' 或 '禁用'");
        }
        List<User> targets = listByIds(ids);
        String currentRole = SecurityUtil.getCurrentRole();
        for (User user : targets) {
            if ("ADMIN".equals(currentRole) && "SUPER_ADMIN".equals(user.getRole())) {
                throw new BusinessException(ErrorCode.FORBIDDEN, "无权操作超级管理员账号");
            }
            if ("禁用".equals(status) && "SUPER_ADMIN".equals(user.getRole())) {
                long enabledSuper = count(new LambdaQueryWrapper<User>()
                        .eq(User::getRole, "SUPER_ADMIN")
                        .eq(User::getStatus, "正常"));
                long superInBatch = targets.stream()
                        .filter(u -> "SUPER_ADMIN".equals(u.getRole()) && "正常".equals(u.getStatus()))
                        .count();
                if (enabledSuper - superInBatch < 1 && superInBatch > 0) {
                    throw new BusinessException(ErrorCode.BAD_REQUEST, "不能禁用全部可用超级管理员，至少保留一个");
                }
            }
        }
        List<User> list = ids.stream().map(id -> {
            User user = new User();
            user.setId(id);
            user.setStatus(status);
            return user;
        }).collect(Collectors.toList());
        updateBatchById(list);
        ids.forEach(userAuthCache::evict);
        log.info("管理员 {} 批量变更用户状态: ids={}, status={}, count={}",
                SecurityUtil.getCurrentUserId(), ids, status, ids.size());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteUser(Long id) {
        // 安全加固（SEC-7）：禁止删除当前登录账号
        Long currentId = SecurityUtil.getCurrentUserId();
        if (currentId != null && currentId.equals(id)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "不能删除当前登录账号");
        }
        User user = getById(id);
        if (user == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "用户不存在");
        }
        // 安全加固（SEC-7）：禁止删除最后一个超级管理员
        if ("SUPER_ADMIN".equals(user.getRole())) {
            long superCount = count(new LambdaQueryWrapper<User>()
                    .eq(User::getRole, "SUPER_ADMIN"));
            if (superCount <= 1) {
                throw new BusinessException(ErrorCode.BAD_REQUEST, "不能删除最后一个超级管理员账号");
            }
        }
        removeById(id);
        userAuthCache.evict(id);
        log.info("超级管理员 {} 删除用户: userId={}, username={}",
                SecurityUtil.getCurrentUsername(), id, user.getUsername());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void batchRemove(List<Long> ids) {
        if (CollectionUtils.isEmpty(ids)) {
            return;
        }
        // 安全加固（SEC-7）：禁止批量删除中包含当前登录账号
        Long currentId = SecurityUtil.getCurrentUserId();
        if (currentId != null && ids.contains(currentId)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "不能删除当前登录账号");
        }
        List<User> users = listByIds(ids);
        if (users.size() != ids.size()) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "部分用户不存在，请刷新后重试");
        }
        // 安全加固（SEC-7）：批量删除不得包含全部超级管理员，至少保留一个
        long superInBatch = users.stream()
                .filter(u -> "SUPER_ADMIN".equals(u.getRole()))
                .count();
        if (superInBatch > 0) {
            long superCount = count(new LambdaQueryWrapper<User>()
                    .eq(User::getRole, "SUPER_ADMIN"));
            if (superCount <= superInBatch) {
                throw new BusinessException(ErrorCode.BAD_REQUEST, "不能删除所有超级管理员账号，至少保留一个");
            }
        }
        removeByIds(ids);
        ids.forEach(userAuthCache::evict);
        log.info("超级管理员 {} 批量删除用户: ids={}, count={}",
                SecurityUtil.getCurrentUsername(), ids, ids.size());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void resetPasswordByPhone(String phone, String newPassword) {
        List<User> users = list(new LambdaQueryWrapper<User>()
                .eq(User::getPhone, phone));
        if (users == null || users.isEmpty()) {
            throw new BusinessException("该手机号未注册");
        }
        if (users.size() > 1) {
            log.error("手机号对应多个账号: phone={}, count={}", phone, users.size());
            throw new BusinessException(ErrorCode.BIZ_CONFLICT, "该手机号存在异常，请联系管理员");
        }
        User user = users.get(0);
        user.setPassword(passwordEncoder.encode(newPassword));
        updateById(user);
        userAuthCache.evict(user.getId());
        log.info("用户通过手机号重置密码: userId={}, phone={}", user.getId(), phone);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void resetPasswordByEmail(String email, String newPassword) {
        List<User> users = list(new LambdaQueryWrapper<User>()
                .eq(User::getEmail, email));
        if (users == null || users.isEmpty()) {
            throw new BusinessException("该邮箱未注册");
        }
        if (users.size() > 1) {
            log.error("邮箱对应多个账号: email={}, count={}", email, users.size());
            throw new BusinessException(ErrorCode.BIZ_CONFLICT, "该邮箱存在异常，请联系管理员");
        }
        User user = users.get(0);
        user.setPassword(passwordEncoder.encode(newPassword));
        updateById(user);
        userAuthCache.evict(user.getId());
        log.info("用户通过邮箱重置密码: userId={}, email={}", user.getId(), email);
    }
}
