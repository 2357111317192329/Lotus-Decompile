package com.xiaohe66.mc.meteor.lotus.bo;

import java.util.Objects;
import net.minecraft.util.math.BlockPos;

public class DoublePos {
    private final BlockPos pos1;
    private final BlockPos pos2;

    public DoublePos(BlockPos pos1, BlockPos pos2) {
        if (pos1.compareTo(pos2) > 0) {
            this.pos1 = pos2;
            this.pos2 = pos1;
        } else {
            this.pos1 = pos1;
            this.pos2 = pos2;
        }
    }

    public BlockPos getPos1() {
        return this.pos1;
    }

    public BlockPos getPos2() {
        return this.pos2;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        } else if (other != null && this.getClass() == other.getClass()) {
            DoublePos doublePos = (DoublePos)other;
            return Objects.equals(this.pos1, doublePos.pos1) && Objects.equals(this.pos2, doublePos.pos2);
        } else {
            return false;
        }
    }

    @Override
    public int hashCode() {
        return Objects.hash(this.pos1, this.pos2);
    }
}
