package com.xiaohe66.mc.meteor.lotus.util;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import meteordevelopment.meteorclient.MeteorClient;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class PosUtils {
    private static final Logger LOGGER = LoggerFactory.getLogger(PosUtils.class);

    public static void printPlayerDiff(BlockPos blockPos, LocalPlayer player) {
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
        BlockState blockState = MeteorClient.mc.level.getBlockState(blockPos);
        if (!(blockState.getBlock() instanceof ChestBlock)) {
            return Collections.singletonList(blockPos);
        }
        ArrayList<BlockPos> posList = new ArrayList<>(2);
        posList.add(blockPos);
        ChestType chestType = blockState.getValue(ChestBlock.TYPE);
        if (chestType != ChestType.SINGLE) {
            Direction facing = blockState.getValue(ChestBlock.FACING);
            Direction offsetDirection = chestType == ChestType.LEFT ? facing.getClockWise() : facing.getCounterClockWise();
            BlockPos otherPos = blockPos.relative(offsetDirection);
            BlockState otherState = MeteorClient.mc.level.getBlockState(otherPos);
            if (otherState.getBlock() instanceof ChestBlock && otherState.getValue(ChestBlock.FACING) == facing) {
                posList.add(otherPos);
            }
        }
        return posList;
    }
}
