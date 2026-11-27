package com.fajekrina.sduir.foundation.sdui.contract.conformance;

import com.fajekrina.sduir.foundation.sdui.contract.constant.SduiHeaders;
import org.junit.jupiter.api.Test;

import static com.fajekrina.sduir.foundation.sdui.contract.constant.SduiOperation.ACTION;
import static com.fajekrina.sduir.foundation.sdui.contract.constant.SduiOperation.ACTION_NAMES;
import static org.assertj.core.api.Assertions.assertThat;

/// The requests a page calls (`api` actions, chart sources): the names a service answers, the
/// page that asks (`X-Sdui-Page`), and the error format.
public abstract class ActionConformance extends SduiConformance {
    /// One request the service answers.
    ///
    /// @param name   its name
    /// @param method `GET` or `POST`
    /// @param page   the page that asks (an identifier)
    /// @param body   the JSON body of a POST (null for none)
    public record Fixture(String name, String method, String page, String body) {}

    protected abstract Fixture fixture();

    @Test
    void theServiceListsTheNamesItAnswers() {
        Reply r = get(ACTION_NAMES, at());
        assertThat(r.status()).as(r.describe()).isEqualTo(200);
        assertThat(r.text()).contains("\"" + fixture().name() + "\"");
    }

    @Test
    void aKnownNameIsAnswered() {
        Fixture f = fixture();
        Reply r = call(ACTION, f.method(), at("name", f.name()), f.body(), SduiHeaders.PAGE, f.page());
        assertThat(r.status()).as(r.describe()).isBetween(200, 299);
    }

    @Test
    void wrongCallsAnswerInTheContractFormat() {
        Fixture f = fixture();
        assertError(call(ACTION, "GET", at("name", "noSuch" + freshKey()), null, SduiHeaders.PAGE, f.page()), 404, "SDUI-404");
        assertError(call(ACTION, f.method(), at("name", f.name()), f.body(), SduiHeaders.PAGE, "not a page"), 400, "SDUI-400");
    }
}
