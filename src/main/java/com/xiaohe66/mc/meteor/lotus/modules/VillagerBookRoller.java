package com.xiaohe66.mc.meteor.lotus.modules;

import com.xiaohe66.mc.meteor.lotus.modules.step.Steps;
import com.xiaohe66.mc.meteor.lotus.modules.villager.VillagerEntityWarp;
import com.xiaohe66.mc.meteor.lotus.modules.villager.VillagerType;
import com.xiaohe66.mc.meteor.lotus.util.HeBlockUtils;
import com.xiaohe66.mc.meteor.lotus.util.HeInvUtils;
import com.xiaohe66.mc.meteor.lotus.util.HeRotationUtils;

import it.unimi.dsi.fastutil.objects.Object2IntMap.Entry;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.EnchantmentListSetting;
import meteordevelopment.meteorclient.settings.IntSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.utils.misc.Names;
import meteordevelopment.meteorclient.utils.player.FindItemResult;
import meteordevelopment.meteorclient.utils.player.InvUtils;
import meteordevelopment.meteorclient.utils.world.BlockUtils;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.LecternBlock;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.ItemEnchantmentsComponent;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.entity.Entity;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.entity.projectile.ProjectileUtil;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.network.packet.c2s.play.SelectMerchantTradeC2SPacket;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.screen.MerchantScreenHandler;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.village.TradeOffer;
import net.minecraft.village.TradeOfferList;
import net.minecraft.village.TradedItem;
import net.minecraft.village.VillagerProfession;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class VillagerBookRoller extends WalkModule {
    private static final Logger log = LoggerFactory.getLogger(VillagerBookRoller.class);
    private final Setting<Set<RegistryKey<Enchantment>>> targetEnchants = sgGeneral.add(new EnchantmentListSetting.Builder()
        .name("目标附魔")
        .description("想要刷取的附魔书类型（等级自动使用最高等级），默认排除消失诅咒、绑定诅咒、冰霜行者")
        .defaultValue(
            Enchantments.PROTECTION,
            Enchantments.FEATHER_FALLING,
            Enchantments.BLAST_PROTECTION,
            Enchantments.RESPIRATION,
            Enchantments.AQUA_AFFINITY,
            Enchantments.DEPTH_STRIDER,
            Enchantments.THORNS,
            Enchantments.SHARPNESS,
            Enchantments.KNOCKBACK,
            Enchantments.FIRE_ASPECT,
            Enchantments.LOOTING,
            Enchantments.SWEEPING_EDGE,
            Enchantments.EFFICIENCY,
            Enchantments.SILK_TOUCH,
            Enchantments.FORTUNE,
            Enchantments.MENDING,
            Enchantments.UNBREAKING
        )
        .build());
    private final Setting<Integer> maxCost = sgGeneral.add(new IntSetting.Builder()
        .name("价格上限")
        .description("可接受的最高价格（绿宝石数量）")
        .range(1, 64)
        .sliderRange(1, 64)
        .defaultValue(26)
        .build());
    private final Setting<Integer> searchRange = sgGeneral.add(new IntSetting.Builder()
        .name("搜索范围")
        .description("搜索村民和岩浆块的范围")
        .range(8, 64)
        .sliderRange(8, 64)
        .defaultValue(32)
        .build());
    private final Setting<Integer> professionTimeout = sgGeneral.add(new IntSetting.Builder()
        .name("职业获取超时")
        .description("等待村民获得职业的毫秒数")
        .range(1000, 10000)
        .sliderRange(1000, 10000)
        .defaultValue(5000)
        .build());
    private final Setting<Boolean> removeWhenFound = sgGeneral.add(new BoolSetting.Builder()
        .name("找到后移除")
        .description("找到目标附魔书后从列表中移除，继续刷其他附魔")
        .defaultValue(false)
        .build());
    private final Setting<Boolean> playSound = sgGeneral.add(new BoolSetting.Builder()
        .name("播放提示音")
        .description("找到目标附魔书时播放提示音")
        .defaultValue(true)
        .build());
    private final Setting<Boolean> debug = sgGeneral.add(new BoolSetting.Builder()
        .name("调试模式")
        .description("输出调试信息到日志")
        .defaultValue(false)
        .build());
    public static final Set<Item> axeTypes = Set.of(Items.NETHERITE_AXE, Items.DIAMOND_AXE, Items.IRON_AXE, Items.GOLDEN_AXE, Items.STONE_AXE, Items.WOODEN_AXE);
    private VillagerEntityWarp currentTarget;
    private long professionWaitStartTime;
    private long clearProfessionWaitStartTime;
    private int tradeIndex;

    public VillagerBookRoller() {
        super("A刷附魔书", "自动寻找失业村民，放置讲台刷取指定附魔书. (村民旁边是岩浆块且上方未放置工作方块)");
        this.addStep(Steps.FINDING_TARGET, this::findingTarget);
        this.addStep(Steps.GOTO_TARGET, this::gotoTarget);
        this.addStep(Steps.PLACE_LECTERN, this::placeLectern);
        this.addStep(Steps.WAIT_PROFESSION, this::waitProfession);
        this.addStep(Steps.OPEN_TRADE, this::openTrade);
        this.addStep(Steps.CHECK_TRADES, this::checkTrades);
        this.addStep(Steps.EXECUTE_TRADE, this::executeTrade);
        this.addStep(Steps.BREAK_LECTERN, this::breakLectern);
        this.addStep(Steps.WAIT_PROFESSION_CLEAR, this::waitProfessionClear);
    }

    @Override
    protected boolean useQuickStopKeybind() {
        return true;
    }

    @Override
    protected boolean allowQuickStop() {
        return this.step != Steps.WALKING;
    }

    @Override
    public void onActivate() {
        super.onActivate();
        if (this.targetEnchants.get().isEmpty()) {
            this.warning("未设置目标附魔");
            this.toggle();
        } else {
            this.step = Steps.FINDING_TARGET;
            this.info("开始刷附魔书");
        }
    }

    private void findingTarget() {
        if (this.targetEnchants.get().isEmpty()) {
            this.info("§a所有目标附魔书已找到！");
            this.toggle();
            return;
        }
        this.currentTarget = this.findNearestValidVillager();
        if (this.currentTarget == null) {
            this.warning("附近没有符合条件的失业村民");
            this.toggle();
            return;
        }
        this.printLog("找到目标村民: " + this.currentTarget.getUuid() + " 朝向: " + this.currentTarget.getFacing());
        this.delayNext(Steps.GOTO_TARGET);
    }

    private void gotoTarget() {
        if (this.currentTarget == null) {
            this.step = Steps.FINDING_TARGET;
            return;
        }
        double distance = this.mc.player.getEntityPos().distanceTo(this.currentTarget.getOperatePos().toCenterPos());
        if (distance <= 1.5) {
            this.delayNext(Steps.PLACE_LECTERN);
        } else {
            this.gotoTargetIfNeed(this.currentTarget.getOperatePos(), 0, Steps.PLACE_LECTERN, "前往目标村民");
        }
    }

    private void placeLectern() {
        if (this.currentTarget == null || this.currentTarget.getWorkPos() == null) {
            this.step = Steps.FINDING_TARGET;
            return;
        }
        BlockState blockState = this.mc.world.getBlockState(this.currentTarget.getWorkPos());
        if (!blockState.isAir()) {
            if (blockState.getBlock() instanceof LecternBlock) {
                this.step = Steps.WAIT_PROFESSION;
            } else {
                this.breakStep("<讲台位置>被占用");
            }
            return;
        }
        HeInvUtils.swapItemToSelectedSlot(Items.LECTERN);
        boolean placed = HeBlockUtils.clickAdjacentBlock(this.currentTarget.getWorkPos());
        if (placed) {
            this.printLog("放置讲台成功");
            this.professionWaitStartTime = System.currentTimeMillis();
            this.step = Steps.WAIT_PROFESSION;
        } else {
            this.warning("放置讲台失败，重试中...");
        }
        this.setDelay();
    }

    private void waitProfession() {
        if (this.currentTarget == null) {
            this.step = Steps.FINDING_TARGET;
            return;
        }
        VillagerEntity villagerEntity = this.currentTarget.getVillager();
        if (villagerEntity == null) {
            this.step = Steps.FINDING_TARGET;
            return;
        }
        if (System.currentTimeMillis() - this.professionWaitStartTime > this.professionTimeout.get()) {
            this.warning("等待村民获得职业超时，挖掉讲台重试");
            this.delayNext(Steps.BREAK_LECTERN);
            return;
        }
        Optional professionKey = villagerEntity.getVillagerData().profession().getKey();
        if (professionKey.isPresent() && professionKey.get() == VillagerProfession.LIBRARIAN) {
            this.printLog("村民已成为图书管理员");
            this.delayNext(Steps.OPEN_TRADE);
        } else {
            this.setDelay();
        }
    }

    private void openTrade() {
        if (this.currentTarget == null) {
            this.step = Steps.FINDING_TARGET;
            return;
        }
        VillagerEntity villagerEntity = this.currentTarget.getVillager();
        if (villagerEntity == null) {
            this.step = Steps.FINDING_TARGET;
            return;
        }
        if (!villagerEntity.isAlive()) {
            this.warning("村民已死亡");
            this.delayCloseNext(Steps.FINDING_TARGET);
            return;
        }
        Vec3d playerEyePos = this.mc.player.getEyePos();
        Vec3d villagerEyePos = villagerEntity.getEyePos();
        EntityHitResult entityHitResult = ProjectileUtil.raycast(
            this.mc.player, playerEyePos, villagerEyePos, villagerEntity.getBoundingBox(), Entity::canHit, playerEyePos.squaredDistanceTo(villagerEyePos)
        );
        if (entityHitResult == null) {
            HeRotationUtils.rotate(villagerEntity.getEyePos(), () -> {
                this.mc.interactionManager.interactEntity(this.mc.player, villagerEntity, Hand.MAIN_HAND);
                this.step = Steps.CHECK_TRADES;
            });
        } else {
            HeRotationUtils.rotate(entityHitResult.getPos(), () -> {
                ActionResult actionResult = this.mc.interactionManager.interactEntityAtLocation(this.mc.player, villagerEntity, entityHitResult, Hand.MAIN_HAND);
                if (!actionResult.isAccepted()) {
                    this.mc.interactionManager.interactEntity(this.mc.player, villagerEntity, Hand.MAIN_HAND);
                }
                this.step = Steps.CHECK_TRADES;
            });
        }
    }

    private void checkTrades() {
        if (!(this.mc.player.currentScreenHandler instanceof MerchantScreenHandler screenHandler)) {
            this.delayNext(Steps.OPEN_TRADE);
            return;
        }
        TradeOfferList tradeOfferList = screenHandler.getRecipes();
        Set<RegistryKey<Enchantment>> targetEnchantments = this.targetEnchants.get();

        for (int index = 0; index < tradeOfferList.size(); index++) {
            TradeOffer tradeOffer = tradeOfferList.get(index);
            ItemStack sellStack = tradeOffer.getSellItem();
            if (sellStack.isOf(Items.ENCHANTED_BOOK) && tradeOffer.getUses() < tradeOffer.getMaxUses()) {
                ItemEnchantmentsComponent storedEnchantments = sellStack.get(DataComponentTypes.STORED_ENCHANTMENTS);
                if (storedEnchantments != null) {
                    for (Entry<RegistryEntry<Enchantment>> entry : storedEnchantments.getEnchantmentEntries()) {
                        RegistryEntry<Enchantment> enchantmentEntry = entry.getKey();
                        int level = entry.getIntValue();
                        Optional<RegistryKey<Enchantment>> enchantmentKey = enchantmentEntry.getKey();
                        if (enchantmentKey.isPresent()) {
                            RegistryKey<Enchantment> enchantment = enchantmentKey.get();
                            if (targetEnchantments.contains(enchantment)) {
                                int maxLevel = enchantmentEntry.value().getMaxLevel();
                                if (level < maxLevel) {
                                    this.printLog("找到附魔但等级不足: " + enchantment.getValue() + " " + level + "/" + maxLevel);
                                } else {
                                    int cost = tradeOffer.getOriginalFirstBuyItem().getCount();
                                    if (cost <= this.maxCost.get()) {
                                        String enchantmentName = Names.get(enchantment);
                                        this.info("§a找到目标附魔书: §f" + enchantmentName + " §a价格: §f" + cost);
                                        if (this.playSound.get()) {
                                            this.mc.getSoundManager().play(PositionedSoundInstance.ui(SoundEvents.BLOCK_AMETHYST_CLUSTER_BREAK, 1.0F, 1.0F));
                                        }
                                        if (this.removeWhenFound.get()) {
                                            targetEnchantments.remove(enchantment);
                                            this.printLog("已从目标列表中移除: " + enchantmentName);
                                        }
                                        this.tradeIndex = index;
                                        this.delayNext(Steps.EXECUTE_TRADE);
                                        return;
                                    }
                                    this.printLog("找到附魔但价格过高: " + cost + " > " + this.maxCost.get());
                                }
                            }
                        }
                    }
                }
            }
        }

        this.printLog("未找到目标附魔书，挖掉讲台重试");
        this.delayCloseNext(Steps.BREAK_LECTERN);
    }

    private void executeTrade() {
        if (this.mc.player.currentScreenHandler instanceof MerchantScreenHandler screenHandler) {
            TradeOfferList tradeOfferList = screenHandler.getRecipes();
            if (this.tradeIndex >= tradeOfferList.size()) {
                this.delayCloseNext(Steps.BREAK_LECTERN);
                return;
            }
            TradeOffer tradeOffer = tradeOfferList.get(this.tradeIndex);
            FindItemResult findResult = InvUtils.find(Items.EMERALD);
            int requiredCount = tradeOffer.getOriginalFirstBuyItem().getCount();
            int emeraldCount = findResult.found() ? findResult.count() : 0;
            ItemStack firstStack = screenHandler.getSlot(0).getStack();
            if (firstStack.isOf(Items.EMERALD)) {
                emeraldCount += firstStack.getCount();
            }
            if (emeraldCount < requiredCount) {
                this.warning("绿宝石不足，需要 " + requiredCount + " 个");
                this.toggle();
                return;
            }
            if (tradeOffer.getSecondBuyItem().isPresent()) {
                ItemStack secondStack = tradeOffer.getSecondBuyItem().get().itemStack();
                if (secondStack.isOf(Items.BOOK)) {
                    FindItemResult bookResult = InvUtils.find(Items.BOOK);
                    if (!bookResult.found()) {
                        this.warning("需要书作为交易材料，但背包中没有");
                        this.toggle();
                        return;
                    }
                }
            }
            screenHandler.setRecipeIndex(this.tradeIndex);
            screenHandler.switchTo(this.tradeIndex);
            this.mc.getNetworkHandler().sendPacket(new SelectMerchantTradeC2SPacket(this.tradeIndex));
            FindItemResult emptyResult = InvUtils.findEmpty();
            if (!emptyResult.found()) {
                this.warning("背包没有格子了");
                this.toggle();
            } else {
                InvUtils.move().fromId(2).to(emptyResult.slot());
                this.info("§a已锁定交易！");
                this.delayCloseNext(Steps.FINDING_TARGET);
            }
        } else {
            this.delayNext(Steps.OPEN_TRADE);
        }
    }

    private void breakLectern() {
        if (this.currentTarget == null || this.currentTarget.getWorkPos() == null) {
            this.delayCloseNext(Steps.FINDING_TARGET);
            return;
        }
        BlockPos lecternPos = this.currentTarget.getWorkPos();
        BlockState blockState = this.mc.world.getBlockState(lecternPos);
        if (!blockState.isOf(Blocks.LECTERN)) {
            this.clearProfessionWaitStartTime = System.currentTimeMillis();
            this.delayNext(Steps.WAIT_PROFESSION_CLEAR);
            return;
        }
        boolean hasAxe = this.ensureItemInMainHand(itemStack -> axeTypes.contains(itemStack.getItem()), "未找到<斧头>");
        if (hasAxe) {
            HeRotationUtils.rotate(lecternPos, () -> BlockUtils.breakBlock(lecternPos, true));
        }
    }

    private void waitProfessionClear() {
        if (this.currentTarget == null) {
            this.delayCloseNext(Steps.FINDING_TARGET);
            return;
        }
        VillagerEntity villagerEntity = this.currentTarget.getVillager();
        if (villagerEntity == null) {
            this.delayCloseNext(Steps.FINDING_TARGET);
            return;
        }
        if (System.currentTimeMillis() - this.clearProfessionWaitStartTime > this.professionTimeout.get()) {
            this.printLog("等待失业超时，继续下一步");
            this.delayCloseNext(Steps.FINDING_TARGET);
            return;
        }
        Optional professionKey = villagerEntity.getVillagerData().profession().getKey();
        if (professionKey.isPresent() && professionKey.get() == VillagerProfession.NONE) {
            this.printLog("村民已失业，继续刷取");
            this.delayNext(Steps.PLACE_LECTERN);
        } else {
            this.setDelay();
        }
    }

    private VillagerEntityWarp findNearestValidVillager() {
        VillagerEntityWarp nearestTarget = null;
        double nearestDistance = Double.MAX_VALUE;

        for (VillagerEntity villagerEntity : this.mc.world.getEntitiesByClass(
            VillagerEntity.class, this.mc.player.getBoundingBox().expand(this.searchRange.get()), value -> true
        )) {
            Optional professionKey = villagerEntity.getVillagerData().profession().getKey();
            if (professionKey.isPresent() && professionKey.get() == VillagerProfession.NONE) {
                BlockPos villagerPos = villagerEntity.getBlockPos();
                Direction validDirection = null;
                BlockPos workPos = null;

                for (Direction direction : Direction.Type.HORIZONTAL) {
                    BlockPos offsetPos = villagerPos.offset(direction);
                    BlockPos magmaPos = offsetPos.down();
                    BlockState magmaState = this.mc.world.getBlockState(magmaPos);
                    if (magmaState.isOf(Blocks.MAGMA_BLOCK)) {
                        BlockState offsetState = this.mc.world.getBlockState(offsetPos);
                        if (offsetState.isAir()) {
                            BlockPos upPos = offsetPos.offset(direction);
                            BlockState upState = this.mc.world.getBlockState(upPos.up());
                            if (upState.isAir()) {
                                validDirection = direction;
                                workPos = offsetPos;
                                break;
                            }
                        }
                    }
                }

                if (validDirection != null) {
                    double distance = this.mc.player.getEntityPos().distanceTo(villagerPos.toCenterPos());
                    if (distance < nearestDistance) {
                        nearestDistance = distance;
                        BlockPos operatePos = workPos.offset(validDirection);
                        nearestTarget = new VillagerEntityWarp(VillagerType.图书管理员, villagerEntity.getUuid(), operatePos, validDirection, workPos);
                    }
                }
            }
        }

        return nearestTarget;
    }

    private boolean checkLecternReady() {
        FindItemResult findResult = InvUtils.find(Items.LECTERN);
        if (!findResult.found()) {
            this.error("缺少<讲台>");
            this.toggle();
            return false;
        } else if (!findResult.isMainHand()) {
            HeInvUtils.swapMainHand(findResult.slot(), this.getMainSlot());
            return false;
        } else {
            return true;
        }
    }

    private boolean checkAxeReady() {
        List<Item> axeList = List.of(Items.NETHERITE_AXE, Items.DIAMOND_AXE, Items.IRON_AXE, Items.GOLDEN_AXE, Items.STONE_AXE, Items.WOODEN_AXE);

        for (Item axe : axeList) {
            FindItemResult findResult = InvUtils.findInHotbar(axe);
            if (findResult.found()) {
                InvUtils.swap(findResult.slot(), false);
                return false;
            }
        }

        for (Item axe : axeList) {
            FindItemResult findResult = InvUtils.find(axe);
            if (findResult.found()) {
                InvUtils.move().from(findResult.slot()).to(HeInvUtils.findEmptyHotbarSlot());
                return false;
            }
        }

        return true;
    }

    private void printLog(String message) {
        if (this.debug.get()) {
            log.info(message);
        }
    }

    @Override
    public void onDeactivate() {
        super.onDeactivate();
        this.currentTarget = null;
    }

    public String getInfoString() {
        return this.currentTarget != null ? "刷取中" : "搜索中";
    }
}
