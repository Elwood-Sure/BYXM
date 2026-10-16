package com.strayanimal.service.impl;

import com.strayanimal.common.constant.ErrorCode;

import com.alibaba.excel.EasyExcel;
import com.alibaba.excel.ExcelWriter;
import com.alibaba.excel.write.metadata.WriteSheet;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.strayanimal.dto.AnimalPageQuery;
import com.strayanimal.dto.NewsPageQuery;
import com.strayanimal.entity.*;
import com.strayanimal.exception.BusinessException;
import com.strayanimal.service.*;
import com.strayanimal.vo.excel.*;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class ExportServiceImpl implements ExportService {

    /** 单次导出最大条数上限，防止全表导出导致内存/带宽不可控 */
    private static final long MAX_EXPORT_LIMIT = 10000;

    /** 分批查询与流式写出的批次大小 */
    private static final long EXPORT_BATCH_SIZE = 2000;

    private final AnimalService animalService;
    private final UserService userService;
    private final AdoptionApplyService adoptionApplyService;
    private final RescueReportService rescueReportService;
    private final OperationLogService operationLogService;
    private final LoginLogService loginLogService;
    private final NewsService newsService;

    @Override
    public void exportAnimals(HttpServletResponse response, AnimalPageQuery query,
                              LocalDateTime startTime, LocalDateTime endTime) {
        LambdaQueryWrapper<Animal> wrapper = new LambdaQueryWrapper<Animal>()
                .eq(StringUtils.hasText(query.getStatus()), Animal::getStatus, query.getStatus())
                .eq(StringUtils.hasText(query.getSpecies()), Animal::getSpecies, query.getSpecies())
                .like(StringUtils.hasText(query.getKeyword()), Animal::getName, query.getKeyword())
                .ge(startTime != null, Animal::getCreateTime, startTime)
                .le(endTime != null, Animal::getCreateTime, endTime)
                .orderByDesc(Animal::getCreateTime);
        writeExcelStream(response, "动物数据", "动物列表", AnimalExcelVO.class, wrapper,
                animal -> {
                    AnimalExcelVO vo = new AnimalExcelVO();
                    BeanUtils.copyProperties(animal, vo);
                    // 绝育字段映射：sterilized -> neutered
                    vo.setNeutered(animal.getSterilized());
                    return vo;
                },
                pageIndex -> animalService.page(newExportPage(pageIndex), wrapper));
    }

    @Override
    public void exportUsers(HttpServletResponse response, String keyword,
                            LocalDateTime startTime, LocalDateTime endTime) {
        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<User>()
                .ge(startTime != null, User::getCreateTime, startTime)
                .le(endTime != null, User::getCreateTime, endTime)
                .orderByDesc(User::getCreateTime);
        if (StringUtils.hasText(keyword)) {
            wrapper.and(w -> w.like(User::getUsername, keyword)
                    .or()
                    .like(User::getPhone, keyword));
        }
        writeExcelStream(response, "用户数据", "用户列表", UserExcelVO.class, wrapper,
                user -> {
                    UserExcelVO vo = new UserExcelVO();
                    BeanUtils.copyProperties(user, vo);
                    return vo;
                },
                pageIndex -> userService.page(newExportPage(pageIndex), wrapper));
    }

    @Override
    public void exportAdoptions(HttpServletResponse response, String status,
                                LocalDateTime startTime, LocalDateTime endTime) {
        LambdaQueryWrapper<AdoptionApply> wrapper = new LambdaQueryWrapper<AdoptionApply>()
                .eq(status != null && !status.isEmpty(), AdoptionApply::getStatus, status)
                .ge(startTime != null, AdoptionApply::getCreateTime, startTime)
                .le(endTime != null, AdoptionApply::getCreateTime, endTime)
                .orderByDesc(AdoptionApply::getCreateTime);
        // 先取第一批用于联查动物名称（名称映射为批量预取，避免逐行联查）
        Page<AdoptionApply> firstPage = adoptionApplyService.page(new Page<>(1, EXPORT_BATCH_SIZE), wrapper);
        List<Long> animalIds = firstPage.getRecords().stream()
                .map(AdoptionApply::getAnimalId)
                .distinct()
                .collect(Collectors.toList());
        Map<Long, String> animalNameMap = animalIds.isEmpty() ? Map.of()
                : animalService.listByIds(animalIds).stream()
                        .collect(Collectors.toMap(Animal::getId, Animal::getName));

        writeExcelStream(response, "领养申请数据", "领养申请列表", AdoptionExcelVO.class, wrapper,
                apply -> {
                    AdoptionExcelVO vo = new AdoptionExcelVO();
                    BeanUtils.copyProperties(apply, vo);
                    vo.setAnimalName(animalNameMap.getOrDefault(apply.getAnimalId(), ""));
                    return vo;
                },
                pageIndex -> {
                    if (pageIndex == 1) {
                        return firstPage;
                    }
                    return adoptionApplyService.page(newExportPage(pageIndex), wrapper);
                });
    }

    @Override
    public void exportRescues(HttpServletResponse response, String status,
                              LocalDateTime startTime, LocalDateTime endTime) {
        LambdaQueryWrapper<RescueReport> wrapper = new LambdaQueryWrapper<RescueReport>()
                .eq(status != null && !status.isEmpty(), RescueReport::getStatus, status)
                .ge(startTime != null, RescueReport::getCreateTime, startTime)
                .le(endTime != null, RescueReport::getCreateTime, endTime)
                .orderByDesc(RescueReport::getCreateTime);
        Page<RescueReport> firstPage = rescueReportService.page(new Page<>(1, EXPORT_BATCH_SIZE), wrapper);
        List<Long> userIds = firstPage.getRecords().stream()
                .flatMap(r -> java.util.stream.Stream.of(r.getUserId(), r.getHandlerId()))
                .filter(id -> id != null)
                .distinct()
                .collect(Collectors.toList());
        Map<Long, String> userNameMap = userIds.isEmpty() ? Map.of()
                : userService.listByIds(userIds).stream()
                        .collect(Collectors.toMap(User::getId, User::getUsername));

        writeExcelStream(response, "救助上报数据", "救助上报列表", RescueExcelVO.class, wrapper,
                report -> {
                    RescueExcelVO vo = new RescueExcelVO();
                    BeanUtils.copyProperties(report, vo);
                    vo.setUserName(userNameMap.getOrDefault(report.getUserId(), ""));
                    vo.setHandlerName(report.getHandlerId() != null
                            ? userNameMap.getOrDefault(report.getHandlerId(), "")
                            : "");
                    return vo;
                },
                pageIndex -> {
                    if (pageIndex == 1) {
                        return firstPage;
                    }
                    return rescueReportService.page(newExportPage(pageIndex), wrapper);
                });
    }

    @Override
    public void exportOperationLogs(HttpServletResponse response, String username, String action,
                                    LocalDateTime startTime, LocalDateTime endTime) {
        LambdaQueryWrapper<OperationLog> wrapper = new LambdaQueryWrapper<OperationLog>()
                .like(StringUtils.hasText(username), OperationLog::getUsername, username)
                .eq(StringUtils.hasText(action), OperationLog::getAction, action)
                .ge(startTime != null, OperationLog::getCreateTime, startTime)
                .le(endTime != null, OperationLog::getCreateTime, endTime)
                .orderByDesc(OperationLog::getCreateTime);
        writeExcelStream(response, "操作日志", "操作日志列表", OperationLogExcelVO.class, wrapper,
                logItem -> {
                    OperationLogExcelVO vo = new OperationLogExcelVO();
                    BeanUtils.copyProperties(logItem, vo);
                    return vo;
                },
                pageIndex -> operationLogService.page(newExportPage(pageIndex), wrapper));
    }

    @Override
    public void exportLoginLogs(HttpServletResponse response, String username, String status,
                                LocalDateTime startTime, LocalDateTime endTime) {
        LambdaQueryWrapper<LoginLog> wrapper = new LambdaQueryWrapper<LoginLog>()
                .like(StringUtils.hasText(username), LoginLog::getUsername, username)
                .eq(StringUtils.hasText(status), LoginLog::getStatus, status)
                .ge(startTime != null, LoginLog::getCreateTime, startTime)
                .le(endTime != null, LoginLog::getCreateTime, endTime)
                .orderByDesc(LoginLog::getCreateTime);
        writeExcelStream(response, "登录日志", "登录日志列表", LoginLogExcelVO.class, wrapper,
                logItem -> {
                    LoginLogExcelVO vo = new LoginLogExcelVO();
                    BeanUtils.copyProperties(logItem, vo);
                    return vo;
                },
                pageIndex -> loginLogService.page(newExportPage(pageIndex), wrapper));
    }

    @Override
    public void exportNews(HttpServletResponse response, NewsPageQuery query,
                           LocalDateTime startTime, LocalDateTime endTime) {
        LambdaQueryWrapper<News> wrapper = new LambdaQueryWrapper<News>()
                .eq(StringUtils.hasText(query.getStatus()), News::getStatus, query.getStatus())
                .like(StringUtils.hasText(query.getKeyword()), News::getTitle, query.getKeyword())
                .ge(startTime != null, News::getCreateTime, startTime)
                .le(endTime != null, News::getCreateTime, endTime)
                .orderByDesc(News::getCreateTime);
        writeExcelStream(response, "资讯列表", "资讯数据", NewsExcelVO.class, wrapper,
                news -> {
                    NewsExcelVO vo = new NewsExcelVO();
                    BeanUtils.copyProperties(news, vo);
                    return vo;
                },
                pageIndex -> newsService.page(newExportPage(pageIndex), wrapper));
    }

    /**
     * 通用流式写出 Excel：分批查询 + 分批转换 + 分批写出，并施加条数上限。
     *
     * @param response     HttpServletResponse
     * @param fileName     文件名（不含扩展名）
     * @param sheetName    Sheet 名称
     * @param headClass    Excel 表头类
     * @param wrapper      查询条件（仅用于记录，实际分页查询由 pageFetcher 完成）
     * @param converter    实体 -> Excel VO 转换函数
     * @param pageFetcher  分页查询函数（入参为页码，从 1 开始）
     */
    private <T, V> void writeExcelStream(HttpServletResponse response, String fileName, String sheetName,
                                         Class<V> headClass, LambdaQueryWrapper<T> wrapper,
                                         Function<T, V> converter,
                                         Function<Long, Page<T>> pageFetcher) {
        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        response.setCharacterEncoding("utf-8");
        String encodedFileName = URLEncoder.encode(fileName, StandardCharsets.UTF_8).replaceAll("\\+", "%20");
        response.setHeader("Content-Disposition", "attachment; filename=" + encodedFileName + ".xlsx");

        long total = 0;
        boolean truncated = false;
        try (ExcelWriter excelWriter = EasyExcel.write(response.getOutputStream(), headClass).build()) {
            WriteSheet writeSheet = EasyExcel.writerSheet(sheetName).build();
            long pageIndex = 1;
            while (true) {
                Page<T> pageResult = pageFetcher.apply(pageIndex);
                List<T> records = pageResult.getRecords();
                if (records == null || records.isEmpty()) {
                    break;
                }
                List<V> dataList = records.stream().map(converter).collect(Collectors.toList());
                excelWriter.write(dataList, writeSheet);
                total += dataList.size();
                if (records.size() < EXPORT_BATCH_SIZE) {
                    break;
                }
                if (total >= MAX_EXPORT_LIMIT) {
                    truncated = true;
                    break;
                }
                pageIndex++;
            }
            if (truncated) {
                log.warn("Excel 导出达到条数上限 {}，已截断: fileName={}", MAX_EXPORT_LIMIT, fileName);
            }
            log.info("Excel 导出成功: fileName={}, 数据量={}{}", fileName, total, truncated ? "（已达上限截断）" : "");
        } catch (IOException e) {
            log.error("Excel 导出失败: {}", e.getMessage(), e);
            throw new BusinessException(ErrorCode.SERVER_ERROR, "Excel 导出失败");
        }
    }

    /** 导出批次分页：覆盖全局 maxLimit(500)，保持 EXPORT_BATCH_SIZE */
    private <T> Page<T> newExportPage(long pageIndex) {
        Page<T> p = new Page<>(pageIndex, EXPORT_BATCH_SIZE);
        p.setMaxLimit(EXPORT_BATCH_SIZE);
        return p;
    }
}
