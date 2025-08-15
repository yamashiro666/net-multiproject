package com.practice.client.config;

import java.io.FileInputStream;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;

public class AccessInfo {
    private boolean enabled;
    private String protocol;
    private String ip;
    private int port;

    public boolean isEnabled() { return enabled; }
    public String getProtocol() { return protocol; }
    public String getIp() { return ip; }
    public int getPort() { return port; }

    public static Map<String, AccessInfo> loadAccessProp(String filePath) throws IOException {
        Properties props = new Properties();
        try (FileInputStream fis = new FileInputStream(filePath)) {
            props.load(fis);
        }
        Map<String, AccessInfo> map = new HashMap<>();
        for (String key : props.stringPropertyNames()) {
            int dot = key.indexOf('.');
            if (dot <= 0) continue;
            String name = key.substring(0, dot);
            map.computeIfAbsent(name, k -> new AccessInfo());
        }
        for (Map.Entry<Object,Object> e : props.entrySet()) {
            String key = e.getKey().toString();
            String val = e.getValue().toString();
            int dot = key.indexOf('.');
            if (dot <= 0) continue;
            String name = key.substring(0, dot);
            String attr = key.substring(dot + 1);
            AccessInfo info = map.get(name);
            if (info == null) continue;
            switch (attr) {
                case "enabled" -> info.enabled = Boolean.parseBoolean(val);
                case "protocol" -> info.protocol = val;
                case "ip" -> info.ip = val;
                case "port" -> { try { info.port = Integer.parseInt(val); } catch (NumberFormatException ignore) {} }
                default -> {}
            }
        }
        return map;
    }
}
