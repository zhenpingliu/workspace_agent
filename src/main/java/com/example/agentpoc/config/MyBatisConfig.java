package com.example.agentpoc.config;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;

@Configuration
@MapperScan("com.example.agentpoc.repository.mapper")
@ConditionalOnProperty(prefix = "workflow.persistence", name = "enabled", havingValue = "true")
public class MyBatisConfig {
}
