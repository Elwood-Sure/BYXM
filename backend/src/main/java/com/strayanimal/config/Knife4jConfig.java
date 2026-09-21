package com.strayanimal.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Knife4j API 文档配置
 */
@Configuration
public class Knife4jConfig {

    @Bean
    public OpenAPI customOpenAPI() {
        return new OpenAPI()
            .info(new Info()
                .title("流浪动物救助领养平台 API")
                .version("1.0.0")
                .description("SpringBoot 3.x + Vue 3 流浪动物救助领养平台接口文档")
                .contact(new Contact()
                    .name("救助站开发团队")
                    .email("admin@strayanimal.com")));
    }
}