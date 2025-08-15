package com.practice.client.core;

import java.util.concurrent.ThreadFactory;
import java.util.concurrent.atomic.AtomicInteger;

public final class NamedThreadFactory implements ThreadFactory {
    private final String prefix;
    private final AtomicInteger idx = new AtomicInteger(1);
    private final boolean daemon;

    public NamedThreadFactory(String prefix, boolean daemon) {
        this.prefix = prefix;
        this.daemon = daemon;
    }

    @Override public Thread newThread(Runnable r) {
        Thread t = new Thread(r, prefix + "-" + idx.getAndIncrement());
        t.setDaemon(daemon);
        return t;
    }
}
