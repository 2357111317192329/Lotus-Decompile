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
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.protocol.game.ServerboundSelectTradePacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.inventory.MerchantMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LecternBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class VillagerBookRoller extends WalkModule {
    private static final Logger log = LoggerFactory.getLogger(VillagerBookRoller.class);
    private final Setting<Set<ResourceKey<Enchantment>>> targetEnchants = sgGeneral.add(new EnchantmentListSetting.Builder()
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
        double distance = this.mc.player.position().distanceTo(this.currentTarget.getOperatePos().getCenter());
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
        BlockState blockState = this.mc.level.getBlockState(this.currentTarget.getWorkPos());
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
        Villager villagerEntity = this.currentTarget.getVillager();
        if (villagerEntity == null) {
            this.step = Steps.FINDING_TARGET;
            return;
        }
        if (System.currentTimeMillis() - this.professionWaitStartTime > this.professionTimeout.get()) {
            this.warning("等待村民获得职业超时，挖掉讲台重试");
            this.delayNext(Steps.BREAK_LECTERN);
            return;
        }
        Optional<ResourceKey<VillagerProfession>> professionKey = villagerEntity.getVillagerData().profession().unwrapKey();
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
        Villager villagerEntity = this.currentTarget.getVillager();
        if (villagerEntity == null) {
            this.step = Steps.FINDING_TARGET;
            return;
        }
        if (!villagerEntity.isAlive()) {
            this.warning("村民已死亡");
            this.delayCloseNext(Steps.FINDING_TARGET);
            return;
        }
        Vec3 playerEyePos = this.mc.player.getEyePosition();
        Vec3 villagerEyePos = villagerEntity.getEyePosition();
        EntityHitResult entityHitResult = ProjectileUtil.getEntityHitResult(
            this.mc.player, playerEyePos, villagerEyePos, villagerEntity.getBoundingBox(), Entity::isPickable, playerEyePos.distanceToSqr(villagerEyePos)
        );
        if (entityHitResult == null) {
            EntityHitResult fallbackHit = new EntityHitResult(villagerEntity, villagerEntity.getBoundingBox().getCenter());
            HeRotationUtils.rotate(villagerEntity.getEyePosition(), () -> {
                this.mc.gameMode.interact(this.mc.player, villagerEntity, fallbackHit, InteractionHand.MAIN_HAND);
                this.step = Steps.CHECK_TRADES;
            });
        } else {
            HeRotationUtils.rotate(entityHitResult.getLocation(), () -> {
                InteractionResult actionResult = this.mc.gameMode.interact(this.mc.player, villagerEntity, entityHitResult, InteractionHand.MAIN_HAND);
                if (!actionResult.consumesAction()) {
                    EntityHitResult fallbackHit = new EntityHitResult(villagerEntity, villagerEntity.getBoundingBox().getCenter());
                    this.mc.gameMode.interact(this.mc.player, villagerEntity, fallbackHit, InteractionHand.MAIN_HAND);
                }
                this.step = Steps.CHECK_TRADES;
            });
        }
    }

    private void checkTrades() {
        if (!(this.mc.player.containerMenu instanceof MerchantMenu screenHandler)) {
            this.delayNext(Steps.OPEN_TRADE);
            return;
        }
        MerchantOffers tradeOfferList = screenHandler.getOffers();
        Set<ResourceKey<Enchantment>> targetEnchantments = this.targetEnchants.get();

        for (int index = 0; index < tradeOfferList.size(); index++) {
            MerchantOffer tradeOffer = tradeOfferList.get(index);
            ItemStack sellStack = tradeOffer.getResult();
            if (sellStack.is(Items.ENCHANTED_BOOK) && tradeOffer.getUses() < tradeOffer.getMaxUses()) {
                ItemEnchantments storedEnchantments = sellStack.get(DataComponents.STORED_ENCHANTMENTS);
                if (storedEnchantments != null) {
                    for (Entry<Holder<Enchantment>> entry : storedEnchantments.entrySet()) {
                        Holder<Enchantment> enchantmentEntry = entry.getKey();
                        int level = entry.getIntValue();
                        Optional<ResourceKey<Enchantment>> enchantmentKey = enchantmentEntry.unwrapKey();
                        if (enchantmentKey.isPresent()) {
                            ResourceKey<Enchantment> enchantment = enchantmentKey.get();
                            if (targetEnchantments.contains(enchantment)) {
                                int maxLevel = enchantmentEntry.value().getMaxLevel();
                                if (level < maxLevel) {
                                    this.printLog("找到附魔但等级不足: " + enchantment.identifier() + " " + level + "/" + maxLevel);
                                } else {
                                    int cost = tradeOffer.getBaseCostA().getCount();
                                    if (cost <= this.maxCost.get()) {
                                        String enchantmentName = Names.get(enchantment);
                                        this.info("§a找到目标附魔书: §f" + enchantmentName + " §a价格: §f" + cost);
                                        if (this.playSound.get()) {
                                            this.mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.AMETHYST_CLUSTER_BREAK, 1.0F, 1.0F));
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
        if (this.mc.player.containerMenu instanceof MerchantMenu screenHandler) {
            MerchantOffers tradeOfferList = screenHandler.getOffers();
            if (this.tradeIndex >= tradeOfferList.size()) {
                this.delayCloseNext(Steps.BREAK_LECTERN);
                return;
            }
            MerchantOffer tradeOffer = tradeOfferList.get(this.tradeIndex);
            FindItemResult findResult = InvUtils.find(Items.EMERALD);
            int requiredCount = tradeOffer.getBaseCostA().getCount();
            int emeraldCount = findResult.found() ? findResult.count() : 0;
            ItemStack firstStack = screenHandler.getSlot(0).getItem();
            if (firstStack.is(Items.EMERALD)) {
                emeraldCount += firstStack.getCount();
            }
            if (emeraldCount < requiredCount) {
                this.warning("绿宝石不足，需要 " + requiredCount + " 个");
                this.toggle();
                return;
            }
            if (tradeOffer.getItemCostB().isPresent()) {
                ItemCost itemCostB = tradeOffer.getItemCostB().get();
                ItemStack secondStack = itemCostB.itemStack();
                if (secondStack.is(Items.BOOK)) {
                    FindItemResult bookResult = InvUtils.find(Items.BOOK);
                    if (!bookResult.found()) {
                        this.warning("需要书作为交易材料，但背包中没有");
                        this.toggle();
                        return;
                    }
                }
            }
            screenHandler.setSelectionHint(this.tradeIndex);
            screenHandler.tryMoveItems(this.tradeIndex);
            this.mc.getConnection().send(new ServerboundSelectTradePacket(this.tradeIndex));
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
        BlockState blockState = this.mc.level.getBlockState(lecternPos);
        if (!blockState.is(Blocks.LECTERN)) {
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
        Villager villagerEntity = this.currentTarget.getVillager();
        if (villagerEntity == null) {
            this.delayCloseNext(Steps.FINDING_TARGET);
            return;
        }
        if (System.currentTimeMillis() - this.clearProfessionWaitStartTime > this.professionTimeout.get()) {
            this.printLog("等待失业超时，继续下一步");
            this.delayCloseNext(Steps.FINDING_TARGET);
            return;
        }
        Optional<ResourceKey<VillagerProfession>> professionKey = villagerEntity.getVillagerData().profession().unwrapKey();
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

        for (Villager villagerEntity : this.mc.level.getEntitiesOfClass(
            Villager.class, this.mc.player.getBoundingBox().inflate(this.searchRange.get()), value -> true
        )) {
            Optional<ResourceKey<VillagerProfession>> professionKey = villagerEntity.getVillagerData().profession().unwrapKey();
            if (professionKey.isPresent() && professionKey.get() == VillagerProfession.NONE) {
                BlockPos villagerPos = villagerEntity.blockPosition();
                Direction validDirection = null;
                BlockPos workPos = null;

                for (Direction direction : Direction.Plane.HORIZONTAL) {
                    BlockPos offsetPos = villagerPos.relative(direction);
                    BlockPos magmaPos = offsetPos.below();
                    BlockState magmaState = this.mc.level.getBlockState(magmaPos);
                    if (magmaState.is(Blocks.MAGMA_BLOCK)) {
                        BlockState offsetState = this.mc.level.getBlockState(offsetPos);
                        if (offsetState.isAir()) {
                            BlockPos upPos = offsetPos.relative(direction);
                            BlockState upState = this.mc.level.getBlockState(upPos.above());
                            if (upState.isAir()) {
                                validDirection = direction;
                                workPos = offsetPos;
                                break;
                            }
                        }
                    }
                }

                if (validDirection != null) {
                    double distance = this.mc.player.position().distanceTo(villagerPos.getCenter());
                    if (distance < nearestDistance) {
                        nearestDistance = distance;
                        BlockPos operatePos = workPos.relative(validDirection);
                        nearestTarget = new VillagerEntityWarp(VillagerType.图书管理员, villagerEntity.getUUID(), operatePos, validDirection, workPos);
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

    @Override
    public String getInfoString() {
        return this.currentTarget != null ? "刷取中" : "搜索中";
    }
}
