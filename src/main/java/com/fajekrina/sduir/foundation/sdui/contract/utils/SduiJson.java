package com.fajekrina.sduir.foundation.sdui.contract.utils;

import com.fajekrina.sduir.foundation.sdui.contract.exception.SduiException;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.json.JsonMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

/// JSON rules of the contract: one Jackson 2 mapper, canonical bytes (sorted keys, no
/// whitespace) for anything signed or hashed, SHA-256 hex.
public final class SduiJson {
    public static final ObjectMapper MAPPER = JsonMapper.builder()
        .enable(SerializationFeature.ORDER_MAP_ENTRIES_BY_KEYS)
        .build();
    private static final ObjectMapper CANONICAL = JsonMapper.builder()
        .enable(SerializationFeature.ORDER_MAP_ENTRIES_BY_KEYS)
        .build();

    private SduiJson() {}

    public static JsonNode parse(String text) {
        try {
            JsonNode node = MAPPER.readTree(text);
            if (node == null || node.isMissingNode()) throw SduiException.badRequest("empty JSON body");
            return node;
        } catch (JsonProcessingException e) {
            throw SduiException.badRequest("invalid JSON: " + e.getOriginalMessage());
        }
    }

    public static JsonNode parse(byte[] bytes) { return parse(new String(bytes, StandardCharsets.UTF_8)); }

    public static ObjectNode object() { return MAPPER.createObjectNode(); }

    public static String write(Object value) {
        try {
            return MAPPER.writeValueAsString(value);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException(e);
        }
    }

    /// Canonical UTF-8 bytes: object keys sorted recursively, no insignificant whitespace.
    public static byte[] canonical(JsonNode node) {
        try {
            Object plain = CANONICAL.treeToValue(node, Object.class);
            return CANONICAL.writeValueAsBytes(plain);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException(e);
        }
    }

    public static String sha256(byte[] bytes) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
