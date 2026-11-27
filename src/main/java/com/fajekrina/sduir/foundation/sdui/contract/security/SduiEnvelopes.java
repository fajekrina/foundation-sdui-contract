package com.fajekrina.sduir.foundation.sdui.contract.security;

import com.fajekrina.sduir.foundation.sdui.contract.utils.SduiJson;
import com.fasterxml.jackson.databind.JsonNode;

import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.security.PublicKey;
import java.security.Signature;
import java.security.spec.X509EncodedKeySpec;
import java.util.Base64;

/// The signed envelope delivery serves (`{ schemaVersion, alg, keyId, payload, signature }`):
/// checks it against the Ed25519 public key the app pins, as the app does. For a service's tests,
/// a batch or a tool that must trust what it read.
public final class SduiEnvelopes {
    /// the X.509 prefix of an Ed25519 public key (RFC 8410) before its 32 raw bytes
    private static final byte[] X509_PREFIX = Base64.getDecoder().decode("MCowBQYDK2VwAyEA");

    private SduiEnvelopes() {}

    /// Checks `envelope` against the raw Ed25519 public key `rawPublicKeyBase64` (what
    /// `/client/signing-keys` lists) and answers the signed payload.
    ///
    /// @throws IllegalArgumentException when `alg` is not `ed25519` or the signature does not verify
    public static JsonNode verify(String envelope, String rawPublicKeyBase64) {
        JsonNode env = SduiJson.parse(envelope);
        if (!"ed25519".equals(env.path("alg").asText())) throw new IllegalArgumentException("alg is not ed25519: " + env.path("alg").asText());
        byte[] payload = Base64.getDecoder().decode(env.path("payload").asText());
        byte[] signature = Base64.getDecoder().decode(env.path("signature").asText());
        if (!verifies(payload, signature, rawPublicKeyBase64)) {
            throw new IllegalArgumentException("signature of key " + env.path("keyId").asText() + " does not verify");
        }
        return SduiJson.parse(payload);
    }

    /// Whether `signature` is the Ed25519 signature of `payload` under the raw public key.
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
