package com.example.agentpoc.gatekeeper;

import com.example.agentpoc.config.GatekeeperProperties;
import com.example.agentpoc.testing.model.TestExecutionSummary;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class GateRuleEngineService {

    private static final Pattern COVERAGE_PERCENT_PATTERN = Pattern.compile("(\\d+(?:\\.\\d+)?)\\s*%");

    private final GatekeeperProperties properties;

    public GateRuleEngineService(GatekeeperProperties properties) {
        this.properties = properties;
    }

    public GateDecision evaluate(GateEvaluationInput input) {
        GateDecision decision = new GateDecision();
        if (!properties.isEnabled()) {
            decision.setStatus(GateDecisionStatus.GO);
            decision.setSummary("gatekeeper disabled");
            return decision;
        }

        boolean blocked = false;
        String qa = input.getQaOutput() == null ? "" : input.getQaOutput();
        String qaLower = qa.toLowerCase(Locale.ROOT);
        TestExecutionSummary summary = input.getTestExecutionSummary();

        for (GateRuleConfig rule : properties.getRules()) {
            if (!rule.isEnabled() || rule.getType() == null) {
                continue;
            }

            boolean hit = false;
            switch (rule.getType()) {
                case QA_MUST_EXIST:
                    hit = qa.isBlank();
                    break;
                case QA_NO_FAILURE_KEYWORDS:
                case QA_NO_HIGH_RISK_KEYWORDS:
                    hit = containsAnyKeyword(qaLower, rule.getKeywords());
                    break;
                case MIN_TEST_COVERAGE:
                    hit = violatesMinCoverage(qa, summary, rule.getThreshold());
                    break;
                case CONTRACT_MUST_PASS:
                    hit = summary == null || !summary.isContractPassed();
                    break;
                case REGRESSION_MUST_PASS:
                    hit = summary == null || !summary.isRegressionPassed();
                    break;
                default:
                    break;
            }

            if (hit) {
                decision.getHitRules().add(rule.getId() == null ? rule.getType().name() : rule.getId());
                if (rule.getSuggestion() != null && !rule.getSuggestion().isBlank()) {
                    decision.getSuggestions().add(rule.getSuggestion());
                }
                if (rule.isBlocking()) {
                    blocked = true;
                }
            }
        }

        decision.setStatus(blocked ? GateDecisionStatus.NO_GO : GateDecisionStatus.GO);
        if (blocked) {
            decision.setSummary("Blocked by rules: " + String.join(",", decision.getHitRules()));
        } else {
            decision.setSummary("All gate rules passed");
        }
        return decision;
    }

    private boolean containsAnyKeyword(String qaLower, List<String> keywords) {
        if (keywords == null || keywords.isEmpty()) {
            return false;
        }
        for (String keyword : keywords) {
            if (keyword != null && !keyword.isBlank() && qaLower.contains(keyword.toLowerCase(Locale.ROOT))) {
                return true;
            }
        }
        return false;
    }

    private boolean violatesMinCoverage(String qa, TestExecutionSummary summary, Double threshold) {
        if (threshold == null) {
            return false;
        }
        if (summary != null) {
            return summary.getCoverage() < threshold;
        }
        Matcher matcher = COVERAGE_PERCENT_PATTERN.matcher(qa);
        if (!matcher.find()) {
            return true;
        }
        double coverage = Double.parseDouble(matcher.group(1));
        return coverage < threshold;
    }
}
