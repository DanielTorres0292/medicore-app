package com.medicore.exceptions;

/**
 * Excepción de reglas de negocio con código HTTP específico (400 o 422).
 */
public class ValidacionNegocioException extends RuntimeException {
    private final int statusCode;

    public ValidacionNegocioException(int statusCode, String message) {
        super(message);
        this.statusCode = statusCode;
    }

    public ValidacionNegocioException(String message) {
        this(400, message);
    }

    public int getStatusCode() {
        return statusCode;
    }
}
