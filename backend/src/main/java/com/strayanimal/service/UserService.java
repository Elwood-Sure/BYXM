package com.strayanimal.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.strayanimal.dto.LoginRequest;
import com.strayanimal.dto.RegisterRequest;
import com.strayanimal.entity.User;

import java.util.List;
import java.util.Map;

public interface UserService extends IService<User> {

    Map<String, Object> login(LoginRequest request);

    void register(RegisterRequest request);

    User getUserById(Long id);

    User updateUser(Long userId, User user);

    void updatePassword(Long userId, String oldPassword, String newPassword);

    /**
     * 查询用户分页列表（管理端）
     */
    Page<User> queryUserPage(int page, int size, String keyword);

    /**
     * 禁用/启用用户（管理端）
     */
    void updateUserStatus(Long id, String status);

    /**
     * 管理员重置用户密码
     */
    void resetUserPassword(Long id, String newPassword);

    /**
     * 新增管理员（管理端，超级管理员权限）
     */
    User createAdmin(User user, String password);

    /**
     * 批量启用/禁用用户
     */
    void batchUpdateStatus(List<Long> ids, String status);

    /**
     * 删除用户（逻辑删除，超级管理员权限）
     * 禁止删除当前登录账号与最后一个超级管理员
     */
    void deleteUser(Long id);

    /**
     * 批量删除用户（逻辑删除）
     */
    void batchRemove(List<Long> ids);

    /**
     * 根据手机号重置密码
     *
     * @param phone       手机号
     * @param newPassword 新密码（明文）
     */
    void resetPasswordByPhone(String phone, String newPassword);

    void resetPasswordByEmail(String email, String newPassword);
}
