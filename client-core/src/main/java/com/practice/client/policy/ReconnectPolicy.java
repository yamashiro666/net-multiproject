package com.practice.client.policy;

import java.time.Duration;

public interface ReconnectPolicy {
    Duration nextDelay(int attempt);
    default void reset() {}
}
