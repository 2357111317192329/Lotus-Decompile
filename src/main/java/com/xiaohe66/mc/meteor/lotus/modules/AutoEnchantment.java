package com.xiaohe66.mc.meteor.lotus.modules;

import com.xiaohe66.mc.meteor.lotus.bo.ItemBo;
import com.xiaohe66.mc.meteor.lotus.modules.enchantment.AutoEnchantmentType;
import com.xiaohe66.mc.meteor.lotus.modules.enchantment.AutoEnchantmentXpSource;
import com.xiaohe66.mc.meteor.lotus.modules.step.Steps;
import com.xiaohe66.mc.meteor.lotus.util.EnchantmentUtils;
import com.xiaohe66.mc.meteor.lotus.util.HeBlockUtils;
import com.xiaohe66.mc.meteor.lotus.util.HeInvUtils;
import com.xiaohe66.mc.meteor.lotus.util.HeItemUtils;
import com.xiaohe66.mc.meteor.lotus.util.HePosUtils;
import com.xiaohe66.mc.meteor.lotus.util.LotusUtils;
import com.xiaohe66.mc.meteor.lotus.util.enchantment.EnchantmentNode;
import com.xiaohe66.mc.meteor.lotus.util.enchantment.impl.EnchantmentBookNode;
import com.xiaohe66.mc.meteor.lotus.util.enchantment.impl.EnchantmentEquipNode;
import com.xiaohe66.mc.meteor.lotus.util.enchantment.impl.EnchantmentMargeNode;

import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.EnchantmentListSetting;
import meteordevelopment.meteorclient.settings.EnumSetting;
import meteordevelopment.meteorclient.settings.IntSetting;
import meteordevelopment.meteorclient.settings.ItemSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.StringSetting;
import meteordevelopment.meteorclient.utils.Utils;
import meteordevelopment.meteorclient.utils.misc.Names;
import meteordevelopment.meteorclient.utils.player.FindItemResult;
import meteordevelopment.meteorclient.utils.player.InvUtils;
import meteordevelopment.meteorclient.utils.player.Rotations;
import meteordevelopment.meteorclient.utils.world.BlockUtils;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.client.gui.screen.ingame.AnvilScreen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.entity.decoration.ItemFrameEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.network.packet.c2s.play.RenameItemC2SPacket;
import net.minecraft.registry.RegistryKey;
import net.minecraft.screen.AnvilScreenHandler;
import net.minecraft.screen.GrindstoneScreenHandler;
import net.minecraft.screen.PlayerScreenHandler;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class AutoEnchantment extends StepModule {
    private static final Logger log = LoggerFactory.getLogger(AutoEnchantment.class);
    private static final int USE_STATE = -2;
    private static final int TAKE_BOOK_STATE = -3;
    private static final Set<Item> ENCHANTABLE_ITEMS = Set.of(
        Items.DIAMOND_PICKAXE,
        Items.DIAMOND_AXE,
        Items.DIAMOND_SHOVEL,
        Items.DIAMOND_HOE,
        Items.SHEARS,
        Items.FLINT_AND_STEEL,
        Items.DIAMOND_SWORD,
        Items.DIAMOND_SPEAR,
        Items.BOW,
        Items.CROSSBOW,
        Items.TRIDENT,
        Items.MACE,
        Items.DIAMOND_HELMET,
        Items.TURTLE_HELMET,
        Items.DIAMOND_CHESTPLATE,
        Items.ELYTRA,
        Items.DIAMOND_LEGGINGS,
        Items.DIAMOND_BOOTS,
        Items.FISHING_ROD,
        Items.BOOK,
        Items.ENCHANTED_BOOK
    );
    public final Setting<AutoEnchantmentXpSource> xpSource = sgGeneral.add(new EnumSetting.Builder<AutoEnchantmentXpSource>()
        .name("经验来源")
        .description("缺少经验时经验的来源类型")
        .defaultValue(AutoEnchantmentXpSource.杀戮光环)
        .build());
    public final Setting<Integer> dropXpDelay = sgGeneral.add(new IntSetting.Builder()
        .name("丢经验延迟")
        .description("是否给附魔后的物品改名")
        .sliderRange(0, 100)
        .defaultValue(5)
        .visible(() -> this.xpSource.get() == AutoEnchantmentXpSource.XP)
        .build());
    public final Setting<Boolean> rename = sgGeneral.add(new BoolSetting.Builder()
        .name("改名")
        .description("是否给附魔后的物品改名")
        .defaultValue(true)
        .build());
    public final Setting<String> newName = sgGeneral.add(new StringSetting.Builder()
        .name("新名称")
        .description("给附魔后的物品设置的新名称")
        .defaultValue("lotus打造的神兵")
        .build());
    public final Setting<Boolean> onlyRename = sgGeneral.add(new BoolSetting.Builder()
        .name("不附魔仅改名")
        .description("不做附魔仅做改名")
        .defaultValue(false)
        .onChanged(enabled -> {
            if (enabled) {
                this.rename.set(true);
            }
        })
        .build());
    public final Setting<Item> targetItem = sgGeneral.add(new ItemSetting.Builder()
        .name("物品")
        .description("要附魔的物品")
        .defaultValue(Items.DIAMOND_PICKAXE)
        .filter(ENCHANTABLE_ITEMS::contains)
        .visible(() -> !this.onlyRename.get())
        .build());
    public final Setting<AutoEnchantmentType> presetType = sgGeneral.add(new EnumSetting.Builder<AutoEnchantmentType>()
        .name("预设")
        .description("选择预设配置，选择后会自动更新物品和附魔选项")
        .defaultValue(AutoEnchantmentType.自定义)
        .onChanged(this::onPresetChanged)
        .visible(() -> !this.onlyRename.get())
        .build());
    public final Setting<Set<RegistryKey<Enchantment>>> selectedEnchantments = sgGeneral.add(new EnchantmentListSetting.Builder()
        .name("附魔")
        .description("选择要附魔的附魔类型，选择预设时会自动更新")
        .visible(() -> !this.onlyRename.get())
        .build());
    public final Setting<Integer> pauseTime = sgGeneral.add(new IntSetting.Builder()
        .name("暂停时间")
        .sliderRange(0, 100)
        .defaultValue(20)
        .visible(() -> !this.onlyRename.get())
        .build());
    private AnvilScreenHandler anvilLevelHandler;
    private final Map<RegistryKey<Enchantment>, BlockPos> enchantmentPosMap = new HashMap<>();
    private BlockPos supplyPos;
    private BlockPos grindPos;
    private BlockPos anvilPos;
    private BlockPos putPos;
    private final LinkedList<RegistryKey<Enchantment>> needTakeBook = new LinkedList<>();
    private int needLevel;
    private int index1;
    private int index2;
    private ItemStack itemStack1;
    private Item onlyRenameItem = Items.AIR;
    private long lastRenameTime;

    public AutoEnchantment() {
        super("A自动附魔", "自动附魔(祛魔)和改名, 附魔需要搭配附魔平台使用（但仅改名时可以随处使用）。快捷栏需要拿一些铁砧。");
        this.addStep(Steps.NEXT, this::next);
        this.addStep(Steps.TAKE_ITEM, this::takeEquip);
        this.addStep(Steps.GRIND, this::grind);
        this.addStep(Steps.TAKE_BOOK, this::takeBook);
        this.addStep(Steps.PLACE, this::placeAnvil);
        this.addStep(Steps.USE, this::useAnvil);
        this.addStep(Steps.LEVEL, this::level);
        this.addStep(Steps.PUT_ITEM, this::put);
    }

    @Override
    protected boolean useQuickStopKeybind() {
        return true;
    }

    public void onActivate() {
        if (!this.isReady()) {
            return;
        }
        this.anvilLevelHandler = new AnvilScreenHandler(-1, this.mc.player.getInventory());
        if (this.rename.get() && StringUtils.isBlank(this.newName.get())) {
            this.warning("改名时<新名称>不能为空");
            this.toggle();
            return;
        }
        if (this.onlyRename.get()) {
            if (!this.rename.get()) {
                this.warning("<仅改名>时需要勾选<改名>");
                this.toggle();
                return;
            }
            ItemStack onlyRenameItemStack = this.getItemStack(this.getMainSlot());
            if (onlyRenameItemStack.isEmpty()) {
                this.warning("主手需要拿着改名的物品");
                this.toggle();
                return;
            }
            for (BlockPos blockPos : HeBlockUtils.listPosInSphere(4, 2, this.mc.player.getBlockPos())) {
                BlockState blockState = this.mc.world.getBlockState(blockPos);
                Block block = blockState.getBlock();
                if (block == Blocks.ANVIL || block == Blocks.CHIPPED_ANVIL || block == Blocks.DAMAGED_ANVIL) {
                    this.anvilPos = blockPos;
                    this.onlyRenameItem = onlyRenameItemStack.getItem();
                    this.info("开始改名:" + Names.get(this.onlyRenameItem));
                    this.delayStart();
                    return;
                }
            }
            this.warning("身边没有铁砧");
            this.toggle();
        } else {
            this.enchantmentPosMap.clear();
            this.needTakeBook.clear();
            this.supplyPos = null;
            this.grindPos = null;
            this.anvilPos = null;
            this.putPos = null;

            for (ItemFrameEntity itemFrameEntity : this.mc.world.getEntitiesByClass(ItemFrameEntity.class, this.mc.player.getBoundingBox().expand(6.0), value -> {
                Item item = value.getHeldItemStack().getItem();
                return item == Items.REDSTONE || item == Items.REDSTONE_BLOCK;
            })) {
                ItemStack heldStack = itemFrameEntity.getHeldItemStack();
                if (heldStack.isEmpty()) {
                    continue;
                }
                if (heldStack.getItem() == Items.REDSTONE) {
                    this.getOtherChestPos(itemFrameEntity).ifPresent(pos -> this.supplyPos = pos);
                } else if (heldStack.getItem() == Items.REDSTONE_BLOCK) {
                    this.getOtherChestPos(itemFrameEntity).ifPresent(pos -> this.putPos = pos);
                }
            }

            for (BlockPos blockPos : HeBlockUtils.listPosInSphere(5, 3, this.mc.player.getBlockPos())) {
                BlockState blockState = this.mc.world.getBlockState(blockPos);
                Block block = blockState.getBlock();
                if (block == Blocks.ANVIL || block == Blocks.CHIPPED_ANVIL || block == Blocks.DAMAGED_ANVIL) {
                    this.anvilPos = blockPos;
                } else if (block == Blocks.GRINDSTONE) {
                    this.grindPos = blockPos;
                }
            }

            if (this.supplyPos == null) {
                this.warning("未识别到输入位置");
                this.toggle();
                return;
            }

            if (this.putPos == null) {
                this.warning("未识别到输出位置");
                this.toggle();
                return;
            }

            if (this.anvilPos == null) {
                this.warning("未识别到铁砧");
                this.toggle();
                return;
            }

            if (this.grindPos == null) {
                this.warning("未识别到砂轮");
                this.toggle();
                return;
            }

            Map<ItemBo, BlockPos> kitPosMap = HePosUtils.getItemFrameKitPosMap(6);
            if (kitPosMap.isEmpty()) {
                this.warning("未识别到附魔书");
                this.toggle();
                return;
            }

            for (Map.Entry<ItemBo, BlockPos> entry : kitPosMap.entrySet()) {
                this.enchantmentPosMap.put(entry.getKey().getEnchantment(), entry.getValue());
            }

            this.delayStart();
        }
    }

    private Optional<BlockPos> getOtherChestPos(ItemFrameEntity itemFrameEntity) {
        Optional<BlockPos> chestPos = HePosUtils.getOtherChestPos(itemFrameEntity);
        if (chestPos.isPresent()) {
            return chestPos;
        }
        BlockPos shulkerPos = itemFrameEntity.getBlockPos().add(0, -2, 0);
        BlockState shulkerState = this.mc.world.getBlockState(shulkerPos);
        return Utils.isShulker(shulkerState.getBlock().asItem()) ? Optional.of(shulkerPos) : Optional.empty();
    }

    private void onPresetChanged(AutoEnchantmentType presetType) {
        if (!presetType.getAll().equals(this.selectedEnchantments.get())) {
            this.selectedEnchantments.set(presetType.getAll());
        }
    }

    private void put() {
        this.openChest(this.putPos, screenHandler -> {
            ItemStack nextDoneStack = this.nextDoneStack();
            if (!nextDoneStack.isEmpty()) {
                this.info("卸货");
                InvUtils.shiftClick().slot(this.getCurPlayerSlot());
                this.setDelay();
            } else {
                this.delayCloseNext(Steps.NEXT);
                this.setCloseScreenAfterDelay(this.pauseTime.get());
            }
        });
    }

    private ItemStack nextDoneStack() {
        Item item = this.targetItem.get();
        return this.findPlayerStackSkipLocked(value -> {
            if (value.getItem() == item) {
                Set<RegistryKey<Enchantment>> enchantments = EnchantmentUtils.getEnchantment(value);
                return enchantments.equals(this.selectedEnchantments.get());
            }
            return false;
        });
    }

    private void level() {
        if (this.xpSource.get() == AutoEnchantmentXpSource.XP) {
            if (this.needLevel <= this.mc.player.experienceLevel) {
                this.delayNext(Steps.NEXT);
            } else {
                FindItemResult findResult = InvUtils.findInHotbar(Items.EXPERIENCE_BOTTLE);
                if (findResult.found()) {
                    if (findResult.getHand() == null) {
                        InvUtils.swap(findResult.slot(), false);
                    } else {
                        Rotations.rotate(this.mc.player.getYaw(), 90.0, () -> this.mc.interactionManager.interactItem(this.mc.player, findResult.getHand()));
                    }
                    this.setDelay(this.dropXpDelay.get());
                } else {
                    FindItemResult findResult2 = InvUtils.find(value -> value.getItem() == Items.EXPERIENCE_BOTTLE, 0, 36);
                    if (findResult2.found()) {
                        HeInvUtils.swapTo(findResult2.slot());
                        this.setDelay();
                    } else {
                        this.warning("缺少XP");
                        this.toggle();
                    }
                }
            }
        } else {
            if (this.needLevel > this.mc.player.experienceLevel) {
                LotusUtils.enableKillAura();
                this.setDelay();
            } else {
                LotusUtils.disableKillAura();
                this.delayNext(Steps.NEXT);
            }
        }
    }

    private void placeAnvil() {
        FindItemResult findResult = InvUtils.find(Items.ANVIL);
        if (!findResult.found()) {
            this.warning("缺少铁砧");
            this.toggle();
        } else if (!BlockUtils.canPlace(this.anvilPos, true)) {
            this.warning("无法放置铁砧");
            this.toggle();
        } else {
            LotusUtils.disableKillAura();
            if (InvUtils.testInMainHand(Items.ANVIL)) {
                this.info("放置铁砧");
                HeBlockUtils.place(this.anvilPos, findResult.slot(), true, Direction.DOWN);
                this.delayNext(Steps.USE);
            } else {
                HeInvUtils.swapTo(findResult.slot());
                this.setDelay();
            }
        }
    }

    private void useAnvil() {
        ItemStack index1Stack = this.getItemStack(this.index1);
        ItemStack index2Stack = ItemStack.EMPTY;
        if (!this.onlyRename.get()) {
            index2Stack = this.getItemStack(this.index2);
        }

        String text = null;
        if (this.rename.get()) {
            text = this.newName.get();
        }

        int levelCost = this.getLevelCost(index1Stack, index2Stack, text);
        if (levelCost > this.mc.player.experienceLevel) {
            this.needLevel = levelCost;
            this.delayCloseNext(Steps.LEVEL);
            return;
        }

        if (!(this.mc.player.currentScreenHandler instanceof AnvilScreenHandler screenHandler)) {
            if (this.mc.world.getBlockState(this.anvilPos).isAir()) {
                this.info("补放铁砧");
                this.delayNext(Steps.PLACE);
            } else {
                this.rotateAndOpen(this.anvilPos);
                this.setDelay();
            }
            return;
        }

        if (screenHandler.getSlot(0).getStack() == ItemStack.EMPTY) {
            if (this.getItemStack(this.index1).getItem() != this.itemStack1.getItem()) {
                this.delayCloseNext(Steps.NEXT);
                return;
            }
            InvUtils.shiftClick().slot(this.index1);
            this.setDelay();
        } else if (!this.onlyRename.get() && screenHandler.getSlot(1).getStack() == ItemStack.EMPTY) {
            if (this.getItemStack(this.index2).getItem() != index2Stack.getItem()) {
                this.delayCloseNext(Steps.NEXT);
                return;
            }
            InvUtils.shiftClick().slot(this.index2);
            this.setDelay();
        } else {
            if (this.rename.get()) {
                ItemStack resultStack = screenHandler.getSlot(2).getStack();
                if (resultStack.getItem() != Items.ENCHANTED_BOOK) {
                    Text customName = resultStack.getCustomName();
                    if (customName == null || !Objects.equals(text, customName.getString())) {
                        long now = System.currentTimeMillis();
                        if (now - this.lastRenameTime < 1000L) {
                            this.warning("改名超时...");
                            this.setDelay();
                            return;
                        }
                        this.lastRenameTime = now;
                        this.info("改名");
                        screenHandler.setNewItemName(text);
                        TextFieldWidget nameField = ((AnvilScreen) this.mc.currentScreen).nameField;
                        nameField.setText(text);
                        nameField.setCursorToEnd(false);
                        this.mc.player.networkHandler.sendPacket(new RenameItemC2SPacket(text));
                        this.setDelay();
                        return;
                    }
                }
            }

            if (screenHandler.getLevelCost() > this.mc.player.experienceLevel) {
                this.needLevel = screenHandler.getLevelCost();
                this.delayCloseNext(Steps.LEVEL);
            } else {
                InvUtils.shiftClick().slotId(2);
                this.lastRenameTime = 0L;
                if (this.onlyRename.get()) {
                    this.delayNext(Steps.NEXT);
                } else {
                    this.delayCloseNext(Steps.NEXT);
                }
            }
        }
    }

    private void grind() {
        if (this.mc.player.currentScreenHandler instanceof GrindstoneScreenHandler screenHandler) {
            if (screenHandler.getSlot(0).getStack() == ItemStack.EMPTY) {
                if (this.getItemStack(this.index1).getItem() != this.itemStack1.getItem()) {
                    this.delayCloseNext(Steps.NEXT);
                    return;
                }
                InvUtils.shiftClick().slot(this.index1);
                this.setDelay();
            } else {
                this.info("祛魔！");
                InvUtils.shiftClick().slotId(2);
                this.delayCloseNext(Steps.NEXT);
            }
        } else if (this.mc.world.getBlockState(this.grindPos).getBlock() != Blocks.GRINDSTONE) {
            this.breakStep("砂轮位置错误");
        } else {
            this.rotateAndOpen(this.grindPos);
            this.setDelay();
        }
    }

    private void takeEquip() {
        Item item = this.targetItem.get();
        this.openChest(this.supplyPos, screenHandler -> {
            ItemStack nextStack = this.nextScreenStack(value -> value.getItem() == item);
            if (nextStack.isEmpty()) {
                this.warning("无法补给<" + Names.get(item) + ">");
                this.setDelay();
            } else {
                InvUtils.shiftClick().slotId(this.getCurScreenSlot());
                this.info("拿取装备");
                this.delayCloseNext(Steps.NEXT);
            }
        });
    }

    private void takeBook() {
        if (this.needTakeBook.isEmpty()) {
            this.delayCloseNext(Steps.NEXT);
        } else {
            RegistryKey<Enchantment> needBook = this.needTakeBook.getFirst();
            BlockPos kitPos = this.enchantmentPosMap.get(needBook);
            if (this.mc.player.currentScreenHandler instanceof PlayerScreenHandler) {
                if (kitPos == null) {
                    this.warning("找不到<" + Names.get(needBook) + ">容器");
                    this.toggle();
                    return;
                }
                if (!HeItemUtils.isShulkerBox(this.mc.world.getBlockState(kitPos).getBlock().asItem())) {
                    this.warning("找不到<" + Names.get(needBook) + ">容器");
                    this.setDelay();
                    return;
                }
            }

            this.openChest(kitPos, screenHandler -> {
                ItemStack nextBookStack = this.nextNeedBook(needBook);
                if (nextBookStack.isEmpty()) {
                    this.warning("无法拿取<" + Names.get(needBook) + ">");
                    this.setDelay();
                } else {
                    this.info("拿取<" + Names.get(needBook) + ">");
                    InvUtils.shiftClick().slotId(this.getCurScreenSlot());
                    this.needTakeBook.poll();
                    if (this.needTakeBook.isEmpty()) {
                        this.delayCloseNext(Steps.NEXT);
                    } else {
                        this.delayCloseNext(Steps.TAKE_BOOK);
                    }
                }
            });
        }
    }

    private ItemStack nextNeedBook(RegistryKey<Enchantment> needBook) {
        return this.nextScreenStack(value -> {
            if (value.getItem() == Items.ENCHANTED_BOOK) {
                Set<RegistryKey<Enchantment>> enchantments = EnchantmentUtils.getEnchantment(value);
                return enchantments.contains(needBook);
            }
            return false;
        });
    }

    private void next() {
        if (this.onlyRename.get()) {
            ItemStack nextStack = this.findPlayerStack(value -> {
                if (value.getItem() != this.onlyRenameItem) {
                    return false;
                }
                Text customName = value.getCustomName();
                boolean alreadyRenamed = customName != null && this.newName.get().equals(customName.getString());
                return !alreadyRenamed;
            });
            if (nextStack.isEmpty()) {
                this.breakStep("改名完毕");
                this.closeScreen();
                this.toggle();
            } else {
                this.setIndex1(this.getCurPlayerSlot());
                this.delayNext(Steps.USE);
            }
        } else {
            ItemStack targetStack = this.findPlayerStackSkipLocked(value -> value.getItem() == this.targetItem.get());
            if (targetStack.isEmpty()) {
                this.delayNext(Steps.TAKE_ITEM);
            } else {
                Set<RegistryKey<Enchantment>> targetEnchantments = this.selectedEnchantments.get();
                Set<RegistryKey<Enchantment>> itemEnchantments = EnchantmentUtils.getEnchantment(targetStack);
                if (!targetEnchantments.containsAll(itemEnchantments)) {
                    this.setIndex1(this.getCurPlayerSlot());
                    this.delayNext(Steps.GRIND);
                } else {
                    Set<RegistryKey<Enchantment>> itemAllEnchantments = EnchantmentUtils.getEnchantment(targetStack, true);
                    if (itemAllEnchantments.containsAll(targetEnchantments)) {
                        this.delayNext(Steps.PUT_ITEM);
                    } else {
                        HashSet<RegistryKey<Enchantment>> missingEnchantments = new HashSet<>(targetEnchantments);
                        missingEnchantments.removeAll(itemAllEnchantments);
                        EnchantmentMargeNode margeNode = EnchantmentUtils.bestStepSimple(targetStack, missingEnchantments);
                        this.getSlotOrMarge(margeNode);
                    }
                }
            }
        }
    }

    private int getSlotOrMarge(EnchantmentNode enchantmentNode) {
        if (enchantmentNode instanceof EnchantmentMargeNode margeNode) {
            if (margeNode.getLeft() instanceof EnchantmentEquipNode) {
                int rightSlot = this.getSlotOrMarge(margeNode.getRight());
                if (rightSlot >= 0) {
                    int playerSlot = this.getCurPlayerSlot();
                    this.setIndex1(playerSlot);
                    this.setIndex2(rightSlot);
                    this.step = Steps.USE;
                    return -2;
                } else if (rightSlot == -3) {
                    this.step = Steps.TAKE_BOOK;
                    return -3;
                } else if (rightSlot == -2) {
                    return -2;
                } else {
                    this.error("意外的状态(equip), right :" + rightSlot);
                    return rightSlot;
                }
            } else {
                int bookSlot = HeInvUtils.findBookSlot(margeNode.getAllEnchantmentKey());
                if (bookSlot >= 0) {
                    return bookSlot;
                } else {
                    int leftSlot = this.getSlotOrMarge(margeNode.getLeft());
                    if (leftSlot == -2) {
                        return -2;
                    } else {
                        int rightSlot = this.getSlotOrMarge(margeNode.getRight());
                        if (rightSlot == -2) {
                            return -2;
                        } else if (leftSlot == -3 || rightSlot == -3) {
                            this.step = Steps.TAKE_BOOK;
                            return -3;
                        } else if (leftSlot < 0) {
                            this.error("意外的状态(book), left :" + leftSlot);
                            return leftSlot;
                        } else if (rightSlot < 0) {
                            this.error("意外的状态(book), right :" + rightSlot);
                            return rightSlot;
                        } else {
                            this.setIndex1(leftSlot);
                            this.setIndex2(rightSlot);
                            this.step = Steps.USE;
                            return -2;
                        }
                    }
                }
            }
        } else if (enchantmentNode instanceof EnchantmentBookNode bookNode) {
            int bookSlot = HeInvUtils.findBookSlot(bookNode.getEnchantmentKey());
            if (bookSlot >= 0) {
                return bookSlot;
            } else {
                this.needTakeBook.add(bookNode.getEnchantmentKey());
                return -3;
            }
        } else {
            throw new IllegalStateException("不可能的情况");
        }
    }

    private void setIndex1(int slot) {
        this.index1 = slot;
        this.itemStack1 = this.getItemStack(slot);
    }

    private void setIndex2(int slot) {
        this.index2 = slot;
    }

    private int getLevelCost(ItemStack firstStack, ItemStack secondStack, String text) {
        this.anvilLevelHandler.getSlot(0).setStack(firstStack);
        if (!secondStack.isEmpty()) {
            this.anvilLevelHandler.getSlot(1).setStack(secondStack);
        }
        if (text != null) {
            this.anvilLevelHandler.setNewItemName(text);
        }
        this.anvilLevelHandler.updateResult();
        return this.anvilLevelHandler.getLevelCost();
    }

    @Override
    public void onDeactivate() {
        super.onDeactivate();
        LotusUtils.disableKillAura();
    }
}
