package com.intercom;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;

public record KeyData(UUID panel, UUID key) {
    public static final int[] COLOR_PALETTE = {
        0xE53935, 0xFB8C00, 0xFDD835, 0x7CB342,
        0x00897B, 0x00ACC1, 0x29B6F6, 0x3949AB,
        0x8E24AA, 0xD81B60, 0xF06292, 0xFF7043,
        0xFFB300, 0x26A69A, 0x66BB6A, 0x5C6BC0
    };

    public static final Codec<KeyData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
        UUIDUtil.CODEC.fieldOf("panel").forGetter(KeyData::panel),
        UUIDUtil.CODEC.fieldOf("key").forGetter(KeyData::key)
    ).apply(instance, KeyData::new));

    public static final StreamCodec<FriendlyByteBuf, KeyData> STREAM_CODEC = StreamCodec.composite(
        UUIDUtil.STREAM_CODEC, KeyData::panel,
        UUIDUtil.STREAM_CODEC, KeyData::key,
        KeyData::new
    );

    public static int colorIndex(UUID panel) {
        return Math.floorMod(panel.hashCode(), COLOR_PALETTE.length);
    }

    public static int colorHex(UUID panel) {
        return COLOR_PALETTE[colorIndex(panel)];
    }

    public static String shortId(UUID panel) {
        return String.format("%04X", (int) (panel.getMostSignificantBits() & 0xFFFFL));
    }
}
