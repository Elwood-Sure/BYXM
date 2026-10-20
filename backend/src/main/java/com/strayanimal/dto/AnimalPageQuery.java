package com.strayanimal.dto;

import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 动物分页查询请求
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class AnimalPageQuery extends PageQuery {

    /** 动物状态：待领养 / 已领养 */
    private String status;

    /** 物种：猫 / 狗 / 其他 */
    private String species;

    /** 关键词搜索（名称模糊匹配） */
    private String keyword;

    private String urgency;
}