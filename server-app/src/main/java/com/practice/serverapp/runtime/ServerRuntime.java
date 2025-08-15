package com.practice.serverapp.runtime;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicBoolean;

import org.springframework.stereotype.Service;

@Service
public class ServerRuntime {
    private final ExecutorService pool = Executors.newCachedThreadPool();
    private volatile TcpHandle tcp;
    private volatile UdpHandle udp;

    // ---- TCP ----
    public synchronized void startTcp(String name, String ip, int port) throws Exception {
        stopTcp();
        ServerSocket server = new ServerSocket();
        server.bind(new InetSocketAddress(InetAddress.getByName(ip), port));
        AtomicBoolean running = new AtomicBoolean(true);
        Future<?> acceptor = pool.submit(() -> {
            System.out.printf("[TCP %s] listening on %s:%d%n", name, ip, port);
            while (running.get() && !Thread.currentThread().isInterrupted()) {
                try {
                    Socket s = server.accept();
                    pool.submit(() -> handleTcpClient(name, s));
                } catch (Exception e) {
                    if (running.get()) e.printStackTrace();
                }
            }
        });
        tcp = new TcpHandle(name, ip, port, server, running, acceptor);
    }

    private void handleTcpClient(String name, Socket s) {
        String remote = s.getRemoteSocketAddress().toString();
        System.out.printf("[TCP %s] accepted %s%n", name, remote);
        try (s;
             var in = new BufferedReader(new InputStreamReader(s.getInputStream(), StandardCharsets.UTF_8));
             var out = new PrintWriter(s.getOutputStream(), true, StandardCharsets.UTF_8)) {
            String line;
            while ((line = in.readLine()) != null) {
                System.out.printf("[TCP %s] %s%n", name, line);
                // echo
                out.println("OK " + line);
            }
        } catch (Exception e) {
            System.out.printf("[TCP %s] client closed: %s%n", name, remote);
        }
    }

    public synchronized void stopTcp() {
        if (tcp != null) {
            try { tcp.running.set(false); } catch (Exception ignore) {}
            try { tcp.server.close(); } catch (Exception ignore) {}
            try { tcp.acceptor.cancel(true); } catch (Exception ignore) {}
            tcp = null;
        }
    }

    // ---- UDP ----
    public synchronized void startUdp(String name, String ip, int port) throws Exception {
        stopUdp();
        DatagramSocket sock = new DatagramSocket(new InetSocketAddress(InetAddress.getByName(ip), port));
        AtomicBoolean running = new AtomicBoolean(true);
        Future<?> loop = pool.submit(() -> {
            System.out.printf("[UDP %s] listening on %s:%d%n", name, ip, port);
            byte[] buf = new byte[8192];
            while (running.get() && !Thread.currentThread().isInterrupted()) {
                try {
                    DatagramPacket p = new DatagramPacket(buf, buf.length);
                    sock.receive(p);
                    String m = new String(p.getData(), p.getOffset(), p.getLength(), StandardCharsets.UTF_8);
                    System.out.printf("[UDP %s] %s%n", name, m);
                    // echo
                    DatagramPacket resp = new DatagramPacket(p.getData(), p.getLength(), p.getAddress(), p.getPort());
                    sock.send(resp);
                } catch (Exception e) {
                    if (running.get()) e.printStackTrace();
                }
            }
        });
        udp = new UdpHandle(name, ip, port, sock, running, loop);
    }

    public synchronized void stopUdp() {
        if (udp != null) {
            try { udp.running.set(false); } catch (Exception ignore) {}
            try { udp.sock.close(); } catch (Exception ignore) {}
            try { udp.loop.cancel(true); } catch (Exception ignore) {}
            udp = null;
        }
    }

    public Map<String, Object> status() {
        return Map.of(
                "tcp", tcp == null ? Map.of("running", false) :
                        Map.of("running", true, "name", tcp.name, "ip", tcp.ip, "port", tcp.port),
                "udp", udp == null ? Map.of("running", false) :
                        Map.of("running", true, "name", udp.name, "ip", udp.ip, "port", udp.port));
    }

    private record TcpHandle(String name, String ip, int port, ServerSocket server,
                             AtomicBoolean running, Future<?> acceptor) { }
    private record UdpHandle(String name, String ip, int port, DatagramSocket sock,
                             AtomicBoolean running, Future<?> loop) { }
}
