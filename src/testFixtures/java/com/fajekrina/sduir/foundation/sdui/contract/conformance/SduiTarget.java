package com.fajekrina.sduir.foundation.sdui.contract.conformance;

import com.fajekrina.sduir.foundation.sdui.contract.constant.SduiOperation;
import com.fajekrina.sduir.foundation.sdui.contract.model.RouteMap;

import java.net.http.HttpRequest;

public interface SduiTarget {
    String baseUrl();

    RouteMap routes();

    default void authorize(HttpRequest.Builder request, SduiOperation op) {}
}
