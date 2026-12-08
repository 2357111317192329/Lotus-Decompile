package com.xiaohe66.mc.meteor.lotus.modules;

import com.xiaohe66.mc.meteor.lotus.util.LotusUtils;

import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.EnumSetting;
import meteordevelopment.meteorclient.settings.IntSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.utils.Utils;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.OminousBottleAmplifierComponent;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

public class RaidHelper extends BaseModule {
    private static final int MAX_PREPARE_TICKS = 10;
    private static final int MAX_LEAD_TICKS = 32;
    private static final int MAX_DRINK_TICKS = 52;
    private static final int DRINK_START_TICKS = 8;
    private final Setting<RaidHelperMode> mode = this.sgGeneral.add(new EnumSetting.Builder<RaidHelperMode>()
        .name("模式")
        .description("周期模式: 按固定tick周期喝药; 检测Buff模式: 在<袭击之兆>消失前喝药; 一直喝: 背包里有药就连续喝")
        .defaultValue(RaidHelperMode.CYCLE)
        .build());
    private final Setting<Integer> cycleTicks = this.sgGeneral.add(new IntSetting.Builder()
        .name("周期(tick)")
        .description("从开始喝药到下次开始喝药的tick数")
        .defaultValue(610)
        .range(100, 2400)
        .sliderRange(400, 1000)
        .visible(() -> this.mode.get() == RaidHelperMode.CYCLE)
        .build());
    private final Setting<Integer> potionLeadTime = this.sgGeneral.add(new IntSetting.Builder()
        .name("喝药提前量")
        .description("在<袭击之兆>消失的多少tick前喝药")
        .defaultValue(30)
        .range(0, 600)
        .sliderRange(0, 100)
        .visible(() -> this.mode.get() == RaidHelperMode.BUFF)
        .build());
    private final Setting<Boolean> keepOneBottle = this.sgGeneral.add(new BoolSetting.Builder()
        .name("保留一瓶")
        .description("当药快喝完时, 至少保留一瓶")
        .defaultValue(true)
        .visible(() -> this.mode.get() != RaidHelperMode.ALWAYS)
        .build());
    private final Setting<Integer> minPotionLevel = this.sgGeneral.add(new IntSetting.Builder()
        .name("最低药等级")
        .description("只使用不低于该等级的不详之瓶(I~V)")
        .defaultValue(2)
        .range(1, 5)
        .sliderRange(1, 5)
        .build());
    private final Setting<Integer> maxPotionLevel = this.sgGeneral.add(new IntSetting.Builder()
        .name("最高药等级")
        .description("只使用不高于该等级的不详之瓶(I~V)")
        .defaultValue(4)
        .range(1, 5)
        .sliderRange(1, 5)
        .build());
    private final Setting<Boolean> potionTimer = this.sgGeneral.add(new BoolSetting.Builder()
        .name("喝药计时")
        .description("是否输出喝药计时")
        .defaultValue(true)
        .build());
    public boolean drinking;
    private int tickCount;
    private int drinkStartTick = -1;
    private int nextDrinkTick = -1;
    private int switchStartTick = -1;
    private int switchTicks = 2;
    private boolean useItemStarted;
    private int initialBottleCount = -1;
    private boolean noBottleWarned;

    public RaidHelper() {
        super("A袭击助手", "挂机袭击塔使用。定时从背包里拿药、自动喝药后开启杀戮光环", -1);
    }

    public void onActivate() {
        this.drinking = false;
        this.useItemStarted = false;
        this.tickCount = 0;
        this.drinkStartTick = -1;
        this.switchStartTick = -1;
        this.initialBottleCount = -1;
        this.noBottleWarned = false;
        this.setPressed(false);
        if (this.mode.get() == RaidHelperMode.CYCLE) {
            this.nextDrinkTick = 0;
        } else if (this.mode.get() == RaidHelperMode.BUFF) {
            this.nextDrinkTick = -1;
            if (!this.isOmenExpiringSoon()) {
                LotusUtils.enableKillAura();
            }
        } else {
            this.nextDrinkTick = -1;
        }
    }

    @EventHandler(priority = -100)
    private void onTick(TickEvent.Pre event) {
        if (!this.isReady()) {
            return;
        }

        this.tickCount++;

        if (this.drinking) {
            this.tickDrinking();
        } else if (this.mode.get() == RaidHelperMode.CYCLE) {
            this.tickCycleMode();
        } else if (this.mode.get() == RaidHelperMode.BUFF) {
            this.tickBuffMode();
        } else {
            this.tickAlwaysMode();
        }
    }

    private void tickCycleMode() {
        if (this.nextDrinkTick < 0) {
            this.nextDrinkTick = this.tickCount;
        }

        int remaining = this.nextDrinkTick - this.tickCount;
        if (remaining > this.getPrepareTicks()) {
            this.logCycleCountdown(remaining);
        } else {
            LotusUtils.disableKillAura();
            if (this.tryPrepareDrink() && remaining <= 0) {
                this.startDrinking();
            }
        }
    }

    private void tickBuffMode() {
        if (this.hasBadOmen()) {
            return;
        }

        int duration = this.getRaidOmenDuration();
        int leadTime = this.potionLeadTime.get();
        if (duration >= leadTime + this.getPrepareTicks()) {
            this.logOmenCountdown(duration);
        } else {
            LotusUtils.disableKillAura();
            if (this.tryPrepareDrink() && duration < leadTime) {
                this.startDrinking();
            }
        }
    }

    private void tickAlwaysMode() {
        LotusUtils.disableKillAura();
        if (!this.hasAnyBottle()) {
            if (!this.noBottleWarned) {
                this.noBottleWarned = true;
                this.info("没有不详之瓶, 等待捡取");
            }
        } else {
            this.noBottleWarned = false;
            if (this.tryPrepareDrink()) {
                this.startDrinking();
            }
        }
    }

    private void tickDrinking() {
        if (this.isDrinkFinished()) {
            this.finishDrinking();
            return;
        }

        int elapsed = this.tickCount - this.drinkStartTick;
        if (this.mc.player.isUsingItem()) {
            this.useItemStarted = true;
            if (elapsed > MAX_DRINK_TICKS) {
                this.warning("喝药超时(" + elapsed + "tick), 放弃本次喝药");
                this.finishDrinking();
            }
        } else if (!this.useItemStarted) {
            if (elapsed <= DRINK_START_TICKS) {
                if (!this.isBottleInMainHand()) {
                    this.tryPrepareDrink();
                } else {
                    this.setPressed(true);
                    Utils.rightClick();
                }
            } else {
                this.warning("喝药未能开始, 放弃本次喝药");
                this.finishDrinking();
            }
        } else {
            this.finishDrinking();
        }
    }

    private void startDrinking() {
        LotusUtils.disableKillAura();
        ItemStack stack = this.mc.player.getMainHandStack();
        if (!this.isUsableBottle(stack)) {
            this.warning("状态异常, 药不在主手上");
            return;
        }

        this.drinkStartTick = this.tickCount;
        this.initialBottleCount = stack.getCount();
        this.useItemStarted = false;
        this.drinking = true;
        this.setPressed(true);
        if (!this.mc.player.isUsingItem()) {
            Utils.rightClick();
        }

        this.info("开始喝药");
    }

    private void finishDrinking() {
        int drinkTick = this.drinkStartTick;
        this.resetDrinking();
        this.info("喝药结束");
        if (this.mode.get() == RaidHelperMode.CYCLE) {
            this.nextDrinkTick = drinkTick + this.cycleTicks.get();
            if (this.nextDrinkTick <= this.tickCount) {
                this.nextDrinkTick = this.tickCount + 1;
            }
        }

        if (this.mode.get() != RaidHelperMode.ALWAYS) {
            LotusUtils.enableKillAura();
        }
    }

    private boolean isDrinkFinished() {
        if (this.initialBottleCount < 0) {
            return false;
        }

        ItemStack stack = this.mc.player.getMainHandStack();
        if (stack.isEmpty()) {
            return true;
        }

        return stack.getItem() != Items.OMINOUS_BOTTLE || stack.getCount() < this.initialBottleCount;
    }

    private boolean tryPrepareDrink() {
        if (this.isBottleInMainHand()) {
            this.switchStartTick = -1;
            return true;
        }

        if (this.switchStartTick < 0) {
            this.switchStartTick = this.tickCount;
        }

        if (!this.ensureBestBottleInMainHand()) {
            return false;
        }

        int waited = this.tickCount - this.switchStartTick;
        if (waited >= 0 && waited <= MAX_PREPARE_TICKS) {
            this.switchTicks = waited;
        }

        this.switchStartTick = -1;
        return true;
    }

    private int getPrepareTicks() {
        return Math.min(this.switchTicks + 1, MAX_PREPARE_TICKS);
    }

    private void logCycleCountdown(int remaining) {
        if (this.potionTimer.get() && remaining % 100 == 0) {
            this.info("距离下次喝药 : " + remaining + " tick");
        }
    }

    private void logOmenCountdown(int remaining) {
        if (this.potionTimer.get() && remaining >= 0 && remaining % 100 == 0) {
            this.info("袭击之兆剩余 : " + remaining + " tick");
        }
    }

    private boolean ensureBestBottleInMainHand() {
        int level = this.getBestBottleLevel();
        if (level < 0) {
            this.error("缺少<不详之瓶>");
            this.toggle();
            return false;
        }

        return this.ensureItemInMainHand(stack -> this.isUsableBottle(stack) && getBottleLevel(stack) == level, "缺少<不详之瓶>");
    }

    private boolean isBottleInMainHand() {
        return this.isUsableBottle(this.mc.player.getMainHandStack());
    }

    private boolean hasAnyBottle() {
        return this.getBestBottleLevel() >= 0;
    }

    private boolean shouldKeepOneBottle() {
        return this.keepOneBottle.get() && this.mode.get() != RaidHelperMode.ALWAYS;
    }

    private int getBestBottleLevel() {
        int[] counts = new int[6];
        PlayerInventory inventory = this.getPlayerInventory();
        int size = this.getPlayerMainSize();

        for (int slot = 0; slot < size; slot++) {
            ItemStack stack = inventory.getStack(slot);
            if (this.isUsableBottle(stack)) {
                counts[getBottleLevel(stack)] += stack.getCount();
            }
        }

        int bestLevel = -1;
        int bestCount = 0;

        for (int level = this.minPotionLevel.get(); level <= this.maxPotionLevel.get(); level++) {
            if (counts[level] > bestCount) {
                bestCount = counts[level];
                bestLevel = level;
            }
        }

        return bestLevel;
    }

    private static int getBottleLevel(ItemStack stack) {
        OminousBottleAmplifierComponent component = stack.get(DataComponentTypes.OMINOUS_BOTTLE_AMPLIFIER);
        return component == null ? -1 : component.value() + 1;
    }

    private boolean isUsableBottle(ItemStack stack) {
        if (stack.getItem() != Items.OMINOUS_BOTTLE) {
            return false;
        }

        int level = getBottleLevel(stack);
        return level >= this.minPotionLevel.get()
            && level <= this.maxPotionLevel.get()
            && (!this.shouldKeepOneBottle() || stack.getCount() > 1);
    }

    private void resetDrinking() {
        this.setPressed(false);
        this.drinking = false;
        this.useItemStarted = false;
        this.initialBottleCount = -1;
    }

    private void setPressed(boolean pressed) {
        this.mc.options.useKey.setPressed(pressed);
    }

    private boolean isOmenExpiringSoon() {
        return !this.hasBadOmen() && this.getRaidOmenDuration() < this.potionLeadTime.get();
    }

    private int getRaidOmenDuration() {
        for (StatusEffectInstance effect : this.mc.player.getStatusEffects()) {
            if (effect.getEffectType() == StatusEffects.RAID_OMEN) {
                int duration = effect.getDuration();
                return duration < 0 ? Integer.MAX_VALUE : duration;
            }
        }

        return -1;
    }

    private boolean hasBadOmen() {
        for (StatusEffectInstance effect : this.mc.player.getStatusEffects()) {
            if (effect.getEffectType() == StatusEffects.BAD_OMEN) {
                return true;
            }
        }

        return false;
    }

    public void onDeactivate() {
        this.resetDrinking();
        if (this.mode.get() != RaidHelperMode.ALWAYS) {
            LotusUtils.disableKillAura();
        }
    }
}
