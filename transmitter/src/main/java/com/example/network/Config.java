package com.example.network;

public record Config(String host, int port) {

    public static Config fromEnv() {
        String host = System.getenv("TARGET_HOST");
        String portRaw = System.getenv("TARGET_PORT");

        String resolvedHost = (host == null || host.isBlank()) ? "127.0.0.1" : host.trim();
        int resolvedPort = 20342;
        if (portRaw != null && !portRaw.isBlank()) {
            resolvedPort = Integer.parseInt(portRaw.trim());
        }
        return new Config(resolvedHost, resolvedPort);
    }
}