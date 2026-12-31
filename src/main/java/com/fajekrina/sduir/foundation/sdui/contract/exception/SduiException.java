package com.fajekrina.sduir.foundation.sdui.contract.exception;

import org.springframework.http.HttpStatus;

public class SduiException extends RuntimeException {
    private final transient SduiFault fault;

    public SduiException(SduiFault fault, String message) {
        super(message);
        this.fault = fault;
    }

    public SduiFault fault() { return fault; }

    public HttpStatus status() { return fault.status(); }

    public String code() { return fault.code(); }

    public static SduiException badRequest(String message) { return new SduiException(SduiFault.BAD_REQUEST, message); }

    public static SduiException unauthorized(String message) {
        return new SduiException(SduiFault.UNAUTHORIZED, message);
    }

    public static SduiException forbidden(String message) { return new SduiException(SduiFault.FORBIDDEN, message); }

    public static SduiException notFound(String message) { return new SduiException(SduiFault.NOT_FOUND, message); }

    public static SduiException methodNotAllowed(String message) {
        return new SduiException(SduiFault.METHOD_NOT_ALLOWED, message);
    }

    public static SduiException conflict(String message) { return new SduiException(SduiFault.CONFLICT, message); }

    public static SduiException invalid(String message) { return new SduiException(SduiFault.INVALID, message); }

    public static SduiException upstream(String message) { return new SduiException(SduiFault.UPSTREAM, message); }
}
