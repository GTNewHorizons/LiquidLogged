package com.gtnewhorizons.liquidlogged.internal.flow;

final class FlowLevels {

    private FlowLevels() {}

    static int step(boolean lava, boolean hellWorld) {
        return lava && !hellWorld ? 2 : 1;
    }

    static int fromSide(int level, int step) {
        return level >= 8 ? 1 : level + step;
    }

    static boolean stronger(int old, int level, boolean vanilla) {
        if (old == 0) return false;
        if (vanilla && (level >= 8) != (old >= 8)) return level >= 8;
        return level < old;
    }

    static int classic(int level, int quanta) {
        return level >= 0 && level + 1 < quanta ? level + 1 : -1;
    }
}
