package com.strayanimal.controller.admin;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.strayanimal.annotation.RequireRole;
import com.strayanimal.common.PageResult;
import com.strayanimal.common.Result;
import com.strayanimal.entity.Animal;
import com.strayanimal.entity.AnimalHealthRecord;
import com.strayanimal.exception.BusinessException;
import com.strayanimal.common.constant.ErrorCode;
import com.strayanimal.mapper.AnimalHealthRecordMapper;
import com.strayanimal.mapper.AnimalMapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 动物健康档案与检疫（管理端）
 */
@Tag(name = "动物健康/检疫（管理端）")
@RestController
@RequestMapping("/api/admin/animal-health")
@RequiredArgsConstructor
@RequireRole({"ADMIN", "SUPER_ADMIN"})
public class AdminAnimalHealthController {

    private final AnimalHealthRecordMapper healthMapper;
    private final AnimalMapper animalMapper;

    @Operation(summary = "健康档案分页")
    @GetMapping
    public Result<PageResult<AnimalHealthRecord>> page(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) Long animalId,
            @RequestParam(required = false) String recordType) {
        Page<AnimalHealthRecord> p = healthMapper.selectPage(new Page<>(page, size),
                new LambdaQueryWrapper<AnimalHealthRecord>()
                        .eq(animalId != null, AnimalHealthRecord::getAnimalId, animalId)
                        .eq(recordType != null && !recordType.isBlank(), AnimalHealthRecord::getRecordType, recordType)
                        .orderByDesc(AnimalHealthRecord::getRecordTime)
                        .orderByDesc(AnimalHealthRecord::getId));
        return Result.ok(PageResult.of(p));
    }

    @Operation(summary = "某动物健康档案")
    @GetMapping("/animal/{animalId}")
    public Result<List<AnimalHealthRecord>> byAnimal(@PathVariable Long animalId) {
        return Result.ok(healthMapper.selectList(new LambdaQueryWrapper<AnimalHealthRecord>()
                .eq(AnimalHealthRecord::getAnimalId, animalId)
                .orderByDesc(AnimalHealthRecord::getRecordTime)));
    }

    @Operation(summary = "新增健康/检疫记录")
    @PostMapping
    public Result<AnimalHealthRecord> create(@RequestBody AnimalHealthRecord rec) {
        Animal animal = animalMapper.selectById(rec.getAnimalId());
        if (animal == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "动物不存在");
        }
        if (rec.getRecordTime() == null) {
            rec.setRecordTime(LocalDateTime.now());
        }
        healthMapper.insert(rec);
        return Result.ok(rec);
    }

    @Operation(summary = "更新记录")
    @PutMapping("/{id}")
    public Result<Void> update(@PathVariable Long id, @RequestBody AnimalHealthRecord rec) {
        rec.setId(id);
        healthMapper.updateById(rec);
        return Result.ok();
    }

    @Operation(summary = "删除记录")
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        healthMapper.deleteById(id);
        return Result.ok();
    }

    @Operation(summary = "登记检疫结果")
    @PostMapping("/quarantine")
    public Result<Void> quarantine(@RequestBody java.util.Map<String, String> body) {
        Long animalId = Long.valueOf(body.get("animalId"));
        String status = body.get("quarantineStatus");
        Animal animal = animalMapper.selectById(animalId);
        if (animal == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "动物不存在");
        }
        animal.setQuarantineStatus(status);
        animal.setQuarantineCertNo(body.get("quarantineCertNo"));
        animal.setQuarantineNote(body.get("quarantineNote"));
        animal.setQuarantineTime(LocalDateTime.now());
        animalMapper.updateById(animal);

        AnimalHealthRecord rec = new AnimalHealthRecord();
        rec.setAnimalId(animalId);
        rec.setRecordType("检疫");
        rec.setResult(status);
        rec.setRecordTime(LocalDateTime.now());
        rec.setNote(body.getOrDefault("quarantineNote", ""));
        rec.setOperator(body.getOrDefault("operator", "管理员"));
        healthMapper.insert(rec);
        return Result.ok();
    }
}
