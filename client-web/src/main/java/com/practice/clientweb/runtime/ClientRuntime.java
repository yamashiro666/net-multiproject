package com.practice.clientweb.runtime;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;

import com.practice.client.ClientManager;
import com.practice.client.config.AccessInfo;
import com.practice.client.dto.TcpDTO;
import com.practice.client.dto.UdpDTO;

import jakarta.annotation.PostConstruct;

@Service
public class ClientRuntime {

    private final ClientManager manager = new ClientManager();
    private final Map<String, AccessInfo> accessMap = new ConcurrentHashMap<>();

    @Value("classpath:client/access_info.properties")
    private Resource accessFile;

    @PostConstruct
    void init() throws IOException {
        var tmp = java.nio.file.Files.createTempFile("access_info", ".properties");
        try (InputStream in = accessFile.getInputStream()) {
            java.nio.file.Files.copy(in, tmp, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        }
        Map<String, AccessInfo> loaded = AccessInfo.loadAccessProp(tmp.toString());
        accessMap.clear();
        accessMap.putAll(loaded);
        manager.loadAccessInfo(accessMap);
    }

    public List<ClientStatus> list() {
        List<ClientStatus> out = new ArrayList<>();
        for (var e : accessMap.entrySet()) {
            String name = e.getKey();
            AccessInfo i = e.getValue();
            boolean connected = manager.isConnected(name);
            out.add(new ClientStatus(name, i.isEnabled(), i.getProtocol(), i.getIp(), i.getPort(), connected));
        }
        return out;
    }

    public void connect(String name) throws IOException {
        manager.connectClient(name);
    }

    public void disconnect(String name) throws IOException {
        manager.closeClient(name);
    }

    public void send(String name, String payload) throws IOException {
        var info = accessMap.get(name);
        if (info == null) throw new IOException("Unknown client: " + name);
        switch (info.getProtocol().toUpperCase()) {
            case "TCP" -> {
                var dto = new TcpDTO();
                dto.setDTO(payload);
                manager.sendToClient(name, dto);
            }
            case "UDP" -> {
                var dto = new UdpDTO();
                dto.setDTO(payload);
                manager.sendToClient(name, dto);
            }
            default -> throw new IOException("Unsupported protocol: " + info.getProtocol());
        }
    }

    public record ClientStatus(String name, boolean enabled, String protocol, String ip, int port, boolean connected) {}
}
