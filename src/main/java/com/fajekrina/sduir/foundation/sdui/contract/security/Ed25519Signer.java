package com.fajekrina.sduir.foundation.sdui.contract.security;

import com.fajekrina.sduir.foundation.sdui.contract.utils.SduiJson;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyFactory;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.Signature;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.X509EncodedKeySpec;
import java.util.Arrays;
import java.util.Base64;

public final class Ed25519Signer implements Signer {
    private final String keyId;
    private final PrivateKey privateKey;
    private final PublicKey publicKey;

    private Ed25519Signer(String keyId, PrivateKey privateKey, PublicKey publicKey) {
        this.keyId = keyId;
        this.privateKey = privateKey;
        this.publicKey = publicKey;
    }

    public static synchronized Ed25519Signer fromFile(Path file, boolean generateIfMissing) {
        try {
            if (!Files.exists(file)) {
                if (!generateIfMissing) throw new IllegalStateException("signing key file missing: " + file);
                KeyPair pair = KeyPairGenerator.getInstance("Ed25519").generateKeyPair();
                ObjectNode json = SduiJson.object();
                json.put("keyId", "dev-" + SduiJson.sha256(pair.getPublic().getEncoded()).substring(0, 12));
                json.put("privateKey", Base64.getEncoder().encodeToString(pair.getPrivate().getEncoded()));
                json.put("publicKey", Base64.getEncoder().encodeToString(pair.getPublic().getEncoded()));
                if (file.getParent() != null) Files.createDirectories(file.getParent());
                Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
                Files.writeString(tmp, SduiJson.write(json));
                try {
                    Files.move(tmp, file);
                } catch (IOException raced) {
                    Files.deleteIfExists(tmp);
                }
            }
            JsonNode json = SduiJson.parse(Files.readString(file));
            KeyFactory kf = KeyFactory.getInstance("Ed25519");
            byte[] privateKey = Base64.getDecoder().decode(json.path("privateKey").asText());
            PrivateKey priv = kf.generatePrivate(new PKCS8EncodedKeySpec(privateKey));
            byte[] publicKey = Base64.getDecoder().decode(json.path("publicKey").asText());
            PublicKey pub = kf.generatePublic(new X509EncodedKeySpec(publicKey));
            return new Ed25519Signer(json.path("keyId").asText(), priv, pub);
        } catch (IOException | java.security.GeneralSecurityException e) {
            throw new IllegalStateException("cannot load signing key " + file, e);
        }
    }

    public static Ed25519Signer fromPkcs8(String keyId, String privateKeyBase64) {
        if (keyId == null || keyId.isBlank()) {
            throw new IllegalStateException("an Ed25519 signing key needs a key id (sdui.signing.key-id)");
        }
        if (privateKeyBase64 == null || privateKeyBase64.isBlank()) {
            throw new IllegalStateException("no Ed25519 private key for " + keyId);
        }
        Ed25519Signer signer;
        try {
            KeyFactory kf = KeyFactory.getInstance("Ed25519");
            byte[] pkcs8 = Base64.getDecoder().decode(privateKeyBase64.replaceAll("-----[A-Z ]+-----|\\s", ""));
            PrivateKey priv = kf.generatePrivate(new PKCS8EncodedKeySpec(pkcs8));
            signer = new Ed25519Signer(keyId, priv, publicFromSeed(seed(pkcs8)));
        } catch (java.security.GeneralSecurityException | IllegalArgumentException e) {
            throw new IllegalStateException("cannot read the Ed25519 private key " + keyId, e);
        }
        byte[] probe = ("sdui key check " + keyId).getBytes(StandardCharsets.UTF_8);
        if (!signer.verify(probe, signer.sign(probe))) {
            throw new IllegalStateException(
                    "the Ed25519 private key " + keyId + " does not match the public key derived from it");
        }
        return signer;
    }

    private static byte[] seed(byte[] pkcs8) {
        for (int i = 0; i + 36 <= pkcs8.length; i++) {
            if (pkcs8[i] == 0x04 && pkcs8[i + 1] == 0x22 && pkcs8[i + 2] == 0x04 && pkcs8[i + 3] == 0x20) {
                return Arrays.copyOfRange(pkcs8, i + 4, i + 36);
            }
        }
        throw new IllegalArgumentException("not an Ed25519 PKCS#8 private key");
    }

    private static PublicKey publicFromSeed(byte[] seed) throws java.security.GeneralSecurityException {
        KeyPairGenerator g = KeyPairGenerator.getInstance("Ed25519");
        g.initialize(new java.security.spec.NamedParameterSpec("Ed25519"), new java.security.SecureRandom() {
            @Override
            public void nextBytes(byte[] bytes) {
                System.arraycopy(seed, 0, bytes, 0, Math.min(seed.length, bytes.length));
            }
        });
        return g.generateKeyPair().getPublic();
    }

    @Override
    public String keyId() { return keyId; }

    @Override
    public byte[] publicKeyRaw() {
        byte[] x509 = publicKey.getEncoded();
        return Arrays.copyOfRange(x509, x509.length - 32, x509.length);
    }

    @Override
    public byte[] sign(byte[] data) {
        try {
            Signature s = Signature.getInstance("Ed25519");
            s.initSign(privateKey);
            s.update(data);
            return s.sign();
        } catch (java.security.GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
    }

    public boolean verify(byte[] data, byte[] signature) {
        try {
            Signature s = Signature.getInstance("Ed25519");
            s.initVerify(publicKey);
            s.update(data);
            return s.verify(signature);
        } catch (java.security.GeneralSecurityException e) {
            return false;
        }
    }

    public static String utf8(byte[] bytes) { return new String(bytes, StandardCharsets.UTF_8); }
}
