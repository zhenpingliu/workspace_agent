package com.example.agentpoc.domain.validation;

public class SchemaValidationResult {

    private final boolean valid;
    private final String errorCode;
    private final String message;

    private SchemaValidationResult(boolean valid, String errorCode, String message) {
        this.valid = valid;
        this.errorCode = errorCode;
        this.message = message;
    }

    public static SchemaValidationResult ok() {
        return new SchemaValidationResult(true, null, null);
    }

    public static SchemaValidationResult fail(String errorCode, String message) {
        return new SchemaValidationResult(false, errorCode, message);
    }

    public boolean isValid() {
        return valid;
    }

    public String getErrorCode() {
        return errorCode;
    }

    public String getMessage() {
        return message;
    }
}
