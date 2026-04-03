package com.example.agentpoc.domain.validation;

public class ValidationResult {

    private boolean valid;
    private String errorCode;
    private String message;
    private String fieldPath;

    public ValidationResult() {
    }

    public ValidationResult(boolean valid, String errorCode, String message, String fieldPath) {
        this.valid = valid;
        this.errorCode = errorCode;
        this.message = message;
        this.fieldPath = fieldPath;
    }

    public static ValidationResult ok() {
        return new ValidationResult(true, null, null, null);
    }

    public static ValidationResult fail(String errorCode, String message, String fieldPath) {
        return new ValidationResult(false, errorCode, message, fieldPath);
    }

    public boolean isValid() {
        return valid;
    }

    public void setValid(boolean valid) {
        this.valid = valid;
    }

    public String getErrorCode() {
        return errorCode;
    }

    public void setErrorCode(String errorCode) {
        this.errorCode = errorCode;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public String getFieldPath() {
        return fieldPath;
    }

    public void setFieldPath(String fieldPath) {
        this.fieldPath = fieldPath;
    }
}
