package com.intercom;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;

/** panel = intercom the fob belongs to; key = entry in that panel's key list (wipeable). */
public record KeyData(UUID panel, UUID key) {
    public static final Codec<KeyData> CODEC = RecordCodecBuilder.create(i -> i.group(
            UUIDUtil.CODEC.fieldOf("panel").forGetter(KeyData::panel),
            UUIDUtil.CODEC.fieldOf("key").forGetter(KeyData::key)
    ).apply(i, KeyData::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, KeyData> STREAM_CODEC = StreamCodec.composite(
            UUIDUtil.STREAM_CODEC, KeyData::panel,
            UUIDUtil.STREAM_CODEC, KeyData::key,
            KeyData::new);
}
