package com.machinera.mhera.power;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.machinera.mhera.energy.graph.EnergyGraph.Ports;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import org.junit.jupiter.api.Test;

final class FeRoomContractTest {
    @Test
    void fractionalGenerationCannotBeSpentOrOverwrittenByInsertingTheLastWholeFe() {
        var device = new FractionalGenerator();
        assertEquals(11200L, device.feStored());
        assertEquals(4799L, device.receiveFe(4800, true));
        assertEquals(11200.5, device.balance);
        assertEquals(4799L, device.receiveFe(4800, false));
        assertEquals(15999.5, device.balance);
        assertEquals(0, device.receiveFe(1, false));
        device.balance = 11200.0;
        assertEquals(4800, device.receiveFe(Long.MAX_VALUE, true));
        assertEquals(4800, device.receiveFe(4800, false));
        assertEquals(16000.0, device.balance);
    }

    private static final class FractionalGenerator implements WorldPowerPort, EuBuffer {
        double balance = 11200.5;

        @Override
        public Reading bufferedEu() {
            return new Reading(balance, 16000);
        }

        @Override
        public double receive(double amount) {
            double n = Math.min(amount, 16000 - balance);
            balance += n;
            return n;
        }

        @Override
        public BlockPos getBlockPos() {
            return BlockPos.ZERO;
        }

        @Override
        public boolean isRemoved() {
            return false;
        }

        @Override
        public boolean ranThisTick(ServerLevel level) {
            return true;
        }

        @Override
        public Ports energyPorts() {
            return new Ports(java.util.Set.of(), java.util.Set.of(), false);
        }
    }
}
