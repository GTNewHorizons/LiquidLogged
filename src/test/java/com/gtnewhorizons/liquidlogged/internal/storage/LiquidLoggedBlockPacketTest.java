package com.gtnewhorizons.liquidlogged.internal.storage;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.network.PacketBuffer;
import net.minecraft.network.play.server.S23PacketBlockChange;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import com.gtnewhorizons.liquidlogged.internal.chunkapi.FluidsDataManager;

import io.netty.buffer.Unpooled;

class LiquidLoggedBlockPacketTest {

    @ParameterizedTest
    @ValueSource(ints = { 0, 3, 9 })
    void carriesSourceAndFlowingLevelsInBlockUpdate(int level) {
        Packet outgoing = new Packet();
        outgoing.liquidlogged$setFluidId(1);
        outgoing.liquidlogged$setFluidLevel(level);
        Packet incoming = new Packet();
        PacketBuffer buffer = new PacketBuffer(Unpooled.buffer());
        try {
            FluidsDataManager.INSTANCE.writeBlockPacketToBuffer(outgoing, buffer);
            FluidsDataManager.INSTANCE.readBlockPacketFromBuffer(incoming, buffer);
            assertEquals(1, incoming.liquidlogged$getFluidId());
            assertEquals(level, incoming.liquidlogged$getFluidLevel());
        } finally {
            buffer.release();
        }
    }

    private static class Packet extends S23PacketBlockChange implements LiquidLoggedBlockPacket {

        private int fluidId;
        private int level;

        @Override
        public int liquidlogged$getFluidId() {
            return fluidId;
        }

        @Override
        public void liquidlogged$setFluidId(int id) {
            fluidId = id;
        }

        @Override
        public int liquidlogged$getFluidLevel() {
            return level;
        }

        @Override
        public void liquidlogged$setFluidLevel(int level) {
            this.level = level;
        }
    }
}
