package com.fajekrina.sduir.foundation.sdui.contract.conformance;

import com.fajekrina.sduir.foundation.sdui.contract.constant.SduiOperation;
import com.fajekrina.sduir.foundation.sdui.contract.model.RouteMap;

import java.net.http.HttpRequest;

/// The service under test, as the channel gives it to the server conformance kit: where it runs,
/// its paths of the operations (the same route map its apps use) and how a call is authorized.
public interface SduiTarget {
    /// what a relative path of the route map is resolved against, e.g. `http://localhost:8123`
    String baseUrl();

    /// the channel's paths of the operations it serves
    RouteMap routes();

    /// Add what the channel's service needs to accept `op` from a Studio user, a service or an
    /// app (a bearer token, a gateway header, …). Default: nothing.
    default void authorize(HttpRequest.Builder request, SduiOperation op) {}
}
