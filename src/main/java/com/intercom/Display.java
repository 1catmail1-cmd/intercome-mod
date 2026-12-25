package com.intercom;

import java.util.Locale;
import net.minecraft.util.StringRepresentable;

public enum Display implements StringRepresentable {
    IDLE, OPEN, ERR, WAIT;

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }
}
