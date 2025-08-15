package com.practice.client.dto;

public class UdpDTO extends AbstractDTO<String> {
    String data;
    @Override public void setDTO(String data) { this.data = data; }
    @Override public String getDTO() { return this.data; }
}
