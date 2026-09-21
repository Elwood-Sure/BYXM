package com.strayanimal.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 资讯新增/编辑请求
 */
@Data
public class NewsSaveDTO {

    @NotBlank(message = "标题不能为空")
    private String title;

    /** 封面图片URL */
    private String coverUrl;

    /** 摘要 */
    private String summary;

    @NotBlank(message = "正文内容不能为空")
    private String content;

    /** 作者 */
    private String author;
}