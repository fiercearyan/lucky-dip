package com.example.brahma.demo.support;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

/**
 * Hashes an Aadhaar number so we never persist the raw identifier. The hash is
 * deterministic, which is exactly what dedup and cooldown checks need.
 */
public final class AadhaarHash {

    private AadhaarHash() {
    }

    public static String of(String aadhaar) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] digest = md.digest(aadhaar.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 not available", e);
        }
    }
}
