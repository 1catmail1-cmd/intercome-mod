package com.intercom;

import net.minecraft.util.StringRepresentable;

public enum Display implements StringRepresentable {
    IDLE("idle"),
    OPEN("open"),
    ERR("err"),
    WAIT("wait");

    private final String name;

    Display(String name) {
        this.name = name;
    }

    @Override
    public String getSerializedName() {
        return this.name;
    }
}
