package com.ops.troubleshooting;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;

@SpringBootApplication
@MapperScan("com.ops.troubleshooting.repository")
@EnableAsync
public class OpsTroubleshootingApplication {

    public static void main(String[] args) {
        SpringApplication.run(OpsTroubleshootingApplication.class, args);
    }
}
