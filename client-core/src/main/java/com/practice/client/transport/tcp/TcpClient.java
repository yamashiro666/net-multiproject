package com.practice.client.transport.tcp;

import com.practice.client.Client;
import com.practice.client.core.AbstractNetworkClient;
import com.practice.client.dto.TcpDTO;
import com.practice.client.policy.ExponentialBackoffPolicy;
import com.practice.client.policy.ReconnectPolicy;
import com.practice.client.serializer.MessageSerializer;
import com.practice.client.serializer.SimpleStringSerializer;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.time.Duration;

public class TcpClient implements Client<TcpDTO> {
    private final Impl impl;

    public TcpClient(String host, int port) {
        MessageSerializer<TcpDTO> serializer = new SimpleStringSerializer<>();
        ReconnectPolicy policy = new ExponentialBackoffPolicy(
                Duration.ofMillis(500), Duration.ofSeconds(30), 2.0, 100);
        this.impl = new Impl("tcp-" + host + ":" + port, 1024, serializer, policy, host, port);
        this.impl.setDTO(new TcpDTO());
    }

    @Override public void connect() throws IOException { impl.connect(); }
    @Override public void send() throws IOException { impl.send(); }
    @Override public void receive() throws IOException { /* optional */ }
    @Override public void close() throws IOException { impl.close(); }
    @Override public void setDTO(TcpDTO dto) { impl.setDTO(dto); }
    @Override public TcpDTO getDTO() { return impl.getDTO(); }
    @Override public boolean isConnected() { return impl.isConnected(); }

    private static class Impl extends AbstractNetworkClient<TcpDTO> {
        private final String host;
        private final int port;
        private volatile Socket socket;
        private volatile OutputStream out;

        Impl(String name, int queueCapacity, MessageSerializer<TcpDTO> serializer,
             ReconnectPolicy policy, String host, int port) {
            super(name, queueCapacity, serializer, policy);
            this.host = host; this.port = port;
        }

        @Override protected void doConnect() throws IOException {
            Socket s = new Socket();
            s.connect(new InetSocketAddress(host, port), 3000);
            s.setTcpNoDelay(true);
            s.setKeepAlive(true);
            this.socket = s;
            this.out = s.getOutputStream();
        }

        @Override protected void doDisconnect() throws IOException {
            if (out != null) try { out.close(); } catch (Exception ignored) {}
            if (socket != null) try { socket.close(); } catch (Exception ignored) {}
            out = null; socket = null;
        }

        @Override protected void writeBytes(byte[] bytes) throws IOException {
            if (out == null) throw new IOException("TCP not connected");
            out.write(bytes);
            out.flush();
        }

        @Override protected boolean isAlive() {
            return socket != null && socket.isConnected() && !socket.isClosed();
        }
    }
}
