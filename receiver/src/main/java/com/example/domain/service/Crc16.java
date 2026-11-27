package com.example.domain.service;

import java.nio.charset.StandardCharsets;

public final class Crc16 {
    private Crc16() {}

    /** CRC-16/ARC, соответствует Wialon IPS */
    public static int crc16(byte[] data) {
        int crc = 0x0000;
        for (byte b : data) {
            crc ^= (b & 0xFF);
            for (int i = 0; i < 8; i++) {
                if ((crc & 0x0001) != 0) {
                    crc = (crc >>> 1) ^ 0xA001;
                } else {
                    crc >>>= 1;
                }
            }
        }
        return crc & 0xFFFF;
    }

    /** Возвращает 4-значную шестнадцатеричную строку в верхнем регистре, например "FC45" */
    public static String toString(int crc) {
        return String.format("%04X", crc);
    }

    /**
     * Проверяет пакет: возвращает true, если CRC совпадает.
     * @param fullPacket полный пакет, например "#SD#...;13AB"
     * @param prefix     заголовок пакета, например "#SD#"
     */
    public static boolean verify(String fullPacket, String prefix) {
        if (!fullPacket.startsWith(prefix)) return false;

        String body = fullPacket.substring(prefix.length());
        int lastSep = Math.max(body.lastIndexOf(';'), body.lastIndexOf('|'));
        if (lastSep < 0) return false;

        String data = body.substring(0, lastSep + 1);       // включает последний разделитель
        String received = body.substring(lastSep + 1).trim();

        int calculated = crc16(data.getBytes(StandardCharsets.US_ASCII));
        System.out.println(calculated);
        return toString(calculated).equalsIgnoreCase(received);
    }

    public static boolean verifyBlock(String fullPacket) {
        return verify(fullPacket, "#B#");
    }
}
