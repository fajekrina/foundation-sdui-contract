package com.fajekrina.sduir.foundation.sdui.contract.conformance;

import com.fajekrina.sduir.foundation.sdui.contract.constant.SduiOperation;
import com.fajekrina.sduir.foundation.sdui.contract.utils.SduiJson;
import com.fasterxml.jackson.databind.JsonNode;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/// What every suite of the server conformance kit shares: calls by operation (through the
/// channel's route map, never a path of the kit's own) and the contract's error format.
public abstract class SduiConformance {
    private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();

    /// the service under test
    protected abstract SduiTarget target();

    /// One call: `op` at its path with `values` for the placeholders.
    protected Reply call(SduiOperation op, String method, Map<String, ?> values, String body, String... headers) {
        if (!op.methods().contains(method)) throw new IllegalArgumentException(op.key() + " is not " + method);
        String path = target().routes().path(op, values);
        URI uri = path.matches("^[a-z]+://.*") ? URI.create(path) : URI.create(target().baseUrl().replaceAll("/$", "") + path);
        HttpRequest.Builder req = HttpRequest.newBuilder(uri).timeout(Duration.ofSeconds(30))
            .method(method, body == null ? HttpRequest.BodyPublishers.noBody() : HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8))
            .header("Accept", "application/json");
        if (body != null) req.header("Content-Type", "application/json");
        for (int i = 0; i + 1 < headers.length; i += 2) req.header(headers[i], headers[i + 1]);
        target().authorize(req, op);
        try {
            HttpResponse<byte[]> res = HTTP.send(req.build(), HttpResponse.BodyHandlers.ofByteArray());
            return new Reply(op, res.statusCode(), res.headers().map(), res.body());
        } catch (Exception e) {
            throw new AssertionError(op.key() + " " + method + " " + uri + ": " + e, e);
        }
    }

    protected Reply get(SduiOperation op, Map<String, ?> values, String... headers) { return call(op, "GET", values, null, headers); }

    /// the values of one call's placeholders
    protected static Map<String, Object> at(Object... pairs) {
        Map<String, Object> out = new LinkedHashMap<>();
        for (int i = 0; i + 1 < pairs.length; i += 2) out.put((String) pairs[i], pairs[i + 1]);
        return out;
    }

    /// a key no other run used: `ck` + 12 hex (an identifier)
    protected static String freshKey() { return "ck" + UUID.randomUUID().toString().replace("-", "").substring(0, 12); }

    /// The contract's error format: `{ errorCode, message[, traceId] }` with `status` and its code.
    protected static void assertError(Reply reply, int status, String code) {
        assertThat(reply.status()).as(reply.describe()).isEqualTo(status);
        JsonNode body = reply.json();
        assertThat(body.path("errorCode").asText()).as(reply.describe()).isEqualTo(code);
        assertThat(body.path("message").isTextual()).as(reply.describe() + ": message").isTrue();
    }

    /// One answer.
    public record Reply(SduiOperation op, int status, Map<String, List<String>> headers, byte[] body) {
        public String text() { return new String(body, StandardCharsets.UTF_8); }

        public JsonNode json() {
            try {
                return SduiJson.parse(text());
            } catch (RuntimeException e) {
                throw new AssertionError(describe() + ": not JSON", e);
            }
        }

        /// the first value of header `name` (any letter case), or null
        public String header(String name) {
            for (Map.Entry<String, List<String>> e : headers.entrySet()) {
                if (e.getKey() != null && e.getKey().equalsIgnoreCase(name) && !e.getValue().isEmpty()) return e.getValue().get(0);
            }
            return null;
        }

        /// every value of header `name`, split at commas, trimmed
        public List<String> headerValues(String name) {
            return headers.entrySet().stream().filter((e) -> e.getKey() != null && e.getKey().equalsIgnoreCase(name))
                .flatMap((e) -> e.getValue().stream()).flatMap((v) -> java.util.Arrays.stream(v.split(","))).map(String::trim).toList();
        }

        public String describe() {
            String t = text();
            return op.key() + " → " + status + (t.isEmpty() ? "" : " " + (t.length() > 300 ? t.substring(0, 300) + "…" : t));
        }
    }
}
