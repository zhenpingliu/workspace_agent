package com.example.agentpoc.domain.validation;

public enum SchemaDocumentType {
    REQUIREMENT_SPEC("schemas/requirement-spec.schema.json"),
    TASK_PLAN("schemas/task-plan.schema.json"),
    ARCHITECTURE_SPEC("schemas/architecture-spec.schema.json"),
    CODE_CHANGE_SET("schemas/code-change-set.schema.json"),
    TEST_REPORT("schemas/test-report.schema.json"),
    DEPLOYMENT_RECORD("schemas/deployment-record.schema.json"),
    TEST_PLAN("schemas/test-plan.schema.json");

    private final String classpathLocation;

    SchemaDocumentType(String classpathLocation) {
        this.classpathLocation = classpathLocation;
    }

    public String getClasspathLocation() {
        return classpathLocation;
    }
}
