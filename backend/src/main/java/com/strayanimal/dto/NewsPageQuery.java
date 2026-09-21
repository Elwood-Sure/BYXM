package com.strayanimal.dto;

import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 资讯分页查询请求
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class NewsPageQuery extends PageQuery {

    /** 状态：发布 / 下架 */
    private String status;

    /** 关键词搜索（标题模糊匹配） */
    private String keyword;
}