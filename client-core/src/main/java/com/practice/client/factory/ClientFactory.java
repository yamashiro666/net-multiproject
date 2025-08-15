package com.practice.client.factory;

import com.practice.client.Client;
import com.practice.client.config.AccessInfo;
import com.practice.client.transport.tcp.TcpClient;
import com.practice.client.transport.udp.UdpClient;

public final class ClientFactory {
    private ClientFactory(){}
    @SuppressWarnings({"rawtypes","unchecked"})
    public static Client create(AccessInfo info) {
        return switch (info.getProtocol().toUpperCase()) {
            case "TCP" -> new TcpClient(info.getIp(), info.getPort());
            case "UDP" -> new UdpClient(info.getIp(), info.getPort());
            default -> throw new IllegalArgumentException("Unsupported protocol: " + info.getProtocol());
        };
    }
}
