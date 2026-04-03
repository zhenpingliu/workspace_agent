package com.example.agentpoc;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

import com.example.agentpoc.config.ChannelProperties;
import com.example.agentpoc.config.CodingAgentProperties;
import com.example.agentpoc.config.GatekeeperProperties;
import com.example.agentpoc.config.LlmProperties;
import com.example.agentpoc.config.WorkflowAsyncProperties;
import com.example.agentpoc.config.WorkflowPersistenceProperties;
import com.example.agentpoc.config.WorkflowProperties;

@SpringBootApplication
@EnableConfigurationProperties({
    LlmProperties.class,
    WorkflowProperties.class,
    GatekeeperProperties.class,
    ChannelProperties.class,
    CodingAgentProperties.class,
    WorkflowPersistenceProperties.class,
    WorkflowAsyncProperties.class
})
public class AgentPocApplication {

    public static void main(String[] args) {
        SpringApplication.run(AgentPocApplication.class, args);
    }
}