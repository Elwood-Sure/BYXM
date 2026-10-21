package com.strayanimal.dto;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 我的收藏响应（收藏 + 动物信息组装）
 */
@Data
public class FavoriteVO {

    private Long favoriteId;

    private Long animalId;

    private String name;

    private String species;

    private String breed;

    private String age;

    private String gender;

    private String healthStatus;

    /** 封面图（动物第一张图） */
    private String coverUrl;

    private String status;

    private LocalDateTime createTime;
}
