package com.xiaohe66.mc.meteor.lotus;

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
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class AutoEnchantment extends StepModule {
   private static final Logger LOGGER = LoggerFactory.getLogger(AutoEnchantment.class);
   private static final int v = -2;
   private static final int w = -3;
   private static final Set<Item> items = Set.of(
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
   private final SettingGroup defaultSettingGroup2 = this.settings.getDefaultGroup();
   public final Setting<AutoEnchantmentXpSource> xpSource = this.defaultSettingGroup2
      .add(((Builder)((Builder)((Builder)new Builder().name("经验来源")).description("缺少经验时经验的来源类型")).defaultValue(AutoEnchantmentXpSource.a)).build());
   public final Setting<Integer> xpThrowDelay = this.defaultSettingGroup2
      .add(
         ((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)new meteordevelopment.meteorclient.settings.IntSetting.Builder()
                        .name("丢经验延迟"))
                     .description("是否给附魔后的物品改名"))
                  .sliderRange(0, 100)
                  .defaultValue(5))
               .visible(() -> this.xpSource.get() == AutoEnchantmentXpSource.b))
            .build()
      );
   public final Setting<Boolean> renameItem = this.defaultSettingGroup2
      .add(
         ((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)new meteordevelopment.meteorclient.settings.BoolSetting.Builder()
                     .name("改名"))
                  .description("是否给附魔后的物品改名"))
               .defaultValue(true))
            .build()
      );
   public final Setting<String> newItemName = this.defaultSettingGroup2
      .add(
         ((meteordevelopment.meteorclient.settings.StringSetting.Builder)((meteordevelopment.meteorclient.settings.StringSetting.Builder)((meteordevelopment.meteorclient.settings.StringSetting.Builder)new meteordevelopment.meteorclient.settings.StringSetting.Builder()
                     .name("新名称"))
                  .description("给附魔后的物品设置的新名称"))
               .defaultValue("lotus打造的神兵"))
            .build()
      );
   public final Setting<Boolean> renameOnly = this.defaultSettingGroup2
      .add(
         ((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)new meteordevelopment.meteorclient.settings.BoolSetting.Builder()
                        .name("不附魔仅改名"))
                     .description("不做附魔仅做改名"))
                  .defaultValue(false))
               .onChanged(value -> {
                  if (value) {
                     this.renameItem.set(true);
                  }
               }))
            .build()
      );
   public final Setting<Item> targetItem = this.defaultSettingGroup2
      .add(
         ((meteordevelopment.meteorclient.settings.ItemSetting.Builder)((meteordevelopment.meteorclient.settings.ItemSetting.Builder)((meteordevelopment.meteorclient.settings.ItemSetting.Builder)((meteordevelopment.meteorclient.settings.ItemSetting.Builder)new meteordevelopment.meteorclient.settings.ItemSetting.Builder()
                        .name("物品"))
                     .description("要附魔的物品"))
                  .defaultValue(Items.DIAMOND_PICKAXE))
               .filter(items::contains)
               .visible(() -> !(Boolean)this.renameOnly.get()))
            .build()
      );
   public final Setting<AutoEnchantmentType> enchantmentPreset = this.defaultSettingGroup2
      .add(
         new Builder<AutoEnchantmentType>().name("预设").description("选择预设配置，选择后会自动更新物品和附魔选项").defaultValue(AutoEnchantmentType.a)
                  .onChanged(this::a)
               .visible(() -> !(Boolean)this.renameOnly.get())
            .build()
      );
   public final Setting<Set<RegistryKey<Enchantment>>> targetEnchantments = this.defaultSettingGroup2
      .add(
         ((meteordevelopment.meteorclient.settings.EnchantmentListSetting.Builder)((meteordevelopment.meteorclient.settings.EnchantmentListSetting.Builder)((meteordevelopment.meteorclient.settings.EnchantmentListSetting.Builder)new meteordevelopment.meteorclient.settings.EnchantmentListSetting.Builder()
                     .name("附魔"))
                  .description("选择要附魔的附魔类型，选择预设时会自动更新"))
               .visible(() -> !(Boolean)this.renameOnly.get()))
            .build()
      );
   public final Setting<Integer> pauseTicks = this.defaultSettingGroup2
      .add(
         ((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)new meteordevelopment.meteorclient.settings.IntSetting.Builder()
                     .name("暂停时间"))
                  .sliderRange(0, 100)
                  .defaultValue(20))
               .visible(() -> !(Boolean)this.renameOnly.get()))
            .build()
      );
   private AnvilScreenHandler anvilScreenHandler;
   private final Map<RegistryKey<Enchantment>, BlockPos> blockPosByRegistryKey = new HashMap<>();
   private BlockPos blockPos;
   private BlockPos blockPos2;
   private BlockPos blockPos3;
   private BlockPos blockPos4;
   private final LinkedList<RegistryKey<Enchantment>> registryKeyList = new LinkedList<>();
   private int G;
   private int H;
   private int I;
   private ItemStack stack;
   private Item item = Items.AIR;
   private long L;

   public AutoEnchantment() {
      super("A自动附魔", "自动附魔(祛魔)和改名, 附魔需要搭配附魔平台使用（但仅改名时可以随处使用）。快捷栏需要拿一些铁砧。");
      this.a(Steps.NEXT, this::I);
      this.a(Steps.TAKE_ITEM, this::G);
      this.a(Steps.GRIND, this::F);
      this.a(Steps.TAKE_BOOK, this::H);
      this.a(Steps.PLACE, this::D);
      this.a(Steps.USE, this::E);
      this.a(Steps.LEVEL, this::C);
      this.a(Steps.PUT_ITEM, this::w);
   }

   @Override
   protected boolean a() {
      return true;
   }

   public void onActivate() {
      if (this.h()) {
         this.anvilScreenHandler = new AnvilScreenHandler(-1, this.mc.player.getInventory());
         if ((Boolean)this.renameItem.get() && StringUtils.isBlank((CharSequence)this.newItemName.get())) {
            this.warning("改名时<新名称>不能为空", new Object[0]);
            this.toggle();
         } else {
            if (!(Boolean)this.renameOnly.get()) {
               this.blockPosByRegistryKey.clear();
               this.registryKeyList.clear();
               this.blockPos = null;
               this.blockPos2 = null;
               this.blockPos3 = null;
               this.blockPos4 = null;

               for (ItemFrameEntity itemFrameEntity : this.mc.world.getEntitiesByClass(ItemFrameEntity.class, this.mc.player.getBoundingBox().expand(6.0), value -> {
                  Item item2 = value.getHeldItemStack().getItem();
                  return item2 == Items.REDSTONE || item2 == Items.REDSTONE_BLOCK;
               })) {
                  ItemStack heldStack = itemFrameEntity.getHeldItemStack();
                  if (!heldStack.isEmpty()) {
                     if (heldStack.getItem() == Items.REDSTONE) {
                        this.a(itemFrameEntity).ifPresent(blockPos -> this.blockPos = blockPos);
                     } else if (heldStack.getItem() == Items.REDSTONE_BLOCK) {
                        this.a(itemFrameEntity).ifPresent(blockPos4 -> this.blockPos4 = blockPos4);
                     }
                  }
               }

               for (BlockPos blockPos5 : HeBlockUtils.a(5, 3, this.mc.player.getBlockPos())) {
                  BlockState blockState = this.mc.world.getBlockState(blockPos5);
                  Block block = blockState.getBlock();
                  if (block == Blocks.ANVIL || block == Blocks.CHIPPED_ANVIL || block == Blocks.DAMAGED_ANVIL) {
                     this.blockPos3 = blockPos5;
                  } else if (block == Blocks.GRINDSTONE) {
                     this.blockPos2 = blockPos5;
                  }
               }

               if (this.blockPos == null) {
                  this.warning("未识别到输入位置", new Object[0]);
                  this.toggle();
                  return;
               }

               if (this.blockPos4 == null) {
                  this.warning("未识别到输出位置", new Object[0]);
                  this.toggle();
                  return;
               }

               if (this.blockPos3 == null) {
                  this.warning("未识别到铁砧", new Object[0]);
                  this.toggle();
                  return;
               }

               if (this.blockPos2 == null) {
                  this.warning("未识别到砂轮", new Object[0]);
                  this.toggle();
                  return;
               }

               Map<ItemBo, BlockPos> blockPosByItemBo = HePosUtils.a(6);
               if (blockPosByItemBo.isEmpty()) {
                  this.warning("未识别到附魔书", new Object[0]);
                  this.toggle();
                  return;
               }

               for (Entry entry : blockPosByItemBo.entrySet()) {
                  this.blockPosByRegistryKey.put(((ItemBo)entry.getKey()).b(), (BlockPos)entry.getValue());
               }

               this.a_();
            } else {
               if (!(Boolean)this.renameItem.get()) {
                  this.warning("<仅改名>时需要勾选<改名>", new Object[0]);
                  this.toggle();
                  return;
               }

               ItemStack stack2 = this.a(this.g());
               if (stack2.isEmpty()) {
                  this.warning("主手需要拿着改名的物品", new Object[0]);
                  this.toggle();
                  return;
               }

               for (BlockPos blockPos6 : HeBlockUtils.a(4, 2, this.mc.player.getBlockPos())) {
                  BlockState blockState2 = this.mc.world.getBlockState(blockPos6);
                  Block block2 = blockState2.getBlock();
                  if (block2 == Blocks.ANVIL || block2 == Blocks.CHIPPED_ANVIL || block2 == Blocks.DAMAGED_ANVIL) {
                     this.blockPos3 = blockPos6;
                     this.item = stack2.getItem();
                     this.info("开始改名:" + Names.get(this.item), new Object[0]);
                     this.a_();
                     return;
                  }
               }

               this.warning("身边没有铁砧", new Object[0]);
               this.toggle();
            }
         }
      }
   }

   private Optional<BlockPos> a(ItemFrameEntity itemFrameEntity) {
      Optional optionalValue = HePosUtils.a(itemFrameEntity);
      if (optionalValue.isPresent()) {
         return optionalValue;
      } else {
         BlockPos blockPos5 = itemFrameEntity.getBlockPos().add(0, -2, 0);
         BlockState blockState = this.mc.world.getBlockState(blockPos5);
         return Utils.isShulker(blockState.getBlock().asItem()) ? Optional.of(blockPos5) : Optional.empty();
      }
   }

   private void a(AutoEnchantmentType autoEnchantmentType) {
      if (!autoEnchantmentType.a().equals(this.targetEnchantments.get())) {
         this.targetEnchantments.set(autoEnchantmentType.a());
      }
   }

   private void w() {
      this.a(this.blockPos4, value -> {
         ItemStack stack2 = this.x();
         if (!stack2.isEmpty()) {
            this.info("卸货", new Object[0]);
            InvUtils.shiftClick().slot(this.t());
            this.l();
         } else {
            this.b(Steps.NEXT);
            this.e((Integer)this.pauseTicks.get());
         }
      });
   }

   private ItemStack x() {
      Item item2 = (Item)this.targetItem.get();
      return this.b((java.util.function.Predicate<net.minecraft.item.ItemStack>) value -> {
         if (value.getItem() == item2) {
            Set elements = EnchantmentUtils.a(value);
            return elements.equals(this.targetEnchantments.get());
         } else {
            return false;
         }
      });
   }

   private void C() {
      if (this.xpSource.get() == AutoEnchantmentXpSource.b) {
         if (this.G <= this.mc.player.experienceLevel) {
            this.c(Steps.NEXT);
         } else {
            FindItemResult findResult = InvUtils.findInHotbar(new Item[]{Items.EXPERIENCE_BOTTLE});
            if (findResult.found()) {
               if (findResult.getHand() == null) {
                  InvUtils.swap(findResult.slot(), false);
               } else {
                  Rotations.rotate(this.mc.player.getYaw(), 90.0, () -> this.mc.interactionManager.interactItem(this.mc.player, findResult.getHand()));
               }

               this.c((Integer)this.xpThrowDelay.get());
            } else {
               FindItemResult findResult2 = InvUtils.find(value -> value.getItem() == Items.EXPERIENCE_BOTTLE, 0, 36);
               if (findResult2.found()) {
                  HeInvUtils.a(findResult2.slot());
                  this.l();
               } else {
                  this.warning("缺少XP", new Object[0]);
                  this.toggle();
               }
            }
         }
      } else {
         if (this.G > this.mc.player.experienceLevel) {
            LotusUtils.d();
            this.l();
         } else {
            LotusUtils.e();
            this.c(Steps.NEXT);
         }
      }
   }

   private void D() {
      FindItemResult findResult = InvUtils.find(new Item[]{Items.ANVIL});
      if (!findResult.found()) {
         this.warning("缺少铁砧", new Object[0]);
         this.toggle();
      } else if (!BlockUtils.canPlace(this.blockPos3, true)) {
         this.warning("无法放置铁砧", new Object[0]);
         this.toggle();
      } else {
         LotusUtils.e();
         if (InvUtils.testInMainHand(new Item[]{Items.ANVIL})) {
            this.info("放置铁砧", new Object[0]);
            HeBlockUtils.a(this.blockPos3, findResult.slot(), true, Direction.DOWN);
            this.c(Steps.USE);
         } else {
            HeInvUtils.a(findResult.slot());
            this.l();
         }
      }
   }

   private void E() {
      ItemStack stack2 = this.a(this.H);
      ItemStack stack3 = ItemStack.EMPTY;
      if (!(Boolean)this.renameOnly.get()) {
         stack3 = this.a(this.I);
      }

      String text = null;
      if ((Boolean)this.renameItem.get()) {
         text = (String)this.newItemName.get();
      }

      int number = this.a(stack2, stack3, text);
      if (number > this.mc.player.experienceLevel) {
         this.G = number;
         this.b(Steps.LEVEL);
      } else if (!(this.mc.player.currentScreenHandler instanceof AnvilScreenHandler anvilScreenHandler2)) {
         if (this.mc.world.getBlockState(this.blockPos3).isAir()) {
            this.info("补放铁砧", new Object[0]);
            this.c(Steps.PLACE);
         } else {
            this.b(this.blockPos3);
            this.l();
         }
      } else {
         if (anvilScreenHandler2.getSlot(0).getStack() == ItemStack.EMPTY) {
            if (this.a(this.H).getItem() != this.stack.getItem()) {
               this.b(Steps.NEXT);
               return;
            }

            InvUtils.shiftClick().slot(this.H);
            this.l();
         } else if (!(Boolean)this.renameOnly.get() && anvilScreenHandler2.getSlot(1).getStack() == ItemStack.EMPTY) {
            if (this.a(this.I).getItem() != stack3.getItem()) {
               this.b(Steps.NEXT);
               return;
            }

            InvUtils.shiftClick().slot(this.I);
            this.l();
         } else {
            if ((Boolean)this.renameItem.get()) {
               ItemStack stack4 = anvilScreenHandler2.getSlot(2).getStack();
               if (stack4.getItem() != Items.ENCHANTED_BOOK) {
                  Text text2 = stack4.getCustomName();
                  if (text2 == null || !Objects.equals(text, text2.getString())) {
                     long timestampMillis = System.currentTimeMillis();
                     if (timestampMillis - this.L < 1000L) {
                        this.warning("改名超时...", new Object[0]);
                        this.l();
                        return;
                     }

                     this.L = timestampMillis;
                     this.info("改名", new Object[0]);
                     anvilScreenHandler2.setNewItemName(text);
                     TextFieldWidget textFieldWidget = ((AnvilScreen)this.mc.currentScreen).nameField;
                     textFieldWidget.setText(text);
                     textFieldWidget.setCursorToEnd(false);
                     this.mc.player.networkHandler.sendPacket(new RenameItemC2SPacket(text));
                     this.l();
                     return;
                  }
               }
            }

            if (anvilScreenHandler2.getLevelCost() > this.mc.player.experienceLevel) {
               this.G = anvilScreenHandler2.getLevelCost();
               this.b(Steps.LEVEL);
            } else {
               InvUtils.shiftClick().slotId(2);
               this.L = 0L;
               if ((Boolean)this.renameOnly.get()) {
                  this.c(Steps.NEXT);
               } else {
                  this.b(Steps.NEXT);
               }
            }
         }
      }
   }

   private void F() {
      if (this.mc.player.currentScreenHandler instanceof GrindstoneScreenHandler grindstoneScreenHandler) {
         if (grindstoneScreenHandler.getSlot(0).getStack() == ItemStack.EMPTY) {
            if (this.a(this.H).getItem() != this.stack.getItem()) {
               this.b(Steps.NEXT);
               return;
            }

            InvUtils.shiftClick().slot(this.H);
            this.l();
         } else {
            this.info("祛魔！", new Object[0]);
            InvUtils.shiftClick().slotId(2);
            this.b(Steps.NEXT);
         }
      } else if (this.mc.world.getBlockState(this.blockPos2).getBlock() != Blocks.GRINDSTONE) {
         this.a("砂轮位置错误");
      } else {
         this.b(this.blockPos2);
         this.l();
      }
   }

   private void G() {
      Item item2 = (Item)this.targetItem.get();
      this.a(this.blockPos, value -> {
         ItemStack stack2 = this.d(value2 -> value2.getItem() == item2);
         if (stack2.isEmpty()) {
            this.warning("无法补给<" + Names.get(item2) + ">", new Object[0]);
            this.l();
         } else {
            int number = this.v();
            InvUtils.shiftClick().slotId(number);
            this.info("拿取装备", new Object[0]);
            this.b(Steps.NEXT);
         }
      });
   }

   private void H() {
      if (this.registryKeyList.isEmpty()) {
         this.b(Steps.NEXT);
      } else {
         RegistryKey registryKey = this.registryKeyList.getFirst();
         BlockPos blockPos5 = this.blockPosByRegistryKey.get(registryKey);
         if (this.mc.player.currentScreenHandler instanceof PlayerScreenHandler) {
            if (blockPos5 == null) {
               this.warning("找不到<" + Names.get(registryKey) + ">容器", new Object[0]);
               this.toggle();
               return;
            }

            if (!HeItemUtils.a(this.mc.world.getBlockState(blockPos5).getBlock().asItem())) {
               this.warning("找不到<" + Names.get(registryKey) + ">容器", new Object[0]);
               this.l();
               return;
            }
         }

         this.a(blockPos5, value -> {
            ItemStack stack2 = this.a(registryKey);
            if (stack2.isEmpty()) {
               this.warning("无法拿取<" + Names.get(registryKey) + ">", new Object[0]);
               this.l();
            } else {
               this.info("拿取<" + Names.get(registryKey) + ">", new Object[0]);
               int number = this.v();
               InvUtils.shiftClick().slotId(number);
               this.registryKeyList.poll();
               if (this.registryKeyList.isEmpty()) {
                  this.b(Steps.NEXT);
               } else {
                  this.b(Steps.TAKE_BOOK);
               }
            }
         });
      }
   }

   private ItemStack a(RegistryKey<Enchantment> registryKey) {
      return this.d(value -> {
         if (value.getItem() == Items.ENCHANTED_BOOK) {
            Set elements = EnchantmentUtils.a(value);
            return elements.contains(registryKey);
         } else {
            return false;
         }
      });
   }

   private void I() {
      if ((Boolean)this.renameOnly.get()) {
         ItemStack stack2 = this.a((java.util.function.Predicate<net.minecraft.item.ItemStack>) value -> {
            if (value.getItem() != this.item) {
               return false;
            } else {
               Text text = value.getCustomName();
               boolean condition = text != null && ((String)this.newItemName.get()).equals(text.getString());
               return !condition;
            }
         });
         if (stack2.isEmpty()) {
            this.a("改名完毕");
            this.y();
            this.toggle();
         } else {
            this.f(this.t());
            this.c(Steps.USE);
         }
      } else {
         ItemStack stack3 = this.b((java.util.function.Predicate<net.minecraft.item.ItemStack>) value2 -> value2.getItem() == this.targetItem.get());
         if (stack3.isEmpty()) {
            this.c(Steps.TAKE_ITEM);
         } else {
            Set elements = (Set)this.targetEnchantments.get();
            Set elements2 = EnchantmentUtils.a(stack3);
            if (!elements.containsAll(elements2)) {
               this.f(this.t());
               this.c(Steps.GRIND);
            } else {
               Set elements3 = EnchantmentUtils.a(stack3, true);
               if (elements3.containsAll(elements)) {
                  this.c(Steps.PUT_ITEM);
               } else {
                  HashSet elements4 = new HashSet(elements);
                  elements4.removeAll(elements3);
                  EnchantmentMargeNode enchantmentMargeNode = EnchantmentUtils.a(stack3, elements4);
                  this.a(enchantmentMargeNode);
               }
            }
         }
      }
   }

   private int a(EnchantmentNode enchantmentNode) {
      if (enchantmentNode instanceof EnchantmentMargeNode enchantmentMargeNode) {
         if (enchantmentMargeNode.d() instanceof EnchantmentEquipNode) {
            int number = this.a(enchantmentMargeNode.e());
            if (number >= 0) {
               int number2 = this.t();
               this.f(number2);
               this.g(number);
               this.currentStep = Steps.USE;
               return -2;
            } else if (number == -3) {
               this.currentStep = Steps.TAKE_BOOK;
               return -3;
            } else if (number == -2) {
               return -2;
            } else {
               this.error("意外的状态(equip), right :" + number, new Object[0]);
               return number;
            }
         } else {
            int number3 = HeInvUtils.a(enchantmentMargeNode.f());
            if (number3 >= 0) {
               return number3;
            } else {
               int number4 = this.a(enchantmentMargeNode.d());
               if (number4 == -2) {
                  return -2;
               } else {
                  int number5 = this.a(enchantmentMargeNode.e());
                  if (number5 == -2) {
                     return -2;
                  } else if (number4 == -3 || number5 == -3) {
                     this.currentStep = Steps.TAKE_BOOK;
                     return -3;
                  } else if (number4 < 0) {
                     this.error("意外的状态(book), left :" + number4, new Object[0]);
                     return number4;
                  } else if (number5 < 0) {
                     this.error("意外的状态(book), right :" + number5, new Object[0]);
                     return number5;
                  } else {
                     this.f(number4);
                     this.g(number5);
                     this.currentStep = Steps.USE;
                     return -2;
                  }
               }
            }
         }
      } else if (enchantmentNode instanceof EnchantmentBookNode enchantmentBookNode) {
         int number6 = HeInvUtils.a(enchantmentBookNode.d());
         if (number6 >= 0) {
            return number6;
         } else {
            this.registryKeyList.add(enchantmentBookNode.d());
            return -3;
         }
      } else {
         throw new IllegalStateException("不可能的情况");
      }
   }

   private void f(int number) {
      this.H = number;
      this.stack = this.a(number);
   }

   private void g(int number) {
      this.I = number;
   }

   private int a(ItemStack stack2, ItemStack stack3, String text) {
      this.anvilScreenHandler.getSlot(0).setStack(stack2);
      if (!stack3.isEmpty()) {
         this.anvilScreenHandler.getSlot(1).setStack(stack3);
      }

      if (text != null) {
         this.anvilScreenHandler.setNewItemName(text);
      }

      this.anvilScreenHandler.updateResult();
      return this.anvilScreenHandler.getLevelCost();
   }

   @Override
   public void onDeactivate() {
      super.onDeactivate();
      LotusUtils.e();
   }
}
