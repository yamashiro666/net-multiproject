package com.practice.client.core;

import com.practice.client.Client;
import com.practice.client.dto.AbstractDTO;
import com.practice.client.policy.ReconnectPolicy;
import com.practice.client.serializer.MessageSerializer;

import java.io.IOException;
import java.time.Duration;
import java.util.Objects;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;

@SuppressWarnings({"rawtypes","unchecked"})
public abstract class AbstractNetworkClient<T extends AbstractDTO> implements Client<T> {

    private final String name;
    private final MessageSerializer<T> serializer;
    private final ReconnectPolicy reconnectPolicy;

    private final BlockingQueue<byte[]> sendQueue;
    private final ExecutorService ioExecutor;
    private final ScheduledExecutorService scheduler;

    private final AtomicBoolean running = new AtomicBoolean(false);
    private final AtomicBoolean writerStarted = new AtomicBoolean(false);
    private volatile int reconnectAttempt = 0;

    private volatile T currentDto;

    protected AbstractNetworkClient(
            String name,
            int queueCapacity,
            MessageSerializer<T> serializer,
            ReconnectPolicy policy) {

        this.name = Objects.requireNonNull(name);
        this.serializer = Objects.requireNonNull(serializer);
        this.reconnectPolicy = Objects.requireNonNull(policy);
        this.sendQueue = new ArrayBlockingQueue<>(queueCapacity);
        this.ioExecutor = Executors.newSingleThreadExecutor(new NamedThreadFactory("client-io-" + name, true));
        this.scheduler = Executors.newSingleThreadScheduledExecutor(new NamedThreadFactory("client-sch-" + name, true));
    }

    @Override
    public synchronized void connect() throws IOException {
        if (running.get()) return;
        doConnect();
        running.set(true);
        reconnectAttempt = 0;
        reconnectPolicy.reset();
        startWriter();
    }

    public synchronized void disconnect() throws IOException {
        running.set(false);
        try { doDisconnect(); } catch (Exception ignored) {}
        ioExecutor.shutdownNow();
        scheduler.shutdownNow();
        sendQueue.clear();
    }

    @Override
    public synchronized void close() throws IOException { disconnect(); }

    @Override
    public void send() throws IOException {
        T dto = currentDto;
        if (dto == null) throw new IOException("DTO not set. Call setDTO() before send().");
        byte[] bytes = serializer.serialize(dto);
        boolean offered;
        try {
            offered = sendQueue.offer(bytes, 100, TimeUnit.MILLISECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException("Interrupted while enqueuing", e);
        }
        if (!offered) throw new IOException("Send queue is full");
        if (!isConnected()) scheduleReconnectIfNeeded();
    }

    @Override
    public void receive() throws IOException { /* no-op minimal */ }

    @Override
    public void setDTO(T dto) { this.currentDto = dto; }

    @Override
    public T getDTO() { return this.currentDto; }

    @Override
    public boolean isConnected() { return running.get() && isAlive(); }

    private void startWriter() {
        if (writerStarted.compareAndSet(false, true)) {
            ioExecutor.execute(this::writerLoop);
        }
    }

    private void writerLoop() {
        try {
            while (!Thread.currentThread().isInterrupted()) {
                byte[] bytes = sendQueue.take();
                try {
                    if (!isConnected()) {
                        scheduleReconnectIfNeeded();
                        TimeUnit.MILLISECONDS.sleep(50);
                        requeueFront(bytes);
                        continue;
                    }
                    writeBytes(bytes);
                } catch (IOException io) {
                    requeueFront(bytes);
                    scheduleReconnectIfNeeded();
                }
            }
        } catch (InterruptedException ie) {
            Thread.currentThread().interrupt();
        }
    }

    private void requeueFront(byte[] payload) throws InterruptedException {
        BlockingQueue<byte[]> tmp = new ArrayBlockingQueue<>(Math.max(1, sendQueue.size()) + 1);
        tmp.add(payload);
        sendQueue.drainTo(tmp);
        sendQueue.clear();
        sendQueue.addAll(tmp);
    }

    private synchronized void scheduleReconnectIfNeeded() {
        if (!running.get() || isAlive()) return;
        int attempt = ++reconnectAttempt;
        Duration d = reconnectPolicy.nextDelay(attempt);
        scheduler.schedule(this::tryReconnect, d.toMillis(), TimeUnit.MILLISECONDS);
    }

    private void tryReconnect() {
        if (!running.get()) return;
        try { doDisconnect(); } catch (Exception ignored) {}
        try {
            doConnect();
            reconnectAttempt = 0;
            reconnectPolicy.reset();
        } catch (IOException e) {
            scheduleReconnectIfNeeded();
        }
    }

    protected abstract void doConnect() throws IOException;
    protected abstract void doDisconnect() throws IOException;
    protected abstract void writeBytes(byte[] bytes) throws IOException;
    protected abstract boolean isAlive();

    protected String name() { return name; }
}
