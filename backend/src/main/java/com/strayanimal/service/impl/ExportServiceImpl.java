package com.strayanimal.service.impl;

import com.alibaba.excel.EasyExcel;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.strayanimal.dto.AnimalPageQuery;
import com.strayanimal.dto.NewsPageQuery;
import com.strayanimal.entity.*;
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
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class ExportServiceImpl implements ExportService {

    private final AnimalService animalService;
    private final UserService userService;
    private final AdoptionApplyService adoptionApplyService;
    private final RescueReportService rescueReportService;
    private final OperationLogService operationLogService;
    private final LoginLogService loginLogService;
    private final NewsService newsService;

    @Override
    public void exportAnimals(HttpServletResponse response, AnimalPageQuery query) {
        // 查询全部数据（不分页）
        LambdaQueryWrapper<Animal> wrapper = new LambdaQueryWrapper<Animal>()
                .eq(StringUtils.hasText(query.getStatus()), Animal::getStatus, query.getStatus())
                .eq(StringUtils.hasText(query.getSpecies()), Animal::getSpecies, query.getSpecies())
                .like(StringUtils.hasText(query.getKeyword()), Animal::getName, query.getKeyword())
                .orderByDesc(Animal::getCreateTime);
        List<Animal> list = animalService.list(wrapper);

        // 转换为 Excel VO
        List<AnimalExcelVO> dataList = list.stream().map(animal -> {
            AnimalExcelVO vo = new AnimalExcelVO();
            BeanUtils.copyProperties(animal, vo);
            // 绝育字段映射：sterilized -> neutered
            vo.setNeutered(animal.getSterilized());
            return vo;
        }).collect(Collectors.toList());

        writeExcel(response, "动物数据", "动物列表", AnimalExcelVO.class, dataList);
    }

    @Override
    public void exportUsers(HttpServletResponse response, String keyword) {
        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<User>()
                .orderByDesc(User::getCreateTime);
        if (StringUtils.hasText(keyword)) {
            wrapper.and(w -> w.like(User::getUsername, keyword)
                    .or()
                    .like(User::getPhone, keyword));
        }
        List<User> list = userService.list(wrapper);

        List<UserExcelVO> dataList = list.stream().map(user -> {
            UserExcelVO vo = new UserExcelVO();
            BeanUtils.copyProperties(user, vo);
            return vo;
        }).collect(Collectors.toList());

        writeExcel(response, "用户数据", "用户列表", UserExcelVO.class, dataList);
    }

    @Override
    public void exportAdoptions(HttpServletResponse response, String status) {
        LambdaQueryWrapper<AdoptionApply> wrapper = new LambdaQueryWrapper<AdoptionApply>()
                .eq(status != null && !status.isEmpty(), AdoptionApply::getStatus, status)
                .orderByDesc(AdoptionApply::getCreateTime);
        List<AdoptionApply> list = adoptionApplyService.list(wrapper);

        // 联查动物名称
        List<Long> animalIds = list.stream()
                .map(AdoptionApply::getAnimalId)
                .distinct()
                .collect(Collectors.toList());
        Map<Long, String> animalNameMap = Map.of();
        if (!animalIds.isEmpty()) {
            animalNameMap = animalService.listByIds(animalIds).stream()
                    .collect(Collectors.toMap(Animal::getId, Animal::getName));
        }

        final Map<Long, String> finalAnimalNameMap = animalNameMap;
        List<AdoptionExcelVO> dataList = list.stream().map(apply -> {
            AdoptionExcelVO vo = new AdoptionExcelVO();
            BeanUtils.copyProperties(apply, vo);
            vo.setAnimalName(finalAnimalNameMap.getOrDefault(apply.getAnimalId(), ""));
            return vo;
        }).collect(Collectors.toList());

        writeExcel(response, "领养申请数据", "领养申请列表", AdoptionExcelVO.class, dataList);
    }

    @Override
    public void exportRescues(HttpServletResponse response, String status) {
        LambdaQueryWrapper<RescueReport> wrapper = new LambdaQueryWrapper<RescueReport>()
                .eq(status != null && !status.isEmpty(), RescueReport::getStatus, status)
                .orderByDesc(RescueReport::getCreateTime);
        List<RescueReport> list = rescueReportService.list(wrapper);

        // 联查上报人用户名和处理人用户名
        List<Long> userIds = list.stream()
                .flatMap(r -> java.util.stream.Stream.of(r.getUserId(), r.getHandlerId()))
                .filter(id -> id != null)
                .distinct()
                .collect(Collectors.toList());
        Map<Long, String> userNameMap = Map.of();
        if (!userIds.isEmpty()) {
            userNameMap = userService.listByIds(userIds).stream()
                    .collect(Collectors.toMap(User::getId, User::getUsername));
        }

        final Map<Long, String> finalUserNameMap = userNameMap;
        List<RescueExcelVO> dataList = list.stream().map(report -> {
            RescueExcelVO vo = new RescueExcelVO();
            BeanUtils.copyProperties(report, vo);
            vo.setUserName(finalUserNameMap.getOrDefault(report.getUserId(), ""));
            vo.setHandlerName(report.getHandlerId() != null
                    ? finalUserNameMap.getOrDefault(report.getHandlerId(), "")
                    : "");
            return vo;
        }).collect(Collectors.toList());

        writeExcel(response, "救助上报数据", "救助上报列表", RescueExcelVO.class, dataList);
    }

    @Override
    public void exportOperationLogs(HttpServletResponse response, String username, String action) {
        LambdaQueryWrapper<OperationLog> wrapper = new LambdaQueryWrapper<OperationLog>()
                .like(StringUtils.hasText(username), OperationLog::getUsername, username)
                .eq(StringUtils.hasText(action), OperationLog::getAction, action)
                .orderByDesc(OperationLog::getCreateTime);
        List<OperationLog> list = operationLogService.list(wrapper);

        List<OperationLogExcelVO> dataList = list.stream().map(log -> {
            OperationLogExcelVO vo = new OperationLogExcelVO();
            BeanUtils.copyProperties(log, vo);
            return vo;
        }).collect(Collectors.toList());

        writeExcel(response, "操作日志", "操作日志列表", OperationLogExcelVO.class, dataList);
    }

    @Override
    public void exportLoginLogs(HttpServletResponse response, String username, String status) {
        LambdaQueryWrapper<LoginLog> wrapper = new LambdaQueryWrapper<LoginLog>()
                .like(StringUtils.hasText(username), LoginLog::getUsername, username)
                .eq(StringUtils.hasText(status), LoginLog::getStatus, status)
                .orderByDesc(LoginLog::getCreateTime);
        List<LoginLog> list = loginLogService.list(wrapper);

        List<LoginLogExcelVO> dataList = list.stream().map(log -> {
            LoginLogExcelVO vo = new LoginLogExcelVO();
            BeanUtils.copyProperties(log, vo);
            return vo;
        }).collect(Collectors.toList());

        writeExcel(response, "登录日志", "登录日志列表", LoginLogExcelVO.class, dataList);
    }

    @Override
    public void exportNews(HttpServletResponse response, NewsPageQuery query) {
        LambdaQueryWrapper<News> wrapper = new LambdaQueryWrapper<News>()
                .eq(StringUtils.hasText(query.getStatus()), News::getStatus, query.getStatus())
                .like(StringUtils.hasText(query.getKeyword()), News::getTitle, query.getKeyword())
                .orderByDesc(News::getCreateTime);
        List<News> list = newsService.list(wrapper);

        List<NewsExcelVO> dataList = list.stream().map(news -> {
            NewsExcelVO vo = new NewsExcelVO();
            BeanUtils.copyProperties(news, vo);
            return vo;
        }).collect(Collectors.toList());

        writeExcel(response, "资讯列表", "资讯数据", NewsExcelVO.class, dataList);
    }

    /**
     * 通用写入 Excel 方法
     *
     * @param response   HttpServletResponse
     * @param fileName   文件名（不含扩展名）
     * @param sheetName  Sheet 名称
     * @param headClass  Excel 表头类
     * @param dataList   数据列表
     */
    private <T> void writeExcel(HttpServletResponse response, String fileName, String sheetName,
                                Class<T> headClass, List<T> dataList) {
        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        response.setCharacterEncoding("utf-8");
        String encodedFileName = URLEncoder.encode(fileName, StandardCharsets.UTF_8).replaceAll("\\+", "%20");
        response.setHeader("Content-Disposition", "attachment; filename=" + encodedFileName + ".xlsx");

        try {
            EasyExcel.write(response.getOutputStream(), headClass)
                    .sheet(sheetName)
                    .doWrite(dataList);
            log.info("Excel 导出成功: fileName={}, 数据量={}", fileName, dataList.size());
        } catch (IOException e) {
            log.error("Excel 导出失败: {}", e.getMessage(), e);
            throw new RuntimeException("Excel 导出失败", e);
        }
    }
}
