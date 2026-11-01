package com.xiaohe66.mc.meteor.lotus.modules;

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
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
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
import java.util.Map.Entry;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.settings.EnumSetting.Builder;
import meteordevelopment.meteorclient.utils.Utils;
import meteordevelopment.meteorclient.utils.misc.Names;
import meteordevelopment.meteorclient.utils.player.FindItemResult;
import meteordevelopment.meteorclient.utils.player.InvUtils;
import meteordevelopment.meteorclient.utils.player.Rotations;
import meteordevelopment.meteorclient.utils.world.BlockUtils;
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
   private final SettingGroup sgGeneral = this.settings.getDefaultGroup();
   public final Setting<AutoEnchantmentXpSource> xpSource = this.sgGeneral
      .add(((Builder)((Builder)((Builder)new Builder().name("经验来源")).description("缺少经验时经验的来源类型")).defaultValue(AutoEnchantmentXpSource.杀戮光环)).build());
   public final Setting<Integer> dropXpDelay = this.sgGeneral
      .add(
         new meteordevelopment.meteorclient.settings.IntSetting.Builder()
            .name("丢经验延迟")
            .description("是否给附魔后的物品改名")
            .sliderRange(0, 100)
            .defaultValue(5)
            .visible(() -> this.xpSource.get() == AutoEnchantmentXpSource.XP)
            .build()
      );
   public final Setting<Boolean> rename = this.sgGeneral
      .add(new meteordevelopment.meteorclient.settings.BoolSetting.Builder().name("改名").description("是否给附魔后的物品改名").defaultValue(true).build());
   public final Setting<String> newName = this.sgGeneral
      .add(new meteordevelopment.meteorclient.settings.StringSetting.Builder().name("新名称").description("给附魔后的物品设置的新名称").defaultValue("lotus打造的神兵").build());
   public final Setting<Boolean> onlyRename = this.sgGeneral
      .add(new meteordevelopment.meteorclient.settings.BoolSetting.Builder().name("不附魔仅改名").description("不做附魔仅做改名").defaultValue(false).onChanged(var1 -> {
         if (var1) {
            this.rename.set(true);
         }
      }).build());
   public final Setting<Item> targetItem = this.sgGeneral
      .add(
         new meteordevelopment.meteorclient.settings.ItemSetting.Builder()
            .name("物品")
            .description("要附魔的物品")
            .defaultValue(Items.DIAMOND_PICKAXE)
            .filter(ENCHANTABLE_ITEMS::contains)
            .visible(() -> !this.onlyRename.get())
            .build()
      );
   public final Setting<AutoEnchantmentType> presetType = this.sgGeneral
      .add(
         ((Builder)((Builder)((Builder<AutoEnchantmentType>)((Builder)((Builder)new Builder().name("预设")).description("选择预设配置，选择后会自动更新物品和附魔选项"))
                     .defaultValue(AutoEnchantmentType.自定义))
                  .onChanged(this::onPresetChanged))
               .visible(() -> !this.onlyRename.get()))
            .build()
      );
   public final Setting<Set<RegistryKey<Enchantment>>> selectedEnchantments = this.sgGeneral
      .add(
         new meteordevelopment.meteorclient.settings.EnchantmentListSetting.Builder()
            .name("附魔")
            .description("选择要附魔的附魔类型，选择预设时会自动更新")
            .visible(() -> !this.onlyRename.get())
            .build()
      );
   public final Setting<Integer> pauseTime = this.sgGeneral
      .add(
         new meteordevelopment.meteorclient.settings.IntSetting.Builder()
            .name("暂停时间")
            .sliderRange(0, 100)
            .defaultValue(20)
            .visible(() -> !this.onlyRename.get())
            .build()
      );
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

   @Override
   public void onActivate() {
      if (this.isReady()) {
         this.anvilLevelHandler = new AnvilScreenHandler(-1, this.mc.player.getInventory());
         if (this.rename.get() && StringUtils.isBlank(this.newName.get())) {
            this.warning("改名时<新名称>不能为空");
            this.toggle();
         } else {
            if (!this.onlyRename.get()) {
               this.enchantmentPosMap.clear();
               this.needTakeBook.clear();
               this.supplyPos = null;
               this.grindPos = null;
               this.anvilPos = null;
               this.putPos = null;

               for (ItemFrameEntity var10 : this.mc.world.getEntitiesByClass(ItemFrameEntity.class, this.mc.player.getBoundingBox().expand(6.0), var0 -> {
                  Item var1x = var0.getHeldItemStack().getItem();
                  return var1x == Items.REDSTONE || var1x == Items.REDSTONE_BLOCK;
               })) {
                  ItemStack var13 = var10.getHeldItemStack();
                  if (!var13.isEmpty()) {
                     if (var13.getItem() == Items.REDSTONE) {
                        this.getOtherChestPos(var10).ifPresent(var1x -> this.supplyPos = var1x);
                     } else if (var13.getItem() == Items.REDSTONE_BLOCK) {
                        this.getOtherChestPos(var10).ifPresent(var1x -> this.putPos = var1x);
                     }
                  }
               }

               for (BlockPos var14 : HeBlockUtils.listPosInSphere(5, 3, this.mc.player.getBlockPos())) {
                  BlockState var16 = this.mc.world.getBlockState(var14);
                  Block var18 = var16.getBlock();
                  if (var18 == Blocks.ANVIL || var18 == Blocks.CHIPPED_ANVIL || var18 == Blocks.DAMAGED_ANVIL) {
                     this.anvilPos = var14;
                  } else if (var18 == Blocks.GRINDSTONE) {
                     this.grindPos = var14;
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

               Map<ItemBo, BlockPos> var12 = HePosUtils.getItemFrameKitPosMap(6);
               if (var12.isEmpty()) {
                  this.warning("未识别到附魔书");
                  this.toggle();
                  return;
               }

               for (Entry var17 : var12.entrySet()) {
                  this.enchantmentPosMap.put(((ItemBo)var17.getKey()).getEnchantment(), (BlockPos)var17.getValue());
               }

               this.delayStart();
            } else {
               if (!this.rename.get()) {
                  this.warning("<仅改名>时需要勾选<改名>");
                  this.toggle();
                  return;
               }

               ItemStack var1 = this.getItemStack(this.getMainSlot());
               if (var1.isEmpty()) {
                  this.warning("主手需要拿着改名的物品");
                  this.toggle();
                  return;
               }

               for (BlockPos var4 : HeBlockUtils.listPosInSphere(4, 2, this.mc.player.getBlockPos())) {
                  BlockState var5 = this.mc.world.getBlockState(var4);
                  Block var6 = var5.getBlock();
                  if (var6 == Blocks.ANVIL || var6 == Blocks.CHIPPED_ANVIL || var6 == Blocks.DAMAGED_ANVIL) {
                     this.anvilPos = var4;
                     this.onlyRenameItem = var1.getItem();
                     this.info("开始改名:" + Names.get(this.onlyRenameItem));
                     this.delayStart();
                     return;
                  }
               }

               this.warning("身边没有铁砧");
               this.toggle();
            }
         }
      }
   }

   private Optional<BlockPos> getOtherChestPos(ItemFrameEntity var1) {
      Optional var2 = HePosUtils.getOtherChestPos(var1);
      if (var2.isPresent()) {
         return var2;
      }

      BlockPos var3 = var1.getBlockPos().add(0, -2, 0);
      BlockState var4 = this.mc.world.getBlockState(var3);
      return Utils.isShulker(var4.getBlock().asItem()) ? Optional.of(var3) : Optional.empty();
   }

   private void onPresetChanged(AutoEnchantmentType newType) {
      if (!newType.getAll().equals(this.selectedEnchantments.get())) {
         this.selectedEnchantments.set(newType.getAll());
      }
   }

   private void put() {
      this.openChest(this.putPos, var1 -> {
         ItemStack var2 = this.nextDoneStack();
         if (!var2.isEmpty()) {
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
      Item var1 = this.targetItem.get();
      return this.findPlayerStackSkipLocked(var2 -> {
         if (var2.getItem() == var1) {
            Set var3 = EnchantmentUtils.getEnchantment(var2);
            return var3.equals(this.selectedEnchantments.get());
         } else {
            return false;
         }
      });
   }

   private void level() {
      if (this.xpSource.get() == AutoEnchantmentXpSource.XP) {
         if (this.needLevel <= this.mc.player.experienceLevel) {
            this.delayNext(Steps.NEXT);
         } else {
            FindItemResult var1 = InvUtils.findInHotbar(Items.EXPERIENCE_BOTTLE);
            if (var1.found()) {
               if (var1.getHand() == null) {
                  InvUtils.swap(var1.slot(), false);
               } else {
                  Rotations.rotate(this.mc.player.getYaw(), 90.0, () -> this.mc.interactionManager.interactItem(this.mc.player, var1.getHand()));
               }

               this.setDelay(this.dropXpDelay.get());
            } else {
               FindItemResult var2 = InvUtils.find(var0 -> var0.getItem() == Items.EXPERIENCE_BOTTLE, 0, 36);
               if (var2.found()) {
                  HeInvUtils.swapTo(var2.slot());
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
      FindItemResult var1 = InvUtils.find(Items.ANVIL);
      if (!var1.found()) {
         this.warning("缺少铁砧");
         this.toggle();
      } else if (!BlockUtils.canPlace(this.anvilPos, true)) {
         this.warning("无法放置铁砧");
         this.toggle();
      } else {
         LotusUtils.disableKillAura();
         if (InvUtils.testInMainHand(Items.ANVIL)) {
            this.info("放置铁砧");
            HeBlockUtils.place(this.anvilPos, var1.slot(), true, Direction.DOWN);
            this.delayNext(Steps.USE);
         } else {
            HeInvUtils.swapTo(var1.slot());
            this.setDelay();
         }
      }
   }

   private void useAnvil() {
      ItemStack var1 = this.getItemStack(this.index1);
      ItemStack var2 = ItemStack.EMPTY;
      if (!this.onlyRename.get()) {
         var2 = this.getItemStack(this.index2);
      }

      String var3 = null;
      if (this.rename.get()) {
         var3 = this.newName.get();
      }

      int var4 = this.getLevelCost(var1, var2, var3);
      if (var4 > this.mc.player.experienceLevel) {
         this.needLevel = var4;
         this.delayCloseNext(Steps.LEVEL);
      } else if (!(this.mc.player.currentScreenHandler instanceof AnvilScreenHandler var5)) {
         if (this.mc.world.getBlockState(this.anvilPos).isAir()) {
            this.info("补放铁砧");
            this.delayNext(Steps.PLACE);
         } else {
            this.rotateAndOpen(this.anvilPos);
            this.setDelay();
         }
      } else {
         if (var5.getSlot(0).getStack() == ItemStack.EMPTY) {
            if (this.getItemStack(this.index1).getItem() != this.itemStack1.getItem()) {
               this.delayCloseNext(Steps.NEXT);
               return;
            }

            InvUtils.shiftClick().slot(this.index1);
            this.setDelay();
         } else if (!this.onlyRename.get() && var5.getSlot(1).getStack() == ItemStack.EMPTY) {
            if (this.getItemStack(this.index2).getItem() != var2.getItem()) {
               this.delayCloseNext(Steps.NEXT);
               return;
            }

            InvUtils.shiftClick().slot(this.index2);
            this.setDelay();
         } else {
            if (this.rename.get()) {
               ItemStack var11 = var5.getSlot(2).getStack();
               if (var11.getItem() != Items.ENCHANTED_BOOK) {
                  Text var7 = var11.getCustomName();
                  if (var7 == null || !Objects.equals(var3, var7.getString())) {
                     long var8 = System.currentTimeMillis();
                     if (var8 - this.lastRenameTime < 1000L) {
                        this.warning("改名超时...");
                        this.setDelay();
                        return;
                     }

                     this.lastRenameTime = var8;
                     this.info("改名");
                     var5.setNewItemName(var3);
                     TextFieldWidget var10 = ((AnvilScreen)this.mc.currentScreen).nameField;
                     var10.setText(var3);
                     var10.setCursorToEnd(false);
                     this.mc.player.networkHandler.sendPacket(new RenameItemC2SPacket(var3));
                     this.setDelay();
                     return;
                  }
               }
            }

            if (var5.getLevelCost() > this.mc.player.experienceLevel) {
               this.needLevel = var5.getLevelCost();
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
   }

   private void grind() {
      if (this.mc.player.currentScreenHandler instanceof GrindstoneScreenHandler var1) {
         if (var1.getSlot(0).getStack() == ItemStack.EMPTY) {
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
      Item var1 = this.targetItem.get();
      this.openChest(this.supplyPos, var2 -> {
         ItemStack var3 = this.findScreenStack(var1xx -> var1xx.getItem() == var1);
         if (var3.isEmpty()) {
            this.warning("无法补给<" + Names.get(var1) + ">");
            this.setDelay();
         } else {
            int var4 = this.getCurScreenSlot();
            InvUtils.shiftClick().slotId(var4);
            this.info("拿取装备");
            this.delayCloseNext(Steps.NEXT);
         }
      });
   }

   private void takeBook() {
      if (this.needTakeBook.isEmpty()) {
         this.delayCloseNext(Steps.NEXT);
      } else {
         RegistryKey var1 = this.needTakeBook.getFirst();
         BlockPos var2 = this.enchantmentPosMap.get(var1);
         if (this.mc.player.currentScreenHandler instanceof PlayerScreenHandler) {
            if (var2 == null) {
               this.warning("找不到<" + Names.get(var1) + ">容器");
               this.toggle();
               return;
            }

            if (!HeItemUtils.isShulkerBox(this.mc.world.getBlockState(var2).getBlock().asItem())) {
               this.warning("找不到<" + Names.get(var1) + ">容器");
               this.setDelay();
               return;
            }
         }

         this.openChest(var2, var2x -> {
            ItemStack var3 = this.nextNeedBook(var1);
            if (var3.isEmpty()) {
               this.warning("无法拿取<" + Names.get(var1) + ">");
               this.setDelay();
            } else {
               this.info("拿取<" + Names.get(var1) + ">");
               int var4 = this.getCurScreenSlot();
               InvUtils.shiftClick().slotId(var4);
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
      return this.findScreenStack(var1 -> {
         if (var1.getItem() == Items.ENCHANTED_BOOK) {
            Set var2 = EnchantmentUtils.getEnchantment(var1);
            return var2.contains(needBook);
         } else {
            return false;
         }
      });
   }

   private void next() {
      if (this.onlyRename.get()) {
         ItemStack var7 = this.findPlayerStack(var1x -> {
            if (var1x.getItem() != this.onlyRenameItem) {
               return false;
            }

            Text var2x = var1x.getCustomName();
            boolean var3x = var2x != null && this.newName.get().equals(var2x.getString());
            return !var3x;
         });
         if (var7.isEmpty()) {
            this.breakStep("改名完毕");
            this.closeScreen();
            this.toggle();
         } else {
            this.setIndex1(this.getCurPlayerSlot());
            this.delayNext(Steps.USE);
         }
      } else {
         ItemStack var1 = this.findPlayerStackSkipLocked(var1x -> var1x.getItem() == this.targetItem.get());
         if (var1.isEmpty()) {
            this.delayNext(Steps.TAKE_ITEM);
         } else {
            Set var2 = this.selectedEnchantments.get();
            Set var3 = EnchantmentUtils.getEnchantment(var1);
            if (!var2.containsAll(var3)) {
               this.setIndex1(this.getCurPlayerSlot());
               this.delayNext(Steps.GRIND);
            } else {
               Set var4 = EnchantmentUtils.getEnchantment(var1, true);
               if (var4.containsAll(var2)) {
                  this.delayNext(Steps.PUT_ITEM);
               } else {
                  Set var5 = new HashSet(var2);
                  var5.removeAll(var4);
                  EnchantmentMargeNode var6 = EnchantmentUtils.bestStepSimple(var1, var5);
                  this.getSlotOrMarge(var6);
               }
            }
         }
      }
   }

   private int getSlotOrMarge(EnchantmentNode node) {
      if (node instanceof EnchantmentMargeNode var2) {
         if (var2.getLeft() instanceof EnchantmentEquipNode) {
            int var8 = this.getSlotOrMarge(var2.getRight());
            if (var8 >= 0) {
               int var9 = this.getCurPlayerSlot();
               this.setIndex1(var9);
               this.setIndex2(var8);
               this.step = Steps.USE;
               return -2;
            }

            if (var8 == -3) {
               this.step = Steps.TAKE_BOOK;
               return -3;
            }

            if (var8 == -2) {
               return -2;
            }

            this.error("意外的状态(equip), right :" + var8);
            return var8;
         } else {
            int var7 = HeInvUtils.findBookSlot(var2.getAllEnchantmentKey());
            if (var7 >= 0) {
               return var7;
            } else {
               int var5 = this.getSlotOrMarge(var2.getLeft());
               if (var5 == -2) {
                  return -2;
               } else {
                  int var6 = this.getSlotOrMarge(var2.getRight());
                  if (var6 == -2) {
                     return -2;
                  } else if (var5 == -3 || var6 == -3) {
                     this.step = Steps.TAKE_BOOK;
                     return -3;
                  } else if (var5 < 0) {
                     this.error("意外的状态(book), left :" + var5);
                     return var5;
                  } else if (var6 < 0) {
                     this.error("意外的状态(book), right :" + var6);
                     return var6;
                  } else {
                     this.setIndex1(var5);
                     this.setIndex2(var6);
                     this.step = Steps.USE;
                     return -2;
                  }
               }
            }
         }
      } else if (node instanceof EnchantmentBookNode var3) {
         int var4 = HeInvUtils.findBookSlot(var3.getEnchantmentKey());
         if (var4 >= 0) {
            return var4;
         }

         this.needTakeBook.add(var3.getEnchantmentKey());
         return -3;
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

   private int getLevelCost(ItemStack firstStack, ItemStack secondStack, String newName) {
      this.anvilLevelHandler.getSlot(0).setStack(firstStack);
      if (!secondStack.isEmpty()) {
         this.anvilLevelHandler.getSlot(1).setStack(secondStack);
      }

      if (newName != null) {
         this.anvilLevelHandler.setNewItemName(newName);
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
