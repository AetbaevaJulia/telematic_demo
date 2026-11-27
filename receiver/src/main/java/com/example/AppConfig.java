package com.example;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public record AppConfig(
        String dbUrl,
        String dbUser,
        String dbPassword,
        int serverPort,
        int soTimeoutMs
) {
    private static final String FILE = "application.properties";
    private static final Pattern ENV = Pattern.compile("\\$\\{([A-Z0-9_]+)(?::([^}]*))?}");

    public static AppConfig load() {
        Properties raw = new Properties();
        try (InputStream in = AppConfig.class.getClassLoader().getResourceAsStream(FILE)) {
            if (in == null) throw new IllegalStateException(FILE + " not found on classpath");
            raw.load(in);
        } catch (IOException e) {
            throw new IllegalStateException("failed to load " + FILE, e);
        }

        Properties p = new Properties();
        raw.forEach((k, v) -> p.put(k, resolve(v.toString())));

        return new AppConfig(
                required(p, "db.url"),
                required(p, "db.user"),
                required(p, "db.password"),
                Integer.parseInt(required(p, "server.port")),
                Integer.parseInt(p.getProperty("server.so-timeout-ms", "120000"))
        );
    }

    private static String resolve(String value) {
        Matcher matcher = ENV.matcher(value);
        StringBuilder sb = new StringBuilder();
        while (matcher.find()) {
            String envName = matcher.group(1);
            String def     = matcher.group(2);
            String envVal  = env(envName, def);
            String replacement = (envVal != null && !envVal.isBlank())
                    ? envVal
                    : (def != null ? def : "");
            matcher.appendReplacement(sb, Matcher.quoteReplacement(replacement));
        }
        matcher.appendTail(sb);
        return sb.toString();
    }

    private static String required(Properties p, String key) {
        String v = p.getProperty(key);
        if (v == null || v.isBlank()) throw new IllegalStateException("missing: " + key);
        return v.trim();
    }

    private static String env(String k, String def) {
        return System.getenv().getOrDefault(k, def);
    }
}
