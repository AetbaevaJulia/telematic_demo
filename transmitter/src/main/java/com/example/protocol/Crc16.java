package com.example.protocol;

import java.nio.charset.StandardCharsets;

public final class Crc16 {

    private static final int POLYNOMIAL = 0xA001;

    private Crc16() {
    }

    public static int compute(byte[] data) {
        int crc = 0xFFFF;
        for (byte b : data) {
            crc ^= (b & 0xFF);
            for (int bit = 0; bit < 8; bit++) {
                if ((crc & 0x0001) != 0) {
                    crc = (crc >>> 1) ^ POLYNOMIAL;
                } else {
                    crc >>>= 1;
                }
            }
        }
        return crc & 0xFFFF;
    }

    public static String computeHex(String payload) {
        int value = compute(payload.getBytes(StandardCharsets.UTF_8));
        return String.format("%04x", value);
    }
}