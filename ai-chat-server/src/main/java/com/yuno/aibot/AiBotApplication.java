package com.yuno.aibot;

import com.yuno.aichat.llm.DeepSeekProperties;
import com.yuno.aichat.config.FileWorkspaceProperties;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication(scanBasePackages = "com.yuno.aichat")
@EnableScheduling
@EnableConfigurationProperties({DeepSeekProperties.class, FileWorkspaceProperties.class})
@MapperScan("com.yuno.aichat.mapper")
public class AiBotApplication {

    public static void main(String[] args) {
        SpringApplication.run(AiBotApplication.class, args);
    }
}
