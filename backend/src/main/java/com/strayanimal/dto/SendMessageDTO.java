package com.strayanimal.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;

@Data
public class SendMessageDTO {
    @NotBlank(message = "标题不能为空")
    @Size(max = 100)
    private String title;

    @NotBlank(message = "内容不能为空")
    @Size(max = 2000)
    private String content;

    /** 定向用户 id 列表；与 all 二选一 */
    private List<Long> userIds;

    /** true 表示全量推送 */
    private Boolean all;
}
