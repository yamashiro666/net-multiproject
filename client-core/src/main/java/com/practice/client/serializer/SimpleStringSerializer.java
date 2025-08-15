package com.practice.client.serializer;

import com.practice.client.dto.AbstractDTO;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

public class SimpleStringSerializer<T extends AbstractDTO<?>> implements MessageSerializer<T> {
    @Override public byte[] serialize(T dto) throws IOException {
        Object v = dto.getDTO();
        String s = v == null ? "" : String.valueOf(v);
        return (s + "\n").getBytes(StandardCharsets.UTF_8);
    }
}
