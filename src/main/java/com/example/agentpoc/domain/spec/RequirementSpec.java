package com.example.agentpoc.domain.spec;

import com.example.agentpoc.domain.base.IdentifiedEntity;
import com.example.agentpoc.domain.enums.RiskLevel;
import com.example.agentpoc.domain.spec.sub.NfrSpec;
import com.example.agentpoc.domain.validation.DomainValidatable;
import com.example.agentpoc.domain.validation.ValidationResult;

import java.util.ArrayList;
import java.util.List;

public class RequirementSpec extends IdentifiedEntity implements DomainValidatable {

    private String title;
    private String businessGoal;
    private List<String> scope = new ArrayList<>();
    private List<String> outOfScope = new ArrayList<>();
    private NfrSpec nfr;
    private List<String> acceptanceCriteria = new ArrayList<>();
    private RiskLevel priority;

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getBusinessGoal() {
        return businessGoal;
    }

    public void setBusinessGoal(String businessGoal) {
        this.businessGoal = businessGoal;
    }

    public List<String> getScope() {
        return scope;
    }

    public void setScope(List<String> scope) {
        this.scope = scope;
    }

    public List<String> getOutOfScope() {
        return outOfScope;
    }

    public void setOutOfScope(List<String> outOfScope) {
        this.outOfScope = outOfScope;
    }

    public NfrSpec getNfr() {
        return nfr;
    }

    public void setNfr(NfrSpec nfr) {
        this.nfr = nfr;
    }

    public List<String> getAcceptanceCriteria() {
        return acceptanceCriteria;
    }

    public void setAcceptanceCriteria(List<String> acceptanceCriteria) {
        this.acceptanceCriteria = acceptanceCriteria;
    }

    public RiskLevel getPriority() {
        return priority;
    }

    public void setPriority(RiskLevel priority) {
        this.priority = priority;
    }

    @Override
    public ValidationResult validate() {
        if (title == null || title.isBlank()) {
            return ValidationResult.fail("REQ_TITLE_EMPTY", "title must not be blank", "title");
        }
        if (businessGoal == null || businessGoal.isBlank()) {
            return ValidationResult.fail("REQ_GOAL_EMPTY", "businessGoal must not be blank", "businessGoal");
        }
        if (priority == null) {
            return ValidationResult.fail("REQ_PRIORITY_EMPTY", "priority must not be null", "priority");
        }
        return ValidationResult.ok();
    }
}
