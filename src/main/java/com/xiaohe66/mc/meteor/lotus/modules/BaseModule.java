package com.xiaohe66.mc.meteor.lotus.modules;

import com.xiaohe66.mc.meteor.lotus.modules.step.Step;
import com.xiaohe66.mc.meteor.lotus.modules.step.Steps;
import com.xiaohe66.mc.meteor.lotus.util.Const;
import com.xiaohe66.mc.meteor.lotus.util.HeBlockUtils;
import com.xiaohe66.mc.meteor.lotus.util.HeInvUtils;
import com.xiaohe66.mc.meteor.lotus.util.HeItemUtils;
import com.xiaohe66.mc.meteor.lotus.util.HeRotationUtils;
import com.xiaohe66.mc.meteor.lotus.util.LotusUtils;
import com.xiaohe66.mc.meteor.lotus.util.ShulkerBoxReader;

import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;
import meteordevelopment.meteorclient.settings.IntSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.player.FindItemResult;
import meteordevelopment.meteorclient.utils.player.InvUtils;
import meteordevelopment.meteorclient.utils.world.BlockUtils;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.entity.projectile.ProjectileUtil;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.GenericContainerScreenHandler;
import net.minecraft.screen.PlayerScreenHandler;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.ShulkerBoxScreenHandler;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.Vec3i;

public abstract class BaseModule extends Module {
    private static final long OPEN_TIMEOUT_MILLIS = 2000L;

    protected final SettingGroup sgGeneral = this.settings.getDefaultGroup();
    public final Setting<Integer> delay;
    private int delayTimer;
    private int curPlayerSlot;
    private int curScreenSlot;
    private Step openStatus = Steps.IDLE;
    private long lastOpenTime = 0L;
    private BlockPos lastBlockPos;

    public BaseModule(String name, String description) {
        this(name, description, 5);
    }

    public BaseModule(String name, String description, int defaultDelay) {
        this(name, description, defaultDelay, 40);
    }

    public BaseModule(String name, String description, int defaultDelay, int max) {
        super(Const.CATEGORY, name, description);
        boolean visible = defaultDelay >= 0;
        this.delay = sgGeneral.add(new IntSetting.Builder()
            .name("延迟")
            .min(0)
            .sliderMax(max)
            .defaultValue(defaultDelay)
            .visible(() -> visible)
            .build());
    }

    protected boolean checkAndDecrement() {
        if (this.delayTimer > 0) {
            this.delayTimer--;
            return false;
        }
        return true;
    }

    protected PlayerInventory getPlayerInventory() {
        return this.mc.player.getInventory();
    }

    protected ItemStack getItemStack(int slot) {
        return this.getPlayerInventory().getStack(slot);
    }

    protected ItemStack getItemStackBySlotId(int slotId) {
        ScreenHandler screenHandler = this.mc.player.currentScreenHandler;
        return screenHandler.getSlot(slotId).getStack();
    }

    protected ItemStack findPlayerStack(Predicate<ItemStack> predicate) {
        ItemStack result = this.findPlayerStackByFunction(stack -> predicate.test(stack) ? stack.copy() : null);
        return result == null ? ItemStack.EMPTY : result;
    }

    protected ItemStack findPlayerStackSkipLocked(Predicate<ItemStack> predicate) {
        return this.findPlayerStack(stack -> !LotusUtils.isLockedSlot(this.curPlayerSlot) && predicate.test(stack));
    }

    protected <T> T findPlayerStackByFunction(Function<ItemStack, T> function) {
        int size = this.getPlayerMainSize();
        if (size <= 0) {
            return null;
        }
        for (int i = 0; i < size; i++) {
            this.curPlayerSlot = (this.curPlayerSlot + 1) % size;
            ItemStack stack = this.getItemStack(this.curPlayerSlot);
            if (!stack.isEmpty()) {
                T result = function.apply(stack);
                if (result != null) {
                    return result;
                }
            }
        }
        return null;
    }

    protected ShulkerBoxReader findShulkerInPlayer(Predicate<ShulkerBoxReader> predicate) {
        return this.findPlayerStackByFunction(stack -> {
            if (HeItemUtils.isShulkerBox(stack.getItem())) {
                ShulkerBoxReader reader = new ShulkerBoxReader(stack);
                if (predicate.test(reader)) {
                    return reader;
                }
            }
            return null;
        });
    }

    protected ItemStack nextScreenStack(Predicate<ItemStack> predicate) {
        ItemStack result = this.findScreenStackByFunction(stack -> predicate.test(stack) ? stack.copy() : null);
        return result == null ? ItemStack.EMPTY : result;
    }

    protected <T> T findScreenStackByFunction(Function<ItemStack, T> function) {
        ScreenHandler screenHandler = this.mc.player.currentScreenHandler;
        int size = this.getScreenMainSize();
        if (size <= 0) {
            return null;
        }
        for (int i = 0; i < size; i++) {
            this.curScreenSlot = (this.curScreenSlot + 1) % size;
            ItemStack stack = screenHandler.getSlot(this.curScreenSlot).getStack();
            if (!stack.isEmpty()) {
                T result = function.apply(stack);
                if (result != null) {
                    return result;
                }
            }
        }
        return null;
    }

    protected ShulkerBoxReader findShulkerInScreen(Predicate<ShulkerBoxReader> predicate) {
        return this.findScreenStackByFunction(stack -> {
            if (HeItemUtils.isShulkerBox(stack.getItem())) {
                ShulkerBoxReader reader = new ShulkerBoxReader(stack);
                if (predicate.test(reader)) {
                    return reader;
                }
            }
            return null;
        });
    }

    protected boolean hasScreenFull() {
        ScreenHandler screenHandler = this.mc.player.currentScreenHandler;
        int size = this.getScreenMainSize();
        for (int i = 0; i < size; i++) {
            ItemStack stack = screenHandler.getSlot(i).getStack();
            if (stack.isEmpty()) {
                return false;
            }
        }
        return true;
    }

    protected void openChest(BlockPos blockPos, Consumer<ScreenHandler> consumer) {
        this.openKit(blockPos, null, consumer);
    }

    protected void openKit(BlockPos blockPos, Direction direction, Consumer<ScreenHandler> consumer) {
        ScreenHandler screenHandler = this.mc.player.currentScreenHandler;
        if (screenHandler instanceof PlayerScreenHandler || !blockPos.equals(this.lastBlockPos)) {
            this.tryRotateAndOpen(blockPos, direction);
        } else if (!(screenHandler instanceof GenericContainerScreenHandler) && !(screenHandler instanceof ShulkerBoxScreenHandler)) {
            this.openStatus = Steps.IDLE;
            HeInvUtils.closeCurScreen();
            this.warning("打开的容器错误");
            this.setDelay();
        } else {
            if (screenHandler.getRevision() <= 0) {
                if (System.currentTimeMillis() - this.lastOpenTime > OPEN_TIMEOUT_MILLIS) {
                    this.warning("容器内容未同步, 重新打开");
                    this.openStatus = Steps.IDLE;
                    this.lastBlockPos = null;
                    HeInvUtils.closeCurScreen();
                }
                this.setDelay();
                return;
            }
            this.openStatus = Steps.IDLE;
            consumer.accept(screenHandler);
        }
    }

    protected void rotateAndOpen(BlockPos blockPos) {
        this.rotateAndOpen(blockPos, null);
    }

    protected void rotateAndOpen(BlockPos blockPos, Direction direction) {
        Direction finalDirection = direction == null ? BlockUtils.getDirection(blockPos) : direction;
        Vec3i vector = finalDirection.getVector();
        double offset = 0.45;
        Vec3d lookPos = new Vec3d(blockPos.getX() + 0.5 + vector.getX() * offset, blockPos.getY() + 0.5 + vector.getY() * offset, blockPos.getZ() + 0.5 + vector.getZ() * offset);
        HeRotationUtils.rotate(lookPos, () -> HeBlockUtils.open(blockPos, finalDirection, lookPos));
    }

    private void tryRotateAndOpen(BlockPos blockPos, Direction direction) {
        long now = System.currentTimeMillis();
        if (this.openStatus != Steps.IDLE && now - this.lastOpenTime <= 1000L) {
            this.warning("打开没有反应...");
        } else {
            if (direction == null) {
                HeBlockUtils.open(blockPos);
            } else {
                HeBlockUtils.open(blockPos, direction);
            }
            this.openStatus = Steps.OPENING;
            this.lastOpenTime = now;
            this.lastBlockPos = new BlockPos(blockPos);
        }
        this.setDelay();
    }

    protected void rotateAndOpenWithOffset(BlockPos blockPos, Direction direction) {
        Vec3d lookPos;
        if (direction == Direction.UP) {
            double playerX = this.mc.player.getX();
            double playerZ = this.mc.player.getZ();
            double blockX = blockPos.getX() + 0.5;
            double blockZ = blockPos.getZ() + 0.5;
            double dx = Math.abs(playerX - blockX);
            double dz = Math.abs(playerZ - blockZ);
            double offset = 0.4;
            double xOffset = 0.5;
            double zOffset = 0.5;
            if (dx > dz) {
                xOffset = playerX > blockX ? 0.5 + offset : 0.5 - offset;
            } else {
                zOffset = playerZ > blockZ ? 0.5 + offset : 0.5 - offset;
            }
            double yPos = blockPos.getY() + 0.95;
            lookPos = new Vec3d(blockPos.getX() + xOffset, yPos, blockPos.getZ() + zOffset);
        } else {
            Vec3i vector = direction.getVector();
            double offset = 0.5;
            lookPos = new Vec3d(blockPos.getX() + 0.5 + vector.getX() * offset, blockPos.getY() + 0.5 + vector.getY() * offset, blockPos.getZ() + 0.5 + vector.getZ() * offset);
        }
        HeRotationUtils.rotate(lookPos, () -> HeBlockUtils.open(blockPos, direction, lookPos));
    }

    protected void interactEntity(Entity entity) {
        Vec3d playerPos = this.mc.player.getEntityPos();
        Vec3d targetPos = entity.getEntityPos();
        EntityHitResult hitResult = ProjectileUtil.raycast(this.mc.player, playerPos, targetPos, entity.getBoundingBox(), Entity::canHit, playerPos.squaredDistanceTo(targetPos));
        if (hitResult == null) {
            HeRotationUtils.keepRotation(entity.getEyePos());
            this.mc.interactionManager.interactEntity(this.mc.player, entity, Hand.MAIN_HAND);
        } else {
            HeRotationUtils.keepRotation(entity.getEyePos());
            ActionResult actionResult = this.mc.interactionManager.interactEntityAtLocation(this.mc.player, entity, hitResult, Hand.MAIN_HAND);
            if (!actionResult.isAccepted()) {
                this.mc.interactionManager.interactEntity(this.mc.player, entity, Hand.MAIN_HAND);
            }
        }
    }

    protected boolean ensureItemInMainHand(Predicate<ItemStack> predicate, String notFoundMessage) {
        FindItemResult findResult = InvUtils.find(predicate);
        if (!findResult.found()) {
            this.error(notFoundMessage);
            this.toggle();
            return false;
        }
        if (!findResult.isMainHand()) {
            HeInvUtils.swapMainHand(findResult.slot(), this.getMainSlot());
            return false;
        }
        return true;
    }

    protected boolean swapToMainHand(Predicate<ItemStack> predicate) {
        FindItemResult findResult = InvUtils.find(predicate);
        if (!findResult.found()) {
            return false;
        }
        if (!findResult.isMainHand()) {
            HeInvUtils.swapMainHand(findResult.slot(), this.getMainSlot());
            return false;
        }
        return true;
    }

    protected int getMainSlot() {
        return HeInvUtils.getMainSlot();
    }

    protected boolean isReady() {
        return this.mc.player != null && this.mc.world != null;
    }

    protected long mcTime() {
        return this.mc.world.getTimeOfDay();
    }

    protected long mcDay() {
        return this.mc.world.getTimeOfDay() / 24000L;
    }

    protected long mcTimeOfDay() {
        return this.mc.world.getTimeOfDay() % 24000L;
    }

    protected void setDelay() {
        this.delayTimer = this.delay.get();
    }

    protected void setDelay(int delay) {
        this.delayTimer = delay;
    }

    public int getDelayTimer() {
        return this.delayTimer;
    }

    public int getPlayerMainSize() {
        return HeInvUtils.getPlayerMainSize();
    }

    public int getScreenMainSize() {
        return HeInvUtils.getScreenMainSize();
    }

    public boolean isContainer(int slotId) {
        return slotId < this.getScreenMainSize();
    }

    public int getFirstEmptySlot() {
        PlayerInventory inventory = this.getPlayerInventory();
        for (int i = 0; i < 36; i++) {
            ItemStack stack = inventory.getStack(i);
            if (stack.isEmpty()) {
                return i;
            }
        }
        return -1;
    }

    public boolean isContainerFull() {
        int size = this.getScreenMainSize();
        ScreenHandler screenHandler = this.mc.player.currentScreenHandler;
        for (int i = 0; i < size; i++) {
            ItemStack stack = screenHandler.getSlot(i).getStack();
            if (stack.isEmpty()) {
                return false;
            }
        }
        return true;
    }

    public boolean isInvFull() {
        int size = this.getPlayerMainSize();
        PlayerInventory inventory = this.getPlayerInventory();
        for (int i = 0; i < size; i++) {
            ItemStack stack = inventory.getStack(i);
            if (stack.isEmpty()) {
                return false;
            }
        }
        return true;
    }

    public void initCurPlayerSlot() {
        this.curPlayerSlot = this.getPlayerMainSize() - 1;
    }

    public int getCurPlayerSlot() {
        return this.curPlayerSlot;
    }

    public void initCurScreenSlot() {
        this.curScreenSlot = this.getScreenMainSize() - 1;
    }

    public int getCurScreenSlot() {
        return this.curScreenSlot;
    }
}
