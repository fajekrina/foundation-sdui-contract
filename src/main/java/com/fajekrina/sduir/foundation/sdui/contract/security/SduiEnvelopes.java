package com.fajekrina.sduir.foundation.sdui.contract.security;

import com.fajekrina.sduir.foundation.sdui.contract.utils.SduiJson;
import com.fasterxml.jackson.databind.JsonNode;

import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.security.PublicKey;
import java.security.Signature;
import java.security.spec.X509EncodedKeySpec;
import java.util.Base64;

public final class SduiEnvelopes {
    private static final byte[] X509_PREFIX = Base64.getDecoder().decode("MCowBQYDK2VwAyEA");

    private SduiEnvelopes() {}

    public static JsonNode verify(String envelope, String rawPublicKeyBase64) {
        JsonNode env = SduiJson.parse(envelope);
        if (!"ed25519".equals(env.path("alg").asText())) {
            throw new IllegalArgumentException("alg is not ed25519: " + env.path("alg").asText());
        }
        byte[] payload = Base64.getDecoder().decode(env.path("payload").asText());
        byte[] signature = Base64.getDecoder().decode(env.path("signature").asText());
        if (!verifies(payload, signature, rawPublicKeyBase64)) {
            throw new IllegalArgumentException("signature of key " + env.path("keyId").asText() + " does not verify");
        }
        return SduiJson.parse(payload);
    }

    public static boolean verifies(byte[] payload, byte[] signature, String rawPublicKeyBase64) {
        try {
            byte[] raw = Base64.getDecoder().decode(rawPublicKeyBase64);
            byte[] x509 = new byte[X509_PREFIX.length + raw.length];
            System.arraycopy(X509_PREFIX, 0, x509, 0, X509_PREFIX.length);
            System.arraycopy(raw, 0, x509, X509_PREFIX.length, raw.length);
            PublicKey key = KeyFactory.getInstance("Ed25519").generatePublic(new X509EncodedKeySpec(x509));
            Signature s = Signature.getInstance("Ed25519");
            s.initVerify(key);
            s.update(payload);
            return s.verify(signature);
        } catch (GeneralSecurityException | IllegalArgumentException e) {
            return false;
        }
    }
}
