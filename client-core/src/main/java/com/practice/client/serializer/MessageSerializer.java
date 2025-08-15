package com.practice.client.serializer;

import java.io.IOException;
import com.practice.client.dto.AbstractDTO;

public interface MessageSerializer<T extends AbstractDTO<?>> {
    byte[] serialize(T dto) throws IOException;
}
