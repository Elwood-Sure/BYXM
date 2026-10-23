package com.strayanimal;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/**

 * 流浪动物救助领养平台后端启动类
 */
@EnableScheduling
@SpringBootApplication
public class StrayAnimalApplication {
    public static void main(String[] args) {
        SpringApplication.run(StrayAnimalApplication.class, args);
    }
}