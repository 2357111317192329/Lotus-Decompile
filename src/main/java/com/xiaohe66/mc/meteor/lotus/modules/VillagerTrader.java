package com.xiaohe66.mc.meteor.lotus.modules;

import baritone.api.event.listener.AbstractGameEventListener;
import com.xiaohe66.mc.meteor.lotus.bo.ItemBo;
import com.xiaohe66.mc.meteor.lotus.modules.step.Steps;
import com.xiaohe66.mc.meteor.lotus.modules.villager.VillagerEntityWarp;
import com.xiaohe66.mc.meteor.lotus.modules.villager.VillagerSettingWarp;
import com.xiaohe66.mc.meteor.lotus.modules.villager.VillagerType;
import com.xiaohe66.mc.meteor.lotus.util.EnchantmentUtils;
import com.xiaohe66.mc.meteor.lotus.util.HeInvUtils;
import com.xiaohe66.mc.meteor.lotus.util.HeItemUtils;
import com.xiaohe66.mc.meteor.lotus.util.HePosUtils;
import com.xiaohe66.mc.meteor.lotus.util.HeRotationUtils;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.IntSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.utils.Utils;
import meteordevelopment.meteorclient.utils.misc.Names;
import meteordevelopment.meteorclient.utils.player.ChatUtils;
import meteordevelopment.meteorclient.utils.player.FindItemResult;
import meteordevelopment.meteorclient.utils.player.InvUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.game.ServerboundSelectTradePacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MerchantMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class VillagerTrader extends WalkModule implements AbstractGameEventListener {
    private static final Logger log = LoggerFactory.getLogger(VillagerTrader.class);
    private static final int firstTraderTime = 2000;
    private static final int secondTraderTime = 9000;
    private final Setting<Boolean> debug = sgGeneral.add(new BoolSetting.Builder()
        .name("调试模式")
        .description("调试模式会将一些信息输出到log中")
        .defaultValue(false)
        .build());
    public final Setting<Integer> supplyRange = sgGeneral.add(new IntSetting.Builder()
        .name("搜索容器范围")
        .description("开启功能时, 搜索容器的范围")
        .min(6)
        .sliderMax(100)
        .defaultValue(32)
        .build());
    public final Setting<Integer> minDistance = sgGeneral.add(new IntSetting.Builder()
        .name("操作范围")
        .description("补给、卸货的距离")
        .min(2)
        .sliderMax(3)
        .defaultValue(2)
        .build());
    private final VillagerSettingWarp villagerSettingWarp1 = new VillagerSettingWarp(this.settings, sgGeneral, "牧师", VillagerType.牧师, 24);
    private final VillagerSettingWarp villagerSettingWarp2 = new VillagerSettingWarp(this.settings, sgGeneral, "农民", VillagerType.农民, 8);
    private final VillagerSettingWarp villagerSettingWarp3 = new VillagerSettingWarp(this.settings, sgGeneral, "图书管理员", VillagerType.图书管理员, 1);
    private final VillagerSettingWarp villagerSettingWarp4 = new VillagerSettingWarp(this.settings, sgGeneral, "盔甲匠", VillagerType.盔甲匠, 1);
    private final VillagerSettingWarp villagerSettingWarp5 = new VillagerSettingWarp(this.settings, sgGeneral, "武器匠", VillagerType.武器匠, 1);
    private final VillagerSettingWarp villagerSettingWarp6 = new VillagerSettingWarp(this.settings, sgGeneral, "工具匠", VillagerType.工具匠, 1);
    private final VillagerSettingWarp villagerSettingWarp7 = new VillagerSettingWarp(this.settings, sgGeneral, "其他", VillagerType.石匠, 6);
    private final Setting<Boolean> initBtn = sgGeneral.add(new BoolSetting.Builder()
        .name("初始化")
        .description("使用前需要先初始化, 否则无法使用")
        .defaultValue(false)
        .onChanged(this::init)
        .build());
    private final Map<VillagerType, VillagerSettingWarp> villagerSettingWarpMap;
    private List<VillagerEntityWarp> villagerList = Collections.emptyList();
    private Map<ItemBo, BlockPos> putPosMap = Collections.emptyMap();
    private BlockPos moneyPos;
    private BlockPos bookPos;
    private VillagerSettingWarp curVillagerSettingWarp;
    private BlockPos curPutPos;
    private ItemBo curPutVillagerItem;
    private BlockPos curTakePos;
    private Item curTakeItem;
    private List<ItemBo> buyVillagerItemList = Collections.emptyList();
    private VillagerEntityWarp currentVillager;
    private long waitStartTime;
    private int tradeIndex = 0;
    private int curTraderTime;
    private long lastStatusLogMillis;

    public VillagerTrader() {
        super("A自动村民交易", "自动和村民交易。展示框下2格的盒子卸货、最近的木桶补绿宝石, 展示框放书的箱子补给书");
        this.addStep(Steps.GOTO_PUT_ITEM, this::gotoPutIfNeed);
        this.addStep(Steps.PUT_ITEM, this::put);
        this.addStep(Steps.GOTO_TAKE_ITEM, this::gotoTakeIfNotFull);
        this.addStep(Steps.TAKE_ITEM, this::take);
        this.addStep(Steps.NEXT, this::next);
        this.addStep(Steps.WALKING, this::none);
        this.addStep(Steps.OPEN_TRADE, this::openTrade);
        this.addStep(Steps.EXECUTE_TRADE, this::executeTrade);
        this.addStep(Steps.WAIT, this::waitTrade);
        this.villagerSettingWarpMap = new LinkedHashMap<>();
        this.villagerSettingWarpMap.put(VillagerType.牧师, this.villagerSettingWarp1);
        this.villagerSettingWarpMap.put(VillagerType.农民, this.villagerSettingWarp2);
        this.villagerSettingWarpMap.put(VillagerType.图书管理员, this.villagerSettingWarp3);
        this.villagerSettingWarpMap.put(VillagerType.盔甲匠, this.villagerSettingWarp4);
        this.villagerSettingWarpMap.put(VillagerType.武器匠, this.villagerSettingWarp5);
        this.villagerSettingWarpMap.put(VillagerType.工具匠, this.villagerSettingWarp6);
    }

    @Override
    protected boolean useQuickStopKeybind() {
        return true;
    }

    @Override
    protected boolean allowQuickStop() {
        return this.step != Steps.WALKING && this.step != Steps.WAIT;
    }

    @Override
    public void onActivate() {
        if (!this.isReady()) {
            this.toggle();
        } else {
            GameType gameMode = this.mc.gameMode.getPlayerMode();
            if (gameMode == GameType.CREATIVE || gameMode == GameType.SURVIVAL) {
                super.onActivate();
                if (this.villagerList.isEmpty()) {
                    this.warning("启动前没有初始化, 自动初始化");
                    this.init(false);
                    if (this.villagerList.isEmpty()) {
                        this.warning("自动初始化失败");
                        this.toggle();
                        return;
                    }
                }

                this.warning("功能说明: 工作时间交易当天第1次, 非工作时间(15:00~次日8:00)交易当天第2次, 这样交易不会导致涨价");
                this.delayStart();
            }
        }
    }

    private void init(Boolean enable) {
        if (!Boolean.TRUE.equals(enable)) {
            return;
        }
        this.initBtn.set(false);
        this.villagerList.clear();
        List<VillagerEntityWarp> villagerList = this.getVillagerEntity();
        if (villagerList.isEmpty()) {
            this.warning("附近没有合适村民");
            return;
        }
        Map<ItemBo, BlockPos> putPosMap = HePosUtils.getItemFrameKitPosMap(this.supplyRange.get());
        if (putPosMap.isEmpty()) {
            this.warning("找不到<卸货容器>");
            return;
        }
        if (this.villagerSettingWarp3.needBuyEnchantment() || this.villagerSettingWarp7.needBuyEnchantment()) {
            BlockPos takeBookPos = this.getTakeBookPos();
            if (takeBookPos == null) {
                this.warning("找不到<书>补给位置");
                return;
            }
            this.bookPos = takeBookPos;
        }

        BlockPos moneyPos = null;
        double nearestBarrelDistance = Double.MAX_VALUE;

        for (BlockEntity blockEntity : Utils.blockEntities()) {
            BlockEntityType<?> blockEntityType = blockEntity.getType();
            if (BlockEntityType.BARREL.equals(blockEntityType)) {
                double distance = this.mc.player.position().distanceTo(blockEntity.getBlockPos().getCenter());
                if (distance < this.supplyRange.get() && distance < nearestBarrelDistance) {
                    moneyPos = blockEntity.getBlockPos();
                    nearestBarrelDistance = distance;
                }
            }
        }

        if (moneyPos == null) {
            this.warning("找不到<绿宝石>补给位置");
        } else {
            List<ItemBo> buyVillagerItemList = new ArrayList<>();
            this.fillBuyItemList(buyVillagerItemList, this.villagerSettingWarp1);
            this.fillBuyItemList(buyVillagerItemList, this.villagerSettingWarp2);
            this.fillBuyItemList(buyVillagerItemList, this.villagerSettingWarp3);
            this.fillBuyItemList(buyVillagerItemList, this.villagerSettingWarp4);
            this.fillBuyItemList(buyVillagerItemList, this.villagerSettingWarp5);
            this.fillBuyItemList(buyVillagerItemList, this.villagerSettingWarp6);
            this.fillBuyItemList(buyVillagerItemList, this.villagerSettingWarp7);
            if (buyVillagerItemList.isEmpty()) {
                this.warning("未配置<购买物>");
            } else {
                for (ItemBo itemBo : buyVillagerItemList) {
                    if (!putPosMap.containsKey(itemBo)) {
                        this.warning("缺少卸货容器:" + itemBo.getName());
                        return;
                    }
                }

                this.villagerList = villagerList;
                this.putPosMap = putPosMap;
                this.moneyPos = moneyPos;
                this.buyVillagerItemList = buyVillagerItemList;
                this.waitStartTime = -1L;
                this.tradeIndex = 0;
                this.curVillagerSettingWarp = this.villagerSettingWarp1;
                this.info("初始化完毕");
            }
        }
    }

    private BlockPos getTakeBookPos() {
        for (ItemFrame itemFrame : this.mc.level.getEntitiesOfClass(
            ItemFrame.class, this.mc.player.getBoundingBox().inflate(this.supplyRange.get()), value -> value.getItem().getItem() == Items.BOOK
        )) {
            Optional<BlockPos> chestPos = HePosUtils.getOtherChestPos(itemFrame);
            if (chestPos.isPresent()) {
                return chestPos.get();
            }
        }

        return null;
    }

    private void fillBuyItemList(List<ItemBo> buyVillagerItemList, VillagerSettingWarp villagerSettingWarp) {
        if (villagerSettingWarp.isOpen()) {
            for (Item item : villagerSettingWarp.getBuyItem()) {
                buyVillagerItemList.add(new ItemBo(item));
            }

            if (villagerSettingWarp.getType() == VillagerType.图书管理员) {
                for (ResourceKey<Enchantment> enchantment : villagerSettingWarp.getBuyEnchantment()) {
                    buyVillagerItemList.add(new ItemBo(Items.ENCHANTED_BOOK, enchantment));
                }
            }
        }
    }

    private void waitTrade() {
        long waitStartDay = this.waitStartTime / 24000L;
        long waitStartTimeOfDay = this.waitStartTime % 24000L;
        long time = this.mcTime();
        long day = time / 24000L;
        long timeOfDay = time % 24000L;
        boolean ok = false;
        if (waitStartTimeOfDay > 9000L) {
            if (day > waitStartDay && timeOfDay > 2020L) {
                ok = true;
            }
        } else if (waitStartTimeOfDay > 2000L) {
            if (day > waitStartDay || timeOfDay > 9000L) {
                ok = true;
            }
        } else if (day > waitStartDay || timeOfDay > 2020L) {
            ok = true;
        }

        if (ok) {
            this.waitStartTime = -1L;
            this.step = Steps.GOTO_PUT_ITEM;
        } else {
            this.printLog("waitTrade, waitStartDay : {}, day : {}, waitStartTimeOfDay : {}, timeOfDay : {}", waitStartDay, day, waitStartTimeOfDay, timeOfDay);
            this.setDelay();
        }
    }

    private int getTraderTimeIndex() {
        long timeOfDay = this.mcTime() % 24000L;
        return timeOfDay >= 2000L && timeOfDay < 9000L ? 1 : 2;
    }

    private static String getTraderTimeText(int traderTime) {
        return traderTime == 1 ? "工作时间(8:00)" : "非工作时间(15:00)";
    }

    private boolean needClean() {
        FindItemResult findResult = InvUtils.find(Items.EMERALD);
        int count = findResult.found() ? findResult.count() : 0;
        if (this.mc.player.containerMenu instanceof MerchantMenu screenHandler) {
            ItemStack stack = screenHandler.getSlot(0).getItem();
            this.breakStep("needClear itemStack : " + stack);
            if (stack.getItem() == Items.EMERALD) {
                count += stack.getCount();
            }
        }

        if (this.curVillagerSettingWarp.needBuyEnchantment()) {
            int need = Math.min(this.curVillagerSettingWarp.getMaxMoney() * 12, 64);
            if (count < need) {
                return true;
            }
            FindItemResult findBookResult = InvUtils.find(Items.BOOK);
            int bookCount = findBookResult.found() ? findBookResult.count() : 0;
            if (bookCount < 12) {
                return true;
            }
            Inventory inventory = this.mc.player.getInventory();
            int emptyQty = 0;

            for (int slotIndex = 0; slotIndex < 36; slotIndex++) {
                ItemStack stack = inventory.getItem(slotIndex);
                if (stack.isEmpty()) {
                    emptyQty++;
                }
            }

            return emptyQty < 12;
        }

        int need = Math.min(this.curVillagerSettingWarp.getMaxMoney() * 12, 64);
        if (count < need) {
            return true;
        }
        Inventory inventory = this.mc.player.getInventory();

        for (int slotIndex = 0; slotIndex < 36; slotIndex++) {
            ItemStack stack = inventory.getItem(slotIndex);
            if (stack.isEmpty()) {
                return false;
            }
        }

        return true;
    }

    private void executeTrade() {
        if (!(this.mc.player.containerMenu instanceof MerchantMenu screenHandler)) {
            this.setDelay();
            this.step = Steps.OPEN_TRADE;
        } else {
            MerchantOffers tradeOfferList = screenHandler.getOffers();

            for (; this.tradeIndex < tradeOfferList.size(); this.tradeIndex++) {
                MerchantOffer tradeOffer = tradeOfferList.get(this.tradeIndex);
                ItemStack sellStack = tradeOffer.getResult();
                Item sellItem = sellStack.getItem();
                ItemCost tradedItem = tradeOffer.getItemCostA();
                if (tradeOffer.getMaxUses() > tradeOffer.getUses()) {
                    ItemStack firstBuyStack = tradedItem.itemStack();
                    Item firstBuyItem = firstBuyStack.getItem();
                    boolean need = false;
                    if (firstBuyItem == Items.EMERALD) {
                        if (this.curVillagerSettingWarp.getBuyItem().contains(sellItem)) {
                            need = true;
                        } else if (this.curVillagerSettingWarp.getType() == VillagerType.图书管理员 && sellItem == Items.ENCHANTED_BOOK) {
                            ResourceKey<Enchantment> enchantmentOne = EnchantmentUtils.getEnchantmentOne(sellStack);
                            need = this.curVillagerSettingWarp.getBuyEnchantment().contains(enchantmentOne);
                        }
                    }

                    if (need) {
                        int originCount = tradeOffer.getBaseCostA().getCount();
                        int sellCount = originCount + tradeOffer.getSpecialPriceDiff();
                        if (tradeOffer.getDemand() > 0) {
                            sellCount = (int) (sellCount + originCount * tradeOffer.getPriceMultiplier() * tradeOffer.getDemand());
                        }

                        this.breakStep("priceMultiplier : " + tradeOffer.getPriceMultiplier());
                        this.breakStep("demandBonus : " + tradeOffer.getDemand());
                        this.breakStep("firstBuyItemCount : " + tradedItem.count());
                        this.breakStep("originCount : " + originCount);
                        this.breakStep("specialPrice : " + tradeOffer.getSpecialPriceDiff());
                        this.breakStep("sellCount : " + sellCount);
                        if (sellCount <= this.curVillagerSettingWarp.getMaxMoney()) {
                            if (this.needClean()) {
                                this.delayCloseNext(Steps.GOTO_PUT_ITEM);
                                return;
                            }

                            screenHandler.setSelectionHint(this.tradeIndex);
                            screenHandler.tryMoveItems(this.tradeIndex);
                            this.mc.getConnection().send(new ServerboundSelectTradePacket(this.tradeIndex));
                            InvUtils.shiftClick().slotId(2);
                            this.setDelay();
                            return;
                        }

                        this.warning("价格超过设定上限, 不交易");
                    }
                }
            }

            this.currentVillager.setLastTradeTime(this.mcTime());
            this.tradeIndex = 0;
            this.delayCloseNext(Steps.NEXT);
        }
    }

    private void openTrade() {
        Villager villagerEntity = this.currentVillager.getVillager();
        if (villagerEntity == null) {
            this.currentVillager.setLastTradeTime(this.mcTime());
            this.next();
        } else {
            Vec3 villagerPos = villagerEntity.position();
            Vec3 playerPos = this.mc.player.position();
            double distance = villagerPos.distanceTo(playerPos);
            if (distance > this.minDistance.get() + 0.5) {
                this.breakStep("distance false");
                this.currentVillager.setLastFailTime(this.mcTime());
                this.next();
            } else if (!villagerEntity.isAlive()) {
                this.info("村民挂了?");
                this.currentVillager.setLastTradeTime(this.mcTime());
                this.next();
            } else {
                this.breakStep("openTrade");
                EntityHitResult entityHitResult = ProjectileUtil.getEntityHitResult(
                    this.mc.player, playerPos, villagerPos, villagerEntity.getBoundingBox(), Entity::isPickable, playerPos.distanceToSqr(villagerPos)
                );
                if (entityHitResult == null) {
                    if (this.debug.get()) {
                        this.info("射线检测不通过");
                    }

                    HeRotationUtils.rotate(villagerEntity.getEyePosition(), () -> {
                        this.mc.gameMode.interact(
                            this.mc.player, villagerEntity, new EntityHitResult(villagerEntity, villagerEntity.getBoundingBox().getCenter()), InteractionHand.MAIN_HAND
                        );
                        this.step = Steps.EXECUTE_TRADE;
                    });
                } else {
                    if (this.debug.get()) {
                        this.info("射线检测通过");
                    }

                    HeRotationUtils.rotate(entityHitResult.getLocation(), () -> {
                        InteractionResult actionResult = this.mc.gameMode.interact(this.mc.player, villagerEntity, entityHitResult, InteractionHand.MAIN_HAND);
                        if (!actionResult.consumesAction()) {
                            this.mc.gameMode.interact(
                                this.mc.player, villagerEntity, new EntityHitResult(villagerEntity, villagerEntity.getBoundingBox().getCenter()), InteractionHand.MAIN_HAND
                            );
                            this.step = Steps.EXECUTE_TRADE;
                        } else {
                            ChatUtils.error("无法打开交易界面，重试中...");
                        }
                    });
                }

                this.setDelay(this.delay.get() * 2);
            }
        }
    }

    private void next() {
        int traderTime = this.getTraderTimeIndex();
        if (traderTime != this.curTraderTime) {
            this.curTraderTime = traderTime;
            this.warning("已进入" + getTraderTimeText(traderTime) + "，开始下一轮交易");
        }

        if (this.needClean() && this.tryPut()) {
            return;
        }

        long time = this.mcTime();
        long timeOfDay = time % 24000L;
        long day = time / 24000L;
        this.breakStep("day : " + day);
        this.breakStep("timeOfDay : " + timeOfDay);
        List<VillagerEntityWarp> validVillagerList;
        if (timeOfDay > 9000L) {
            validVillagerList = this.villagerList
                .stream()
                .filter(warp -> warp.getDay() < day || warp.getTimeOfDay() < 8900L)
                .filter(warp -> warp.getLastFailTime() < time - 100L)
                .collect(Collectors.toList());
        } else if (timeOfDay > 2020L) {
            validVillagerList = this.villagerList
                .stream()
                .filter(warp -> warp.getDay() < day || warp.getTimeOfDay() < 2000L)
                .filter(warp -> warp.getLastFailTime() < time - 100L)
                .collect(Collectors.toList());
        } else {
            validVillagerList = this.villagerList
                .stream()
                .filter(warp -> warp.getDay() < day && warp.getTimeOfDay() < 8900L)
                .filter(warp -> warp.getLastFailTime() < time - 100L)
                .collect(Collectors.toList());
        }

        Map<VillagerType, List<VillagerEntityWarp>> villagerListByType = validVillagerList.stream().collect(Collectors.groupingBy(VillagerEntityWarp::getVillagerType));
        VillagerSettingWarp settingWarp = null;

        for (Map.Entry<VillagerType, VillagerSettingWarp> entry : this.villagerSettingWarpMap.entrySet()) {
            if (villagerListByType.containsKey(entry.getKey())) {
                validVillagerList = villagerListByType.get(entry.getKey());
                settingWarp = entry.getValue();
                break;
            }
        }

        if (settingWarp != null) {
            this.curVillagerSettingWarp = settingWarp;
        } else {
            validVillagerList = villagerListByType.getOrDefault(this.villagerSettingWarp7.getType(), Collections.emptyList());
            if (!validVillagerList.isEmpty()) {
                this.curVillagerSettingWarp = this.villagerSettingWarp7;
            }
        }

        VillagerEntityWarp best = null;
        Vec3 playerPos = this.mc.player.position();
        double nearestDistance = Double.MAX_VALUE;

        for (VillagerEntityWarp warp : validVillagerList) {
            this.printLog("warpDay : {}, timeOfDay : {}", warp.getDay(), warp.getTimeOfDay());
            double distance = warp.getOperatePosCenter().distanceTo(playerPos);
            if (distance < nearestDistance) {
                best = warp;
                nearestDistance = distance;
            }
        }

        if (best == null) {
            this.warning("所有村民已交易完，等待下一次" + getTraderTimeText(traderTime == 1 ? 2 : 1));
            this.waitStartTime = this.mcTime();
            this.step = Steps.GOTO_PUT_ITEM;
        } else {
            this.printLog("find next : {}", best.getOperatePosCenter());
            this.currentVillager = best;
            BlockPos targetPos = this.currentVillager.getOperatePos();
            if (!targetPos.closerToCenterThan(this.mc.player.position(), 300.0)) {
                this.warning("寻路距离过远");
                this.toggle();
            } else {
                this.gotoTargetIfNeed(targetPos, 0, Steps.OPEN_TRADE, null);
            }
        }
    }

    private void tryNext() {
        this.step = this.waitStartTime > 0L ? Steps.WAIT : Steps.NEXT;
    }

    private void take() {
        this.openChest(this.curTakePos, screenHandler -> {
            FindItemResult findResult = InvUtils.find(this.curTakeItem);
            int needSupplyQty = this.curTakeItem == Items.BOOK ? 1 : this.curVillagerSettingWarp.getSupplyQty();
            if (findResult.found() && findResult.count() >= 64 * needSupplyQty) {
                HeInvUtils.closeCurScreen();
                if (this.curTakeItem == Items.EMERALD) {
                    this.gotoTakeIfNotFull();
                } else {
                    this.tryNext();
                }
            } else {
                ItemStack nextStack = this.nextScreenStack(value -> value.getItem() == this.curTakeItem);
                if (nextStack.isEmpty()) {
                    this.warning("无法补给");
                    this.stop();
                    this.delayStart();
                } else {
                    this.info("拿取:" + Names.get(this.curTakeItem));
                    InvUtils.shiftClick().slotId(this.getCurScreenSlot());
                    this.setDelay();
                }
            }
        });
    }

    private void gotoTakeIfNotFull() {
        FindItemResult findResult = InvUtils.find(Items.EMERALD);
        if (!findResult.found() || findResult.count() < 64 * this.curVillagerSettingWarp.getSupplyQty()) {
            this.curTakePos = this.moneyPos;
            this.curTakeItem = Items.EMERALD;
            this.gotoTargetIfNeed(this.moneyPos, this.minDistance.get(), Steps.TAKE_ITEM, "补给绿宝石");
            return;
        }

        if (this.curVillagerSettingWarp.needBuyEnchantment()) {
            FindItemResult findBookResult = InvUtils.find(Items.BOOK);
            if (!findBookResult.found() || findBookResult.count() < 64) {
                this.curTakePos = this.bookPos;
                this.curTakeItem = Items.BOOK;
                this.gotoTargetIfNeed(this.bookPos, this.minDistance.get(), Steps.TAKE_ITEM, "补给书");
                return;
            }
        }

        this.tryNext();
    }

    private boolean tryPut() {
        Vec3 playerPos = this.mc.player.position();
        ItemBo best = null;
        double nearestDistance = Double.MAX_VALUE;

        for (ItemBo buyVillagerItem : this.buyVillagerItemList) {
            ItemStack nextStack = this.findPlayerStackSkipLocked(buyVillagerItem::isSameItem);
            if (!nextStack.isEmpty()) {
                BlockPos putPos = this.putPosMap.get(buyVillagerItem);
                double distance = putPos.getCenter().distanceTo(playerPos);
                if (distance < nearestDistance) {
                    best = buyVillagerItem;
                    nearestDistance = distance;
                }
            }
        }

        if (best != null) {
            this.curPutPos = this.putPosMap.get(best);
            this.curPutVillagerItem = best;
            this.gotoTargetIfNeed(this.curPutPos, this.minDistance.get() + 1, Steps.PUT_ITEM, "前往卸货");
            return true;
        } else {
            return false;
        }
    }

    private void put() {
        if (!this.isKitPos(this.curPutPos)) {
            this.status("指定位置不是盒子, 等待自动补盒");
            this.setDelay();
        } else {
            this.openChest(this.curPutPos, screenHandler -> {
                ItemStack nextStack = this.findPlayerStackSkipLocked(stack -> this.curPutVillagerItem.isSameItem(stack));
                if (nextStack.isEmpty()) {
                    FindItemResult findResult = InvUtils.findEmpty();
                    if (findResult.found()) {
                        HeInvUtils.closeCurScreen();
                        this.gotoPutIfNeed();
                    } else {
                        HeInvUtils.closeCurScreen();
                        this.warning("无法清空背包");
                        this.stop();
                        this.delayStart();
                    }
                } else if (this.isScreenFullOfItem(screenHandler)) {
                    HeInvUtils.closeCurScreen();
                    this.status("盒子已满, 等待自动补盒");
                    this.setDelay(20);
                } else {
                    InvUtils.shiftClick().slot(this.getCurPlayerSlot());
                    this.setDelay();
                }
            });
        }
    }

    private boolean isKitPos(BlockPos pos) {
        BlockState blockState = this.mc.level.getBlockState(pos);
        return HeItemUtils.isShulkerBox(blockState.getBlock().asItem());
    }

    private boolean isScreenFullOfItem(AbstractContainerMenu screenHandler) {
        int size = this.getScreenMainSize();

        for (int slotIndex = 0; slotIndex < size; slotIndex++) {
            ItemStack stack = screenHandler.getSlot(slotIndex).getItem();
            if (stack.isEmpty()) {
                return false;
            }

            if (this.curPutVillagerItem.isSameItem(stack) && stack.getCount() < stack.getMaxStackSize()) {
                return false;
            }
        }

        return true;
    }

    private void status(String text) {
        long now = System.currentTimeMillis();
        if (now - this.lastStatusLogMillis >= 3000L) {
            this.lastStatusLogMillis = now;
            this.info(text + " : " + this.curPutPos.toShortString());
        }
    }

    private void gotoPutIfNeed() {
        if (!this.tryPut()) {
            this.gotoTakeIfNotFull();
        }
    }

    private List<VillagerEntityWarp> getVillagerEntity() {
        List<VillagerEntityWarp> villagerList = new ArrayList<>();

        for (Entity entity : this.mc.level.entitiesForRendering()) {
            if (!EntityType.VILLAGER.equals(entity.getType())) {
                continue;
            }
            double y = entity.position().y() - this.mc.player.getY();
            if (y >= -2.0 && y <= 2.0) {
                Villager villagerEntity = (Villager) entity;
                VillagerType villagerType = VillagerType.fromEntry(villagerEntity.getVillagerData().profession());
                if (villagerType == null) {
                    continue;
                }
                VillagerSettingWarp villagerSettingWarp = this.villagerSettingWarpMap.getOrDefault(villagerType, this.villagerSettingWarp7);
                if (villagerSettingWarp.isOpen() && villagerType == villagerSettingWarp.getType()) {
                    BlockPos pos = this.getOperatePos(villagerEntity, villagerType, Direction.EAST);
                    if (pos == null) {
                        pos = this.getOperatePos(villagerEntity, villagerType, Direction.SOUTH);
                    }
                    if (pos == null) {
                        pos = this.getOperatePos(villagerEntity, villagerType, Direction.WEST);
                    }
                    if (pos == null) {
                        pos = this.getOperatePos(villagerEntity, villagerType, Direction.NORTH);
                    }
                    if (pos != null) {
                        villagerList.add(new VillagerEntityWarp(villagerType, villagerEntity.getUUID(), pos));
                    }
                }
            }
        }

        return villagerList;
    }

    private BlockPos getOperatePos(Villager villagerEntity, VillagerType villagerType, Direction direction) {
        BlockPos workPos = villagerEntity.blockPosition().relative(direction);
        BlockState blockState = this.mc.level.getBlockState(workPos);
        if (blockState.getBlock().asItem() == villagerType.getItem()) {
            BlockPos operatePos = workPos.relative(direction);
            BlockPos checkPos = operatePos.offset(0, 1, 0);
            if (this.mc.level.getBlockState(checkPos).isAir()) {
                return operatePos;
            }
        }

        return null;
    }

    private void printLog(String text, Object value) {
        if (this.debug.get()) {
            log.info(text, value);
        }
    }

    private void printLog(String text, Object... values) {
        if (this.debug.get()) {
            log.info(text, values);
        }
    }
}
