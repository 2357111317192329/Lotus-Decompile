package com.xiaohe66.mc.meteor.lotus.util;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import meteordevelopment.meteorclient.MeteorClient;
import net.minecraft.block.BlockState;
import net.minecraft.block.ChestBlock;
import net.minecraft.block.enums.ChestType;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class PosUtils {
    private static final Logger LOGGER = LoggerFactory.getLogger(PosUtils.class);

    public static void printPlayerDiff(BlockPos blockPos, ClientPlayerEntity player) {
        double xDiff = blockPos.getX() - player.getX();
        double yDiff = blockPos.getY() - player.getY();
        double zDiff = blockPos.getZ() - player.getZ();
        LOGGER.info(
            "[{},{},{}] - [{},{},{}] = [{},{},{}]",
            new Object[]{
                blockPos.getX(),
                blockPos.getY(),
                blockPos.getZ(),
                String.format("%.2f", player.getX()),
                String.format("%.2f", player.getY()),
                String.format("%.2f", player.getZ()),
                String.format("%.2f", xDiff),
                String.format("%.2f", yDiff),
                String.format("%.2f", zDiff)
            }
        );
    }

    public static List<BlockPos> getChestPositions(BlockPos blockPos) {
        BlockState blockState = MeteorClient.mc.world.getBlockState(blockPos);
        if (!(blockState.getBlock() instanceof ChestBlock)) {
            return Collections.singletonList(blockPos);
        }
        ArrayList<BlockPos> posList = new ArrayList<>(2);
        posList.add(blockPos);
        ChestType chestType = blockState.get(ChestBlock.CHEST_TYPE);
        if (chestType != ChestType.SINGLE) {
            Direction facing = blockState.get(ChestBlock.FACING);
            Direction offsetDirection = chestType == ChestType.LEFT ? facing.rotateYClockwise() : facing.rotateYCounterclockwise();
            BlockPos otherPos = blockPos.offset(offsetDirection);
            BlockState otherState = MeteorClient.mc.world.getBlockState(otherPos);
            if (otherState.getBlock() instanceof ChestBlock && otherState.get(ChestBlock.FACING) == facing) {
                posList.add(otherPos);
            }
        }
        return posList;
    }
}
