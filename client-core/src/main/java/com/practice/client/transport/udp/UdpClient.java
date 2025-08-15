package com.practice.client.transport.udp;

import com.practice.client.Client;
import com.practice.client.core.AbstractNetworkClient;
import com.practice.client.dto.UdpDTO;
import com.practice.client.policy.ExponentialBackoffPolicy;
import com.practice.client.policy.ReconnectPolicy;
import com.practice.client.serializer.MessageSerializer;
import com.practice.client.serializer.SimpleStringSerializer;

import java.io.IOException;
import java.net.*;
import java.time.Duration;

public class UdpClient implements Client<UdpDTO> {
    private final Impl impl;

    public UdpClient(String host, int port) {
        MessageSerializer<UdpDTO> serializer = new SimpleStringSerializer<>();
        ReconnectPolicy policy = new ExponentialBackoffPolicy(
                Duration.ofMillis(500), Duration.ofSeconds(30), 2.0, 100);
        this.impl = new Impl("udp-" + host + ":" + port, 1024, serializer, policy, host, port);
        this.impl.setDTO(new UdpDTO());
    }

    @Override public void connect() throws IOException { impl.connect(); }
    @Override public void send() throws IOException { impl.send(); }
    @Override public void receive() throws IOException { /* optional */ }
    @Override public void close() throws IOException { impl.close(); }
    @Override public void setDTO(UdpDTO dto) { impl.setDTO(dto); }
    @Override public UdpDTO getDTO() { return impl.getDTO(); }
    @Override public boolean isConnected() { return impl.isConnected(); }

    private static class Impl extends AbstractNetworkClient<UdpDTO> {
        private final InetAddress address;
        private final int port;
        private volatile DatagramSocket socket;

        Impl(String name, int queueCapacity, MessageSerializer<UdpDTO> serializer,
             ReconnectPolicy policy, String host, int port) {
            super(name, queueCapacity, serializer, policy);
            try { this.address = InetAddress.getByName(host); }
            catch (UnknownHostException e) { throw new IllegalArgumentException(e); }
            this.port = port;
        }

        @Override protected void doConnect() throws IOException {
            DatagramSocket s = new DatagramSocket();
            s.setSoTimeout(0);
            this.socket = s;
        }

        @Override protected void doDisconnect() throws IOException {
            if (socket != null) socket.close();
            socket = null;
        }

        @Override protected void writeBytes(byte[] bytes) throws IOException {
            if (socket == null || isClosed()) throw new IOException("UDP not connected");
            DatagramPacket p = new DatagramPacket(bytes, bytes.length, address, port);
            socket.send(p);
        }

        private boolean isClosed() { return socket == null || socket.isClosed(); }

        @Override protected boolean isAlive() {
            return socket != null && !socket.isClosed();
        }
    }
}
