package com.fajekrina.sduir.foundation.sdui.contract.exception;

import org.springframework.http.HttpStatus;

/// The error codes of the SDUI APIs: an HTTP status and the stable code the error body carries
/// (`errorCode`), which Studio and the renderer read.
public enum SduiFault {
    BAD_REQUEST(HttpStatus.BAD_REQUEST, "SDUI-400"),
    UNAUTHORIZED(HttpStatus.UNAUTHORIZED, "SDUI-401"),
    FORBIDDEN(HttpStatus.FORBIDDEN, "SDUI-403"),
    NOT_FOUND(HttpStatus.NOT_FOUND, "SDUI-404"),
    METHOD_NOT_ALLOWED(HttpStatus.METHOD_NOT_ALLOWED, "SDUI-405"),
    CONFLICT(HttpStatus.CONFLICT, "SDUI-409"),
    /// a well-formed request the contract refuses (an invalid document, a wrong reference)
    INVALID(HttpStatus.UNPROCESSABLE_ENTITY, "SDUI-422"),
    INTERNAL(HttpStatus.INTERNAL_SERVER_ERROR, "SDUI-500"),
    /// a service this one depends on answered wrongly or not at all
    UPSTREAM(HttpStatus.BAD_GATEWAY, "SDUI-502");

    private final HttpStatus status;
    private final String code;

    SduiFault(HttpStatus status, String code) {
        this.status = status;
        this.code = code;
    }

    public HttpStatus status() { return status; }

    /// the stable code, e.g. `SDUI-404`
    public String code() { return code; }
}
