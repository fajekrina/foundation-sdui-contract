package com.fajekrina.sduir.foundation.sdui.contract.constant;

public final class SduiHeaders {
    private SduiHeaders() {}

    public static final String CLIENT = "X-Sdui-Client";
    public static final String PAGE = "X-Sdui-Page";
    public static final String IDEMPOTENCY_KEY = "Idempotency-Key";
    public static final String IDEMPOTENCY_REPLAYED = "Idempotency-Replayed";
    public static final String ACCEPT_LANGUAGE = "Accept-Language";
    public static final String CONTENT_LANGUAGE = "Content-Language";
}
