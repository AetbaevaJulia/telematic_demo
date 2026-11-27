package com.example.model;

public enum PacketType {
    B("#B#"),
    AB("#AB#");

    private final String prefix;

    PacketType(String prefix) {
        this.prefix = prefix;
    }

    public String getPrefix() {
        return prefix;
    }

    public static PacketType fromPrefix(String prefix) {
        if (prefix == null) {
            throw new IllegalArgumentException("Префикс пакета не может быть null");
        }
        for (PacketType type : values()) {
            if (type.prefix.equals(prefix)) {
                return type;
            }
        }
        throw new IllegalArgumentException("Неизвестный тип пакета: " + prefix);
    }
}