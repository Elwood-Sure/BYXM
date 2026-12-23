package com.strayanimal.service.impl;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.strayanimal.common.constant.AdoptionApplyStatus;
import com.strayanimal.common.constant.AnimalStatus;
import com.strayanimal.dto.AdoptionApplyDTO;
import com.strayanimal.entity.AdoptionApply;
import com.strayanimal.entity.Animal;
import com.strayanimal.exception.BusinessException;
import com.strayanimal.mapper.AdoptionApplyMapper;
import com.strayanimal.service.AnimalService;
import com.strayanimal.service.MessageService;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * CQ-5：审核状态流转 —— 领养审核（review / signAgreement / cancelApply）单元测试
 * <p>覆盖 BL-6（P2 已实现）的并发防护核心：审核通过前校验动物状态（仅待领养可流转），
 * 以及状态机非法流转、重复审核、拒绝原因必填等校验。</p>
 */
@ExtendWith(MockitoExtension.class)
class AdoptionApplyServiceTest {

    @Mock
    private AnimalService animalService;
    @Mock
    private MessageService messageService;
    @Mock
    private AdoptionApplyMapper mapper;

    private AdoptionApplyServiceImpl service;

    /**
     * 纯单元测试不会加载 MyBatis 容器，LambdaUpdateWrapper 需要实体列缓存，
     * 这里手动初始化一次，避免 "can not find lambda cache for this entity"。
     */
    @BeforeAll
    static void initTableInfo() {
        TableInfoHelper.initTableInfo(
                new MapperBuilderAssistant(new MybatisConfiguration(), ""), AdoptionApply.class);
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @BeforeEach
    void setUp() {
        service = spy(new AdoptionApplyServiceImpl(animalService, messageService,
                org.mockito.Mockito.mock(com.strayanimal.mapper.AdoptionFollowUpMapper.class)));
        ReflectionTestUtils.setField(service, "baseMapper", mapper);
    }

    private AdoptionApply pendingApply(Long id, Long animalId, Long userId) {
        AdoptionApply apply = new AdoptionApply();
        apply.setId(id);
        apply.setAnimalId(animalId);
        apply.setUserId(userId);
        apply.setStatus(AdoptionApplyStatus.PENDING);
        return apply;
    }

    @Test
    @DisplayName("提交领养申请时锁定动物行并拦截重复待审核申请")
    void apply_duplicatePending_shouldReject() {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(200L, null, List.of(() -> "ROLE_USER")));
        AdoptionApplyDTO dto = new AdoptionApplyDTO();
        dto.setAnimalId(100L);
        Animal animal = new Animal();
        animal.setId(100L);
        animal.setStatus(AnimalStatus.AVAILABLE);
        when(animalService.getByIdForUpdate(100L)).thenReturn(animal);
        doReturn(1L).when(service).count(any());

        BusinessException ex = assertThrows(BusinessException.class, () -> service.apply(dto));

        assertEquals(4001, ex.getCode());
        verify(animalService).getByIdForUpdate(100L);
    }

    @Test
    @DisplayName("申请不存在时审核抛出 404")
    void review_applyNotFound_shouldThrowNotFound() {
        when(mapper.selectById(1L)).thenReturn(null);
        BusinessException ex = assertThrows(BusinessException.class,
                () -> service.review(1L, AdoptionApplyStatus.APPROVED, "ok"));
        assertEquals(404, ex.getCode());
    }

    @Test
    @DisplayName("已审核（非待审核）的申请不可重复审核")
    void review_alreadyReviewed_shouldReject() {
        AdoptionApply apply = pendingApply(1L, 100L, 200L);
        apply.setStatus(AdoptionApplyStatus.APPROVED);
        when(mapper.selectById(1L)).thenReturn(apply);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> service.review(1L, AdoptionApplyStatus.REJECTED, "原因"));
        assertEquals(4001, ex.getCode());
        verify(animalService, never()).markAdoptedIfPending(anyLong());
    }

    @Test
    @DisplayName("非法审核状态值被拒绝")
    void review_invalidStatus_shouldReject() {
        AdoptionApply apply = pendingApply(1L, 100L, 200L);
        when(mapper.selectById(1L)).thenReturn(apply);
        assertThrows(BusinessException.class,
                () -> service.review(1L, AdoptionApplyStatus.PENDING, null));
    }

    @Test
    @DisplayName("拒绝申请必须填写拒绝原因")
    void review_rejectWithoutComment_shouldReject() {
        AdoptionApply apply = pendingApply(1L, 100L, 200L);
        when(mapper.selectById(1L)).thenReturn(apply);
        BusinessException ex = assertThrows(BusinessException.class,
                () -> service.review(1L, AdoptionApplyStatus.REJECTED, "  "));
        assertEquals(400, ex.getCode());
    }

    @Test
    @DisplayName("审核通过但动物已非待领养时拒绝流转（并发防护）")
    void review_approveWhenAnimalNotAvailable_shouldReject() {
        AdoptionApply apply = pendingApply(1L, 100L, 200L);
        when(mapper.selectById(1L)).thenReturn(apply);
        when(animalService.markAdoptedIfPending(100L)).thenReturn(false);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> service.review(1L, AdoptionApplyStatus.APPROVED, "ok"));
        assertEquals(4001, ex.getCode());
        verify(messageService, never()).sendMessage(any(), any(), any(), any(), any(), any());
    }

    @Test
    @DisplayName("审核通过且动物待领养时正常流转并发送通知")
    void review_approveWhenAvailable_shouldSucceed() {
        AdoptionApply apply = pendingApply(1L, 100L, 200L);
        when(mapper.selectById(1L)).thenReturn(apply);
        when(animalService.markAdoptedIfPending(100L)).thenReturn(true);
        // 单元测试无 MyBatis 容器，LambdaUpdateWrapper 无 lambda 缓存；直接 stub 状态更新结果
        doReturn(true).when(service).update(any());

        assertDoesNotThrow(() -> service.review(1L, AdoptionApplyStatus.APPROVED, "ok"));
        verify(animalService).markAdoptedIfPending(100L);
        assertEquals(AdoptionApplyStatus.APPROVED, apply.getStatus());
        verify(messageService).sendMessage(eq(200L), any(), any(), eq("ADOPTION"), eq(1L), eq("ADOPTION_APPLY"));
    }

    @Test
    @DisplayName("仅审核通过的申请可签署协议")
    void signAgreement_notApproved_shouldReject() {
        AdoptionApply apply = pendingApply(1L, 100L, 200L);
        when(mapper.selectById(1L)).thenReturn(apply);
        BusinessException ex = assertThrows(BusinessException.class,
                () -> service.signAgreement(1L));
        assertEquals(4001, ex.getCode());
    }

    @Test
    @DisplayName("非申请人撤回他人申请被 403 拦截（归属校验）")
    void cancelApply_withoutOwner_shouldRejectForbidden() {
        // 无安全上下文（userId=null），必然不等于申请人
        AdoptionApply apply = pendingApply(1L, 100L, 200L);
        apply.setStatus(AdoptionApplyStatus.AGREED);
        when(mapper.selectById(1L)).thenReturn(apply);
        BusinessException ex = assertThrows(BusinessException.class,
                () -> service.cancelApply(1L));
        assertEquals(403, ex.getCode());
    }

    @Test
    @DisplayName("仅待审核的申请可撤回（本人操作时非待审核被拒）")
    void cancelApply_notPending_shouldReject() {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(200L, null, List.of(() -> "ROLE_USER")));
        AdoptionApply apply = pendingApply(1L, 100L, 200L);
        apply.setStatus(AdoptionApplyStatus.AGREED);
        when(mapper.selectById(1L)).thenReturn(apply);
        BusinessException ex = assertThrows(BusinessException.class,
                () -> service.cancelApply(1L));
        assertEquals(4001, ex.getCode());
    }
}
