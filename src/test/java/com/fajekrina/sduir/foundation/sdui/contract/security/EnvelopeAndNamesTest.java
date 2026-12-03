package com.fajekrina.sduir.foundation.sdui.contract.security;

import com.fajekrina.sduir.foundation.sdui.contract.rule.SduiNames;
import com.fajekrina.sduir.foundation.sdui.contract.utils.SduiJson;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.Signature;
import java.util.Arrays;
import java.util.Base64;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class EnvelopeAndNamesTest {

    @Test
    void anEnvelopeVerifiesWithItsKeyOnly() throws Exception {
        KeyPair pair = KeyPairGenerator.getInstance("Ed25519").generateKeyPair();
        KeyPair other = KeyPairGenerator.getInstance("Ed25519").generateKeyPair();
        byte[] payload = "{\"v\":2}".getBytes(StandardCharsets.UTF_8);
        Signature s = Signature.getInstance("Ed25519");
        s.initSign(pair.getPrivate());
        s.update(payload);
        String envelope = "{\"schemaVersion\":\"2.7\",\"alg\":\"ed25519\",\"keyId\":\"k1\",\"payload\":\""
            + Base64.getEncoder().encodeToString(payload) + "\",\"signature\":\"" + Base64.getEncoder().encodeToString(s.sign()) + "\"}";

        assertThat(SduiEnvelopes.verify(envelope, raw(pair)).path("v").asInt()).isEqualTo(2);
        assertThatThrownBy(() -> SduiEnvelopes.verify(envelope, raw(other))).isInstanceOf(IllegalArgumentException.class).hasMessageContaining("k1");
        assertThatThrownBy(() -> SduiEnvelopes.verify(envelope.replace("ed25519", "rs256"), raw(pair))).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void namesAreTheApiRequestsAndTheLoads() {
        var doc = SduiJson.parse("{\"load\":[{\"request\":\"myFeedback\"}],\"components\":{\"b\":{\"action\":{\"type\":\"api\",\"request\":\"sendFeedback\"}},"
            + "\"c\":{\"data\":{\"type\":\"api\",\"request\":\"coffeeSpending\"}},\"n\":{\"action\":{\"type\":\"navigate\",\"request\":\"x\"}}}}");
        assertThat(SduiNames.used(doc)).containsExactly("myFeedback", "sendFeedback", "coffeeSpending");
    }

    /// the 32 raw bytes of an Ed25519 public key (the end of its X.509 encoding)
    private static String raw(KeyPair pair) {
        byte[] x509 = pair.getPublic().getEncoded();
        return Base64.getEncoder().encodeToString(Arrays.copyOfRange(x509, x509.length - 32, x509.length));
    }
}
