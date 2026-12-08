package com.xiaohe66.mc.meteor.lotus.bo;

import com.google.gson.annotations.SerializedName;
import java.io.IOException;
import java.io.Writer;
import java.util.Objects;

public class BlockPosBo {
    @SerializedName("a")
    public int x;
    @SerializedName("b")
    public int y;
    @SerializedName("c")
    public int z;

    public BlockPosBo(int x, int y, int z) {
        this.x = x;
        this.y = y;
        this.z = z;
    }

    public void write(Writer writer) throws IOException {
        writer.write(this.x + "," + this.y + "," + this.z + "\n");
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        } else {
            return !(other instanceof BlockPosBo blockPosBo) ? false : this.x == blockPosBo.x && this.y == blockPosBo.y && this.z == blockPosBo.z;
        }
    }

    @Override
    public int hashCode() {
        return Objects.hash(this.x, this.y, this.z);
    }
}
