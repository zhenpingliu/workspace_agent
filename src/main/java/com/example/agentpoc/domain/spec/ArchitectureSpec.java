package com.example.agentpoc.domain.spec;

import com.example.agentpoc.domain.base.IdentifiedEntity;
import com.example.agentpoc.domain.spec.sub.AdrDecision;
import com.example.agentpoc.domain.spec.sub.InterfaceContract;
import com.example.agentpoc.domain.validation.DomainValidatable;
import com.example.agentpoc.domain.validation.ValidationResult;

import java.util.ArrayList;
import java.util.List;

public class ArchitectureSpec extends IdentifiedEntity implements DomainValidatable {

    private String architectureId;
    private String requirementId;
    private List<AdrDecision> adr = new ArrayList<>();
    private List<InterfaceContract> interfaces = new ArrayList<>();
    private List<String> dataModel = new ArrayList<>();

    public String getArchitectureId() {
        return architectureId;
    }

    public void setArchitectureId(String architectureId) {
        this.architectureId = architectureId;
    }

    public String getRequirementId() {
        return requirementId;
    }

    public void setRequirementId(String requirementId) {
        this.requirementId = requirementId;
    }

    public List<AdrDecision> getAdr() {
        return adr;
    }

    public void setAdr(List<AdrDecision> adr) {
        this.adr = adr;
    }

    public List<InterfaceContract> getInterfaces() {
        return interfaces;
    }

    public void setInterfaces(List<InterfaceContract> interfaces) {
        this.interfaces = interfaces;
    }

    public List<String> getDataModel() {
        return dataModel;
    }

    public void setDataModel(List<String> dataModel) {
        this.dataModel = dataModel;
    }

    @Override
    public ValidationResult validate() {
        if (architectureId == null || architectureId.isBlank()) {
            return ValidationResult.fail("ARCH_ID_EMPTY", "architectureId must not be blank", "architectureId");
        }
        if (requirementId == null || requirementId.isBlank()) {
            return ValidationResult.fail("ARCH_REQ_ID_EMPTY", "requirementId must not be blank", "requirementId");
        }
        if (dataModel == null || dataModel.isEmpty()) {
            return ValidationResult.fail("ARCH_DATA_MODEL_EMPTY", "dataModel must not be empty", "dataModel");
        }
        return ValidationResult.ok();
    }
}
