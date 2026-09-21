package com.strayanimal.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 图形验证码返回对象
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class CaptchaVO {

    /**
     * 验证码唯一标识
     */
    private String uuid;

    /**
     * 验证码图片 Base64 编码
     */
    private String imageBase64;
}
