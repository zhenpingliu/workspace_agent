package com.example.agentpoc.channel;

import com.example.agentpoc.agent.AgentExecutionContext;
import com.example.agentpoc.agent.AgentRole;
import com.example.agentpoc.config.ChannelProperties;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

@Component
@Primary
public class RoutingAgentChannel implements AgentChannel {

    private final ChannelProperties channelProperties;
    private final InMemoryChannelAdapter inMemoryChannelAdapter;
    private final HttpChannelAdapter httpChannelAdapter;

    public RoutingAgentChannel(ChannelProperties channelProperties,
                               InMemoryChannelAdapter inMemoryChannelAdapter,
                               HttpChannelAdapter httpChannelAdapter) {
        this.channelProperties = channelProperties;
        this.inMemoryChannelAdapter = inMemoryChannelAdapter;
        this.httpChannelAdapter = httpChannelAdapter;
    }

    @Override
    public String execute(AgentRole role, AgentExecutionContext context) {
        if (channelProperties.getType() == ChannelProperties.Type.HTTP) {
            return httpChannelAdapter.execute(role, context);
        }
        return inMemoryChannelAdapter.execute(role, context);
    }
}
