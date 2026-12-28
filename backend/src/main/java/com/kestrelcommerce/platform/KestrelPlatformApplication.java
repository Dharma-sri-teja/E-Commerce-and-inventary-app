package com.kestrelcommerce.platform;

import com.kestrelcommerce.platform.config.AppProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@SpringBootApplication
@EnableConfigurationProperties(AppProperties.class)
public class KestrelPlatformApplication {

    public static void main(String[] args) {
        SpringApplication.run(KestrelPlatformApplication.class, args);
    }
}
