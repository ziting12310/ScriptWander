package com.scriptwander;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * ScriptWander 后端启动类
 */
@SpringBootApplication
@MapperScan("com.scriptwander.mapper")
public class ScriptWanderApplication {

    public static void main(String[] args) {
        SpringApplication.run(ScriptWanderApplication.class, args);
    }
}
