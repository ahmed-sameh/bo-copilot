package com.bo.copilot;

import com.bo.copilot.config.CopilotProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.cloud.openfeign.EnableFeignClients;

@SpringBootApplication
@EnableFeignClients
@EnableConfigurationProperties(CopilotProperties.class)
public class CopilotServiceApplication {
    public static void main(String[] args) {
        SpringApplication.run(CopilotServiceApplication.class, args);
    }
}
