package com.fajekrina.sduir.foundation.sdui.contract.security;

import com.fajekrina.sduir.foundation.sdui.contract.utils.SduiJson;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.util.Base64;

public interface Signer {
    String keyId();

    byte[] sign(byte[] data);

    byte[] publicKeyRaw();

    default byte[] envelope(byte[] payload, String schemaVersion) {
        ObjectNode env = SduiJson.object();
        env.put("schemaVersion", schemaVersion);
        env.put("alg", "ed25519");
        env.put("keyId", keyId());
        env.put("payload", Base64.getEncoder().encodeToString(payload));
        env.put("signature", Base64.getEncoder().encodeToString(sign(payload)));
        return SduiJson.canonical(env);
    }
}
