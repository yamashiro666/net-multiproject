package com.practice.client;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

import com.practice.client.config.AccessInfo;
import com.practice.client.dto.AbstractDTO;
import com.practice.client.factory.ClientFactory;

@SuppressWarnings({"rawtypes","unchecked"})
public class ClientManager {
    private final Map<String, AccessInfo> access = new HashMap<>();
    private final Map<String, Client<? extends AbstractDTO>> clients = new HashMap<>();

    public void loadAccessInfo(Map<String, AccessInfo> map) {
        access.clear(); access.putAll(map);
    }

    public void connectClient(String name) throws IOException {
        var info = access.get(name);
        if (info == null) throw new IOException("No access info for name=" + name);
        if (!info.isEnabled()) throw new IOException("Access disabled for name=" + name);
        Client c = ClientFactory.create(info);
        c.connect();
        clients.put(name, c);
    }
    
    public boolean isConnected(String name) {
        Client<?> c = clients.get(name);
        return c != null && c.isConnected();
    }

    public <T extends AbstractDTO> void sendToClient(String name, T dto) throws IOException {
        Client<T> c = (Client<T>) clients.get(name);
        if (c == null) throw new IOException("Client not connected: " + name);
        c.setDTO(dto);
        c.send();
    }

    public <T extends AbstractDTO> T receiveFromClient(String name) throws IOException {
        Client<T> c = (Client<T>) clients.get(name);
        if (c == null) throw new IOException("Client not connected: " + name);
        c.receive();
        return c.getDTO();
    }

    public void closeClient(String name) throws IOException {
        Client<?> c = clients.remove(name);
        if (c != null) c.close();
    }
}
