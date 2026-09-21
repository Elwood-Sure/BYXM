package com.strayanimal.common;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 操作日志注解
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface LogOperation {

    /** 操作类型，如：审核领养、删除动物、禁启用用户、处理救助、发布资讯 */
    String action();

    /** 操作目标类型，如：adoption、animal、user、rescue */
    String targetType();
}