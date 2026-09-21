package com.strayanimal.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 添加收藏请求
 */
@Data
public class FavoriteAddDTO {

    @NotNull(message = "动物ID不能为空")
    private Long animalId;
}
