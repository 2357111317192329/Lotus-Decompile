package com.xiaohe66.mc.meteor.lotus.modules.spiral;

import com.xiaohe66.mc.meteor.lotus.modules.MosquitoCoilScan;
import com.xiaohe66.mc.meteor.lotus.util.HeInvUtils;

import meteordevelopment.meteorclient.utils.player.ChatUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public class Pitch40Controller {
    private static final float INIT_PITCH = 37.72F;
    private static final float MIN_PITCH = -54.77F;
    private static final float ASCEND_STEP = 0.9F;
    private static final float DESCEND_STEP = 5.45F;
    private static final float ASCEND_JITTER = 0.5F;
    private static final float DESCEND_JITTER = 1.0F;
    private final Minecraft mc = Minecraft.getInstance();
    private final MosquitoCoilScan scan;
    private float currentPitch = 37.72F;
    private volatile boolean ascending = true;
    private volatile double heightLimit;
    private long lastFireworkTime;
    private boolean needClimb;

    public Pitch40Controller(MosquitoCoilScan scan) {
        this.scan = scan;
    }

    public void start() {
        this.currentPitch = 37.72F;
        this.heightLimit = this.mc.player.getY();
        this.needClimb = true;
        this.ascending = false;
    }

    public void tick() {
        double playerY = this.mc.player.getY();
        if (this.ascending && playerY < this.getDiveThreshold()) {
            this.ascending = false;
        }
        if (playerY < this.scan.minHeight.get()) {
            this.needClimb = true;
        }
        if (this.ascending) {
            if (this.currentPitch < 37.72F) {
                this.currentPitch += this.withJitter(0.9F, 0.5F);
            }
        } else {
            if (this.currentPitch > -54.77F) {
                this.currentPitch -= this.withJitter(5.45F, 1.0F);
                if (this.currentPitch < -54.77F) {
                    this.currentPitch = -54.77F;
                }
            }
            if (this.currentPitch <= -54.77F) {
                if (this.needClimb) {
                    if (this.mc.player.getDeltaMovement().y < 1.0) {
                        if (playerY > this.scan.minHeight.get() + this.scan.heightRange.get()) {
                            this.needClimb = false;
                            this.heightLimit = playerY;
                            this.ascending = true;
                            ChatUtils.warning("调整高度上限 : %.1f", this.heightLimit);
                        } else {
                            this.launchFirework();
                        }
                    }
                } else {
                    this.ascending = true;
                }
            }
        }
        this.mc.player.setXRot(this.currentPitch);
    }

    public void launchFirework() {
        long now = System.currentTimeMillis();
        if (now - this.lastFireworkTime <= 2000L) {
            return;
        }
        if (!this.hasFirework()) {
            return;
        }
        ChatUtils.warning("使用烟花拉升高度 : %.1f", this.mc.player.getY());
        this.lastFireworkTime = now;
        this.mc.gameMode.useItem(this.mc.player, InteractionHand.MAIN_HAND);
    }

    private boolean hasFirework() {
        ItemStack mainHandStack = this.mc.player.getMainHandItem();
        if (mainHandStack.getItem() == Items.FIREWORK_ROCKET) {
            return true;
        }
        int slot = this.findFireworkSlot();
        if (slot == -1) {
            ChatUtils.warning("缺少烟花火箭");
        } else {
            HeInvUtils.swapTo(slot);
        }
        return false;
    }

    private int findFireworkSlot() {
        for (int slot = 0; slot < 9; slot++) {
            ItemStack stack = this.mc.player.getInventory().getItem(slot);
            if (stack.getItem() == Items.FIREWORK_ROCKET) {
                return slot;
            }
        }
        for (int slot = 9; slot < 36; slot++) {
            ItemStack stack = this.mc.player.getInventory().getItem(slot);
            if (stack.getItem() == Items.FIREWORK_ROCKET) {
                return slot;
            }
        }
        return -1;
    }

    public double getDiveThreshold() {
        return this.heightLimit - this.scan.heightRange.get();
    }

    private float withJitter(float base, float jitter) {
        return (float) (base + jitter * (Math.random() - 0.5));
    }

    public double getHeightLimit() {
        return this.heightLimit;
    }
}
