package com.example.agentpoc.domain.base;

public abstract class IdentifiedEntity implements Traceable, VersionedSpec {

    private String id;
    private TraceContext traceContext;
    private StageMetadata metadata;
    private String schemaVersion;

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    @Override
    public TraceContext getTraceContext() {
        return traceContext;
    }

    public void setTraceContext(TraceContext traceContext) {
        this.traceContext = traceContext;
    }

    public StageMetadata getMetadata() {
        return metadata;
    }

    public void setMetadata(StageMetadata metadata) {
        this.metadata = metadata;
    }

    @Override
    public String getSchemaVersion() {
        return schemaVersion;
    }

    public void setSchemaVersion(String schemaVersion) {
        this.schemaVersion = schemaVersion;
    }
}
