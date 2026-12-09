package com.xiaohe66.mc.meteor.lotus.modules;

import it.unimi.dsi.fastutil.objects.Object2IntMap;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.EnchantmentListSetting;
import meteordevelopment.meteorclient.settings.IntSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.utils.Utils;
import meteordevelopment.meteorclient.utils.player.InvUtils;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.monster.piglin.Piglin;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;

import java.util.Set;

public class AutoHelmet extends BaseModule {
    private final Setting<Integer> distance = sgGeneral.add(new IntSetting.Builder().name("检测距离").description("检测猪灵的距离。").defaultValue(10).min(1).sliderMax(40).build());
    private final Setting<Integer> minTime = sgGeneral.add(new IntSetting.Builder().name("检测时间-tick").description("检测持续多少时间后开始切换头盔").defaultValue(5).min(1).sliderMax(64).build());
    private final Setting<Boolean> ignoreEmpty = sgGeneral.add(new BoolSetting.Builder().name("忽略空").description("没有穿戴头盔时, 不做切换").defaultValue(true).build());
    private final Setting<Set<ResourceKey<Enchantment>>> avoidedEnchantments = sgGeneral.add(new EnchantmentListSetting.Builder().name("避免的附魔").description("应该避免的附魔.").defaultValue(Enchantments.BINDING_CURSE, Enchantments.FROST_WALKER).build());
    private final Object2IntMap<Holder<Enchantment>> enchantments;
    private long lastPiglinTime;
    private boolean timing;

    public AutoHelmet() {
        super("L自动头盔", "附近有猪灵时自动换上金头盔", 20);
        this.enchantments = new Object2IntOpenHashMap<>();
    }

    @Override
    public void onActivate() {
        this.timing = false;
    }

    @EventHandler
    private void onPreTick(TickEvent.Pre event) {
        if (!this.isReady()) {
            return;
        }
        if (!this.checkAndDecrement()) {
            return;
        }
        ItemStack headStack = this.mc.player.getItemBySlot(EquipmentSlot.HEAD);
        Utils.getEnchantments(headStack, this.enchantments);
        if (this.enchantments.containsKey(Enchantments.BINDING_CURSE)) {
            return;
        }
        boolean needGold = this.needGold();
        Item headItem = headStack.getItem();
        if (needGold) {
            if (headItem == Items.GOLDEN_HELMET) {
                return;
            }
            if (!this.timing) {
                this.timing = true;
                this.lastPiglinTime = this.mcTime();
                return;
            }
            ItemStack targetStack = this.findPlayerStack(stack -> stack.getItem() == Items.GOLDEN_HELMET && !this.hasAvoidedEnchantment());
            if (targetStack.isEmpty()) {
                targetStack = this.findPlayerStack(stack -> (stack.getItem() == Items.DIAMOND_HELMET || stack.getItem() == Items.NETHERITE_HELMET) && !this.hasAvoidedEnchantment());
            }
            if (!targetStack.isEmpty() && headItem != targetStack.getItem() && this.lastPiglinTime + this.minTime.get() < this.mcTime()) {
                if (this.ignoreEmpty.get() && headItem == Items.AIR) {
                    return;
                }
                this.swap(this.getCurPlayerSlot(), 3);
                this.setDelay();
            }
        } else {
            this.timing = false;
            if (headItem == Items.DIAMOND_HELMET || headItem == Items.NETHERITE_HELMET) {
                return;
            }
            ItemStack targetStack = this.findPlayerStack(stack -> (stack.getItem() == Items.DIAMOND_HELMET || stack.getItem() == Items.NETHERITE_HELMET) && !this.hasAvoidedEnchantment());
            if (!targetStack.isEmpty() && headItem != targetStack.getItem()) {
                if (this.ignoreEmpty.get() && headItem == Items.AIR) {
                    return;
                }
                this.swap(this.getCurPlayerSlot(), 3);
                this.setDelay();
            }
        }
    }

    private boolean needGold() {
        boolean hasPiglin = false;
        for (Entity entity : this.mc.level.entitiesForRendering()) {
            if (entity == this.mc.player) {
                continue;
            }
            if (entity instanceof Player) {
                if (isWithinDistance(entity, this.mc.player, this.distance.get())) {
                    return false;
                }
            } else if (entity instanceof Piglin && isWithinDistance(entity, this.mc.player, this.distance.get())) {
                hasPiglin = true;
            }
        }
        return hasPiglin;
    }

    public static boolean isWithinDistance(Entity entity, Entity other, double distance) {
        return entity.distanceToSqr(other) <= distance * distance;
    }

    private boolean hasAvoidedEnchantment() {
        for (Holder<Enchantment> enchantment : this.enchantments.keySet()) {
            if (enchantment.is(this.avoidedEnchantments.get()::contains)) {
                return true;
            }
        }
        return false;
    }

    private void swap(int from, int armorSlotId) {
        InvUtils.move().from(from).toArmor(armorSlotId);
        this.info("切换盔甲");
    }
}
