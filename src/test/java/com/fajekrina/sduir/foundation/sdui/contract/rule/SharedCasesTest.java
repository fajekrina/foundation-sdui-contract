package com.fajekrina.sduir.foundation.sdui.contract.rule;

import com.fajekrina.sduir.foundation.sdui.contract.model.ClientInfo;
import com.fajekrina.sduir.foundation.sdui.contract.security.Ed25519Signer;
import com.fajekrina.sduir.foundation.sdui.contract.security.SduiEnvelopes;
import com.fajekrina.sduir.foundation.sdui.contract.utils.SduiJson;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

/// The cases the package and the contract share (`package/spec/fixtures/cases`): each file says
/// what it checks; the package runs the ones its client has a rule for (languages, envelopes).
class SharedCasesTest {
    private static final Path CASES = ContractTest.PACKAGE_SPEC.resolve("fixtures/cases");
    private final SpecContract contract = new SpecContract();

    @Test
    void languages() throws Exception {
        JsonNode file = read("languages.json");
        int run = 0;
        for (JsonNode c : file.path("cases")) {
            List<String> wanted = strings(c.path("wanted"));
            // the app sends its languages as Accept-Language, most wanted first
            String header = wanted.isEmpty() ? null : String.join(", ", wanted);
            assertThat(SduiLocales.pick(header, strings(c.path("available")), c.path("fallback").asText()))
                .as(c.path("name").asText()).isEqualTo(c.path("expected").asText());
            run++;
        }
        assertThat(run).isGreaterThan(5);
    }

    @Test
    void releases() throws Exception {
        JsonNode file = read("releases.json");
        int run = 0;
        for (JsonNode c : file.path("cases")) {
            ClientInfo client = ClientInfo.parse(c.path("client").isNull() ? null : c.path("client").asText());
            List<JsonNode> older = new ArrayList<>();
            c.path("older").forEach(older::add);
            Optional<JsonNode> got = SduiReleases.choose(client, c.path("live"), () -> older,
                (r) -> client.platform() == null || !r.path("minimum").has(client.platform()) ? null : r.path("minimum").path(client.platform()).asText(),
                SduiReleases.Fallback.parse(c.path("fallback").asText()));
            String expected = c.path("expected").isNull() ? null : c.path("expected").asText();
            assertThat(got.map((r) -> r.path("name").asText()).orElse(null)).as(c.path("name").asText()).isEqualTo(expected);
            run++;
        }
        assertThat(run).isGreaterThan(8);
    }

    @Test
    void rebase() throws Exception {
        JsonNode file = read("rebase.json");
        int run = 0;
        for (JsonNode c : file.path("cases")) {
            ObjectNode values = SduiJson.object();
            if (!c.path("components").isNull()) values.set("components", c.path("components").deepCopy());
            List<String> dropped = contract.rebase(values, file.path("template"), c.path("schemaVersion").asText());
            assertThat(dropped).as(c.path("name").asText()).isEqualTo(strings(c.path("dropped")));
            assertThat(values.path("components")).as(c.path("name").asText()).isEqualTo(c.path("expected"));
            run++;
        }
        assertThat(run).isGreaterThan(4);
    }

    @Test
    void envelopes() throws Exception {
        JsonNode file = read("envelope.json");
        Ed25519Signer signer = Ed25519Signer.fromPkcs8(file.path("keyId").asText(), file.path("privateKeyPkcs8").asText());
        assertThat(Base64.getEncoder().encodeToString(signer.publicKeyRaw())).isEqualTo(file.path("publicKeyRaw").asText());
        for (JsonNode c : file.path("sign")) {
            byte[] envelope = signer.envelope(c.path("payload").asText().getBytes(StandardCharsets.UTF_8), c.path("schemaVersion").asText());
            // the exact bytes: a release signed once is served as stored, forever
            assertThat(new String(envelope, StandardCharsets.UTF_8)).as(c.path("name").asText()).isEqualTo(c.path("envelope").asText());
            assertThat(SduiEnvelopes.verify(c.path("envelope").asText(), file.path("publicKeyRaw").asText())).isNotNull();
        }
        int run = 0;
        for (JsonNode c : file.path("verify")) {
            byte[] payload = Base64.getDecoder().decode(c.path("payload").asText());
            byte[] signature = Base64.getDecoder().decode(c.path("signature").asText());
            assertThat(SduiEnvelopes.verifies(payload, signature, file.path("publicKeyRaw").asText())).as(c.path("name").asText()).isEqualTo(c.path("valid").asBoolean());
            run++;
        }
        assertThat(run).isGreaterThan(2);
    }

    private static JsonNode read(String name) throws Exception { return SduiJson.parse(Files.readString(CASES.resolve(name))); }

    private static List<String> strings(JsonNode array) {
        List<String> out = new ArrayList<>();
        array.forEach((n) -> out.add(n.asText()));
        return out;
    }
}
