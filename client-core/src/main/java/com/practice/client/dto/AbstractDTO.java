package com.practice.client.dto;

public abstract class AbstractDTO<T> {
    private T dto;
    public void setDTO(T dto){ this.dto = dto; }
    public T getDTO(){ return this.dto; }
}
