package com.example.agentpoc.config;

import com.example.agentpoc.gatekeeper.GateRuleConfig;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.ArrayList;
import java.util.List;

@ConfigurationProperties(prefix = "gatekeeper")
public class GatekeeperProperties {

    private boolean enabled = true;
    private boolean auditEnabled = true;
    private List<GateRuleConfig> rules = new ArrayList<>();

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public boolean isAuditEnabled() {
        return auditEnabled;
    }

    public void setAuditEnabled(boolean auditEnabled) {
        this.auditEnabled = auditEnabled;
    }

    public List<GateRuleConfig> getRules() {
        return rules;
    }

    public void setRules(List<GateRuleConfig> rules) {
        this.rules = rules;
    }
}
