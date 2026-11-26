package com.fajekrina.sduir.sdui.contract;

/// The one error type the SDUI code throws: an HTTP status, a stable code and a message.
/// Rendered by the service's error mapper (foundation-sdui web: `SduiErrors`, `{ errorCode, message, traceId }`).
public class SduiProblem extends RuntimeException {
    private final int status;
    private final String code;

    public SduiProblem(int status, String code, String message) {
        super(message);
        this.status = status;
        this.code = code;
    }

    /// the HTTP status
    public int status() { return status; }
    public String code() { return code; }

    public static SduiProblem badRequest(String message) { return new SduiProblem(400, "SDUI-400", message); }
    public static SduiProblem unauthorized(String message) { return new SduiProblem(401, "SDUI-401", message); }
    public static SduiProblem forbidden(String message) { return new SduiProblem(403, "SDUI-403", message); }
    public static SduiProblem notFound(String message) { return new SduiProblem(404, "SDUI-404", message); }
    public static SduiProblem methodNotAllowed(String message) { return new SduiProblem(405, "SDUI-405", message); }
    public static SduiProblem conflict(String message) { return new SduiProblem(409, "SDUI-409", message); }
    public static SduiProblem invalid(String message) { return new SduiProblem(422, "SDUI-422", message); }
    public static SduiProblem upstream(String message) { return new SduiProblem(502, "SDUI-502", message); }
}
