package com.strayanimal.controller.admin;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.strayanimal.annotation.RequireRole;
import com.strayanimal.common.LogOperation;
import com.strayanimal.common.PageResult;
import com.strayanimal.common.Result;
import com.strayanimal.dto.AnimalPageQuery;
import com.strayanimal.dto.AnimalSaveDTO;
import com.strayanimal.dto.BatchOperationDTO;
import com.strayanimal.dto.StatusUpdateDTO;
import com.strayanimal.entity.Animal;
import com.strayanimal.service.AnimalService;
import com.strayanimal.service.ExportService;
import com.strayanimal.service.FileService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@Tag(name = "动物管理（管理端）")
@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
@RequireRole({"ADMIN", "SUPER_ADMIN"})
public class AdminAnimalController {

    private final AnimalService animalService;
    private final FileService fileService;
    private final ExportService exportService;

    @Operation(summary = "管理端动物列表")
    @GetMapping("/animals")
    public Result<PageResult<Animal>> list(@Valid AnimalPageQuery query) {
        Page<Animal> page = animalService.queryPage(query);
        return Result.ok(PageResult.of(page));
    }

    @Operation(summary = "动物详情")
    @GetMapping("/animals/{id}")
    public Result<Animal> detail(@PathVariable Long id) {
        Animal animal = animalService.getById(id);
        if (animal == null) {
            throw new com.strayanimal.exception.BusinessException(
                    com.strayanimal.common.constant.ErrorCode.NOT_FOUND, "动物不存在");
        }
        return Result.ok(animal);
    }

    @Operation(summary = "新增动物")
    @PostMapping("/animals")
    @LogOperation(action = "新增动物", targetType = "animal")
    public Result<Animal> create(@Valid @RequestBody AnimalSaveDTO dto) {
        return Result.ok(animalService.saveAnimal(dto));
    }

    @Operation(summary = "编辑动物")
    @PutMapping("/animals/{id}")
    @LogOperation(action = "编辑动物", targetType = "animal")
    public Result<Animal> update(@PathVariable Long id, @Valid @RequestBody AnimalSaveDTO dto) {
        return Result.ok(animalService.updateAnimal(id, dto));
    }

    @Operation(summary = "删除动物（逻辑删除）")
    @DeleteMapping("/animals/{id}")
    @LogOperation(action = "删除动物", targetType = "animal")
    public Result<Void> delete(@PathVariable Long id) {
        animalService.removeAnimal(id);
        return Result.ok("动物删除成功", null);
    }

    @Operation(summary = "变更动物状态")
    @PatchMapping("/animals/{id}/status")
    @LogOperation(action = "变更动物状态", targetType = "animal")
    public Result<Void> updateStatus(@PathVariable Long id, @Valid @RequestBody StatusUpdateDTO dto) {
        animalService.updateStatus(id, dto.getStatus());
        return Result.ok("动物状态更新成功", null);
    }

    @Operation(summary = "批量删除动物")
    @PostMapping("/animals/batch/remove")
    @LogOperation(action = "批量删除动物", targetType = "animal")
    public Result<Void> batchRemove(@Valid @RequestBody BatchOperationDTO dto) {
        animalService.batchRemove(dto.getIds());
        return Result.ok();
    }

    @Operation(summary = "批量更新动物状态")
    @PostMapping("/animals/batch/status")
    @LogOperation(action = "批量更新动物状态", targetType = "animal")
    public Result<Void> batchUpdateStatus(@Valid @RequestBody BatchOperationDTO dto) {
        animalService.batchUpdateStatus(dto.getIds(), dto.getStatus());
        return Result.ok();
    }

    @Operation(summary = "导出动物Excel")
    @GetMapping("/animals/export")
    public void exportAnimals(AnimalPageQuery query,
                              @RequestParam(required = false) java.time.LocalDateTime startTime,
                              @RequestParam(required = false) java.time.LocalDateTime endTime,
                              HttpServletResponse response) {
        exportService.exportAnimals(response, query, startTime, endTime);
    }

    @Operation(summary = "图片上传")
    @PostMapping("/file/upload")
    public Result<String> upload(@RequestParam("file") MultipartFile file) {
        String url = fileService.upload(file);
        return Result.ok(url);
    }
}
