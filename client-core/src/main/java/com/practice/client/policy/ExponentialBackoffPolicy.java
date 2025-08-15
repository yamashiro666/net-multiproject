package com.practice.client.policy;

import java.time.Duration;
import java.util.concurrent.ThreadLocalRandom;

public class ExponentialBackoffPolicy implements ReconnectPolicy {
    private final Duration initial;
    private final Duration max;
    private final double factor;
    private final long jitterMillis;

    public ExponentialBackoffPolicy(Duration initial, Duration max, double factor, long jitterMillis) {
        this.initial = initial;
        this.max = max;
        this.factor = factor;
        this.jitterMillis = jitterMillis;
    }

    @Override
    public Duration nextDelay(int attempt) {
        double pow = Math.pow(factor, Math.max(0, attempt - 1));
        long base = (long) Math.min(max.toMillis(), initial.toMillis() * pow);
        long jitter = ThreadLocalRandom.current().nextLong(-jitterMillis, jitterMillis + 1);
        return Duration.ofMillis(Math.max(0, base + jitter));
    }
}
