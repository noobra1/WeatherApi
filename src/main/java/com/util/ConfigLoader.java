package com.util;

import java.io.InputStream;
import java.util.Properties;

public final class ConfigLoader {
    private static final String FILE = "/config.properties";
    private static final Properties PROPS = new Properties();

    static {
        try (InputStream in = ConfigLoader.class.getResourceAsStream(FILE)) {
            if (in == null) throw new IllegalStateException("Missing " + FILE + " on classpath");
            PROPS.load(in);
        } catch (Exception e) {
            throw new RuntimeException("Failed to load " + FILE + ": " + e.getMessage(), e);
        }
    }
    private ConfigLoader() {}

    public static String get(String key) {
        String v = PROPS.getProperty(key);
        if (v == null || v.isBlank()) throw new IllegalStateException("Config key missing/blank: " + key);
        return v.trim();
    }

    public static String getApiKey()  { return get("API_KEY"); }
    public static String getBaseUrl() { return PROPS.getProperty("BASE_URL", "https://api.weatherapi.com/v1").trim(); }
}