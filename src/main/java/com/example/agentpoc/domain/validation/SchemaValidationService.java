package com.example.agentpoc.domain.validation;

import com.fasterxml.jackson.databind.JsonNode;
import com.networknt.schema.JsonSchema;
import com.networknt.schema.JsonSchemaFactory;
import com.networknt.schema.SpecVersion;
import com.networknt.schema.ValidationMessage;
import jakarta.annotation.PostConstruct;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.io.InputStream;
import java.util.EnumMap;
import java.util.Map;
import java.util.Set;

@Service
public class SchemaValidationService {

    private final Map<SchemaDocumentType, JsonSchema> schemaRegistry = new EnumMap<>(SchemaDocumentType.class);

    @PostConstruct
    public void init() {
        JsonSchemaFactory factory = JsonSchemaFactory.getInstance(SpecVersion.VersionFlag.V202012);
        for (SchemaDocumentType type : SchemaDocumentType.values()) {
            try (InputStream inputStream = new ClassPathResource(type.getClasspathLocation()).getInputStream()) {
                schemaRegistry.put(type, factory.getSchema(inputStream));
            } catch (IOException ex) {
                throw new IllegalStateException("Failed to load schema: " + type.getClasspathLocation(), ex);
            }
        }
    }

    public SchemaValidationResult validate(SchemaDocumentType type, JsonNode payload) {
        if (payload == null || payload.isNull()) {
            return SchemaValidationResult.fail("SCHEMA_PAYLOAD_EMPTY", "payload must not be null");
        }

        JsonSchema schema = schemaRegistry.get(type);
        if (schema == null) {
            return SchemaValidationResult.fail("SCHEMA_NOT_FOUND", "schema not found for type: " + type);
        }

        Set<ValidationMessage> errors = schema.validate(payload);
        if (errors.isEmpty()) {
            return SchemaValidationResult.ok();
        }

        String firstError = errors.iterator().next().getMessage();
        return SchemaValidationResult.fail("SCHEMA_VALIDATION_FAILED", firstError);
    }
}
