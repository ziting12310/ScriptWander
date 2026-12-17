package com.scriptwander;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.security.servlet.UserDetailsServiceAutoConfiguration;

/**
 * ScriptWander 后端启动类
 */
@SpringBootApplication(exclude = UserDetailsServiceAutoConfiguration.class)
@MapperScan("com.scriptwander.mapper")
public class ScriptWanderApplication {

    public static void main(String[] args) {
        SpringApplication.run(ScriptWanderApplication.class, args);
    }
}
