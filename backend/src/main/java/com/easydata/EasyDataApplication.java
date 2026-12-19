package com.easydata;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Easy Data 医院数据中心平台后端启动类
 *
 * @author wzq
 * @date 2026-12-20
 */
@SpringBootApplication
@MapperScan("com.easydata.mapper")
@EnableScheduling
@EnableAsync
public class EasyDataApplication {

    public static void main(String[] args) {
        SpringApplication.run(EasyDataApplication.class, args);
    }
}
