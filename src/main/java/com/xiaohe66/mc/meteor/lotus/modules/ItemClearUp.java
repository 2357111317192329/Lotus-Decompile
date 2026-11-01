package com.xiaohe66.mc.meteor.lotus.modules;

import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.MapIdComponent;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.screen.PlayerScreenHandler;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.Slot;
import net.minecraft.text.Text;
import net.minecraft.util.collection.DefaultedList;
import com.xiaohe66.mc.meteor.lotus.bo.ItemBo;
import com.xiaohe66.mc.meteor.lotus.event.MouseClickEvent;
import com.xiaohe66.mc.meteor.lotus.event.MouseDragEvent;
import com.xiaohe66.mc.meteor.lotus.event.MouseReleaseEvent;
import com.xiaohe66.mc.meteor.lotus.event.MouseScrollEvent;
import com.xiaohe66.mc.meteor.lotus.event.ScreenCloseEvent;
import com.xiaohe66.mc.meteor.lotus.util.HeInvUtils;
import com.xiaohe66.mc.meteor.lotus.util.HeItemUtils;
import com.xiaohe66.mc.meteor.lotus.util.LotusUtils;
import com.xiaohe66.mc.meteor.lotus.util.ShulkerBoxReader;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.Map.Entry;
import java.util.Map;
import meteordevelopment.meteorclient.events.world.TickEvent.Post;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.settings.BoolSetting.Builder;
import meteordevelopment.meteorclient.utils.misc.Keybind;
import meteordevelopment.meteorclient.utils.player.InvUtils;
import meteordevelopment.orbit.EventHandler;
import org.lwjgl.glfw.GLFW;


public class ItemClearUp extends BaseModule {
   private static final Comparator<ItemStack> ITEM_ID_COMPARATOR = Comparator.comparingInt(var0 -> Registries.ITEM.getRawId(var0.getItem()));
   private static final Comparator<ItemStack> ITEM_COUNT_COMPARATOR = (var0, var1) -> Integer.compare(var1.getCount(), var0.getCount());
   private static final Comparator<ItemStack> ITEM_ID_COUNT_COMPARATOR = ITEM_ID_COMPARATOR.thenComparing(ITEM_COUNT_COMPARATOR);
   private final SettingGroup sgGeneral = this.settings.getDefaultGroup();
   private final Setting<Boolean> scrollMove = this.sgGeneral.add(new Builder().name("拖拽操作").description("按住绑定的 键位 拖拽鼠标，整组移动经过的物品").defaultValue(true).build());
   private final Setting<Keybind> scrollMoveKey = this.sgGeneral
      .add(
         new meteordevelopment.meteorclient.settings.KeybindSetting.Builder()
            .name("拖拽操作-键位")
            .description("按住绑定的 键位 拖拽鼠标，整组移动经过的物品")
            .defaultValue(Keybind.fromKey(340))
            .visible(this.scrollMove::get)
            .build()
      );
   private final Setting<Boolean> sameClickMove = this.sgGeneral
      .add(new Builder().name("同类操作").description("按住绑定的 键位 点击物品移动同类型，拖拽到界面外丢弃同类型").defaultValue(true).build());
   private final Setting<Keybind> sameClickMoveKey = this.sgGeneral
      .add(
         new meteordevelopment.meteorclient.settings.KeybindSetting.Builder()
            .name("同类操作-键位")
            .description("按住绑定的 键位 点击物品移动同类型，拖拽到界面外丢弃同类型")
            .defaultValue(Keybind.fromKey(342))
            .build()
      );
   private final Setting<Boolean> sortEnabled = this.sgGeneral.add(new Builder().name("物品排序").description("按下绑定键位对当前区域物品进行排序").defaultValue(true).build());
   private final Setting<Keybind> sortKeybind = this.sgGeneral
      .add(
         new meteordevelopment.meteorclient.settings.KeybindSetting.Builder()
            .name("排序键位")
            .description("按下后对当前区域物品进行排序（容器/背包）")
            .defaultValue(Keybind.fromKey(82))
            .visible(this.sortEnabled::get)
            .action(() -> {
               if (this.sortEnabled.get()) {
                  this.a();
               }
            })
            .build()
      );
   private final Setting<Boolean> sortHotbar = this.sgGeneral
      .add(new Builder().name("排序快捷栏").description("排序背包时是否包含快捷栏").defaultValue(false).visible(this.sortEnabled::get).build());
   private final Setting<Boolean> scrollTransfer = this.sgGeneral
      .add(new Builder().name("滚轮移动").description("启用后，在背包/容器界面中滚动鼠标滚轮可快速转移单个物品").defaultValue(true).build());
   private final LinkedHashSet<Integer> taskSet = new LinkedHashSet<>();
   private final List<Integer> sortClickTaskList = new ArrayList<>();
   private Item drapItem;
   private boolean dragStartedInContainer;
   private boolean isDrapType;

   public ItemClearUp() {
      super("L快捷物品操作", "快捷物品操作：shift 拖拽移动、alt 同类移动/丢弃、R 排序", 0);
   }

   @EventHandler
   private void onTick(Post var1) {
      if (this.checkAndDecrement()) {
         if (!this.sortClickTaskList.isEmpty()) {
            Integer var4 = this.sortClickTaskList.removeFirst();
            InvUtils.click().slotId(var4);
            this.setDelay();
         } else if (!this.taskSet.isEmpty()) {
            Integer var2 = this.taskSet.removeFirst();
            ItemStack var3 = this.getItemStackBySlotId(var2);
            if (var3.isEmpty()) {
               this.warning("想移动, 但格子空了 : " + var2);
            } else {
               if (this.isContainer(var2)) {
                  if (this.isInvFull()) {
                     this.warning("背包满了");
                     this.clearQueue();
                     return;
                  }
               } else if (this.isContainerFull()) {
                  this.warning("容器满了");
                  this.clearQueue();
                  return;
               }

               if (this.isDrapType) {
                  InvUtils.drop().slotId(var2);
               } else {
                  InvUtils.shiftClick().slotId(var2);
               }

               this.setDelay();
            }
         }
      }
   }

   public void a() {
      if (this.mc.currentScreen instanceof HandledScreen) {
         ScreenHandler var1 = this.mc.player.currentScreenHandler;
         List<Integer> var2 = this.getSortableSlots();
         if (!var2.isEmpty()) {
            int var3 = var2.size();
            List<ItemStack> var4 = new ArrayList<ItemStack>(var3);

            for (Integer var6 : var2) {
               var4.add(var1.getSlot(var6).getStack().copy());
            }

            this.clearQueue();
            List var12 = new ArrayList();
            List var13 = new ArrayList(var3);

            for (ItemStack var8 : var4) {
               if (!var8.isEmpty() && HeItemUtils.isBundle(var8.getItem())) {
                  var12.add(var8.copy());
               } else {
                  var13.add(var8);
               }
            }

            List var14 = this.mergeAndSortItemStacks(var13);
            if (!var12.isEmpty()) {
               var12.sort(ITEM_ID_COUNT_COMPARATOR);
               this.placeBundleStacks(var2, var4, var12, var14.size());
            }

            List var9;
            List var15;
            if (var12.isEmpty()) {
               var15 = var2;
               var9 = var4;
            } else {
               var15 = new ArrayList(var3);
               var9 = new ArrayList(var3);

               for (int var10 = 0; var10 < var3; var10++) {
                  ItemStack var11 = (ItemStack)var4.get(var10);
                  if (var11.isEmpty() || !HeItemUtils.isBundle(var11.getItem())) {
                     var15.add((Integer)var2.get(var10));
                     var9.add(var11);
                  }
               }
            }

            this.placeNormalStacks(var15, var9, var14);
         }
      }
   }

   private void placeBundleStacks(List<Integer> sortSlotList, List<ItemStack> currentStacks, List<ItemStack> bundleStacks, int startIndex) {
      int var5 = sortSlotList.size();

      for (int var6 = 0; var6 < bundleStacks.size(); var6++) {
         int var7 = startIndex + var6;
         ItemStack var8 = (ItemStack)bundleStacks.get(var6);
         ItemStack var9 = (ItemStack)currentStacks.get(var7);
         if (!isSame(var9, var8)) {
            int var10 = -1;

            for (int var11 = 0; var11 < startIndex; var11++) {
               if (isSame((ItemStack)currentStacks.get(var11), var8)) {
                  var10 = var11;
                  break;
               }
            }

            if (var10 < 0) {
               for (int var15 = var5 - 1; var15 > var7; var15--) {
                  if (isSame((ItemStack)currentStacks.get(var15), var8)) {
                     var10 = var15;
                     break;
                  }
               }
            }

            if (var10 < 0) {
               this.warning("错误的状态3");
               return;
            }

            int var16 = (Integer)sortSlotList.get(var10);
            int var12 = (Integer)sortSlotList.get(var7);
            ItemStack var13 = (ItemStack)currentStacks.get(var10);
            if (var9.isEmpty()) {
               this.sortClickTaskList.add(var16);
               this.sortClickTaskList.add(var12);
               currentStacks.set(var10, ItemStack.EMPTY);
               currentStacks.set(var7, var13);
            } else {
               int var14 = this.findEmptySortSlot(sortSlotList, currentStacks);
               if (var14 < 0) {
                  this.warning("没有空格，跳过收纳袋排序");
                  return;
               }

               this.sortClickTaskList.add(var12);
               this.sortClickTaskList.add(var14);
               this.sortClickTaskList.add(var16);
               this.sortClickTaskList.add(var12);
               this.sortClickTaskList.add(var14);
               this.sortClickTaskList.add(var16);
               currentStacks.set(var10, var9);
               currentStacks.set(var7, var13);
            }
         }
      }
   }

   private int findEmptySortSlot(List<Integer> sortSlotList, List<ItemStack> currentStacks) {
      for (int var3 = 0; var3 < currentStacks.size(); var3++) {
         if (((ItemStack)currentStacks.get(var3)).isEmpty()) {
            return (Integer)sortSlotList.get(var3);
         }
      }

      ScreenHandler var7 = this.mc.player.currentScreenHandler;
      byte var4;
      int var5;
      if (var7 instanceof PlayerScreenHandler) {
         var4 = 9;
         var5 = 45;
      } else {
         var4 = 0;
         var5 = var7.slots.size();
      }

      for (int var6 = var4; var6 < var5; var6++) {
         if (var7.getSlot(var6).getStack().isEmpty()) {
            return var6;
         }
      }

      return -1;
   }

   private void placeNormalStacks(List<Integer> sortSlotList, List<ItemStack> currentStacks, List<ItemStack> sortedStacks) {
      int var4 = sortSlotList.size();

      for (int var5 = 0; var5 < sortedStacks.size(); var5++) {
         ItemStack var6 = (ItemStack)sortedStacks.get(var5);
         ItemStack var7 = (ItemStack)currentStacks.get(var5);
         if (!isSameCount(var7, var6)) {
            int var8;
            for (var8 = var4 - 1; var8 >= 0; var8--) {
               ItemStack var9 = (ItemStack)currentStacks.get(var8);
               if (isSame(var9, var6)) {
                  if (var8 >= sortedStacks.size()) {
                     break;
                  }

                  ItemStack var10 = (ItemStack)sortedStacks.get(var8);
                  if (!isSame(var9, var10)) {
                     break;
                  }
               }
            }

            if (var8 >= 0 && var8 != var5) {
               this.sortClickTaskList.add((Integer)sortSlotList.get(var8));
               this.sortClickTaskList.add((Integer)sortSlotList.get(var5));
               ItemStack var15 = (ItemStack)currentStacks.get(var8);
               currentStacks.set(var8, ItemStack.EMPTY);
               ItemStack var16;
               if (canMarge(var7, var15)) {
                  int var11 = var7.getMaxCount() - var7.getCount() - var15.getCount();
                  if (var11 >= 0) {
                     ItemStack var18 = (ItemStack)currentStacks.get(var5);
                     var18.increment(var15.getCount());
                     var5--;
                     continue;
                  }

                  var16 = var15.copyWithCount(-var11);
                  ItemStack var12 = (ItemStack)currentStacks.get(var5);
                  var12.setCount(var12.getMaxCount());
               } else {
                  var16 = var7;
                  currentStacks.set(var5, var15);
                  var5--;
               }

               while (!var16.isEmpty()) {
                  int var17;
                  for (var17 = var5 + 1; var17 < sortedStacks.size(); var17++) {
                     ItemStack var19 = (ItemStack)sortedStacks.get(var17);
                     if (var19.getItem() == var16.getItem()) {
                        ItemStack var13 = (ItemStack)currentStacks.get(var17);
                        if (var13.getItem() != var19.getItem()) {
                           this.sortClickTaskList.add((Integer)sortSlotList.get(var17));
                           currentStacks.set(var17, var16);
                           var16 = var13;
                           break;
                        }

                        if (canMarge(var13, var16)) {
                           this.sortClickTaskList.add((Integer)sortSlotList.get(var17));
                           int var14 = var13.getMaxCount() - var13.getCount() - var16.getCount();
                           if (var14 < 0) {
                              var13.setCount(var13.getMaxCount());
                              var16.setCount(-var14);
                           } else {
                              var13.increment(var16.getCount());
                              var16 = ItemStack.EMPTY;
                              var5--;
                           }
                           break;
                        }
                     }
                  }

                  if (var17 >= sortedStacks.size()) {
                     this.warning("错误的状态2");
                     break;
                  }
               }
            }
         }
      }
   }

   private List<Integer> getSortableSlots() {
      byte var1;
      int var2;
      int var3;
      boolean var4;
      if (this.isContainerOpen()) {
         var4 = false;
         var1 = 0;
         var2 = this.getScreenMainSize();
         var3 = var2;
      } else {
         var4 = true;
         var1 = 9;
         var2 = 36;
         var3 = 45;
      }

      Set var5 = LotusUtils.getLockedSlots();
      List var6 = new ArrayList();
      int var7 = 0;

      for (int var8 = var1; var8 < var2; var7++) {
         if (!var5.contains(var7)) {
            var6.add(var8);
         }

         var8++;
      }

      if (var4 && this.sortHotbar.get()) {
         for (int var9 = var2; var9 < var3; var7++) {
            if (!var5.contains(var7)) {
               var6.add(var9);
            }

            var9++;
         }
      }

      return var6;
   }

   private List<ItemStack> mergeAndSortItemStacks(List<ItemStack> items) {
      Map<ItemBo, ItemStack> var2 = new HashMap<ItemBo, ItemStack>();

      for (ItemStack var4 : items) {
         if (!var4.isEmpty()) {
            ItemBo var5 = new ItemBo(var4, true);
            ItemStack var6 = (ItemStack)var2.get(var5);
            if (var6 == null) {
               var2.put(var5, var4.copy());
            } else {
               int var7 = var6.getCount() + var4.getCount();
               var6.setCount(var7);
            }
         }
      }

      List var10 = new ArrayList();

      for (Entry var12 : var2.entrySet()) {
         ItemStack var13 = (ItemStack)var12.getValue();
         int var14 = var13.getMaxCount();

         int var8;
         for (var8 = var13.getCount(); var8 >= var14; var8 -= var14) {
            ItemStack var9 = var13.copyWithCount(var14);
            var10.add(var9);
         }

         if (var8 > 0) {
            ItemStack var15 = var13.copyWithCount(var8);
            var10.add(var15);
         }
      }

      var10.sort(ITEM_ID_COUNT_COMPARATOR);
      return var10;
   }

   @EventHandler
   private void onMouseClick(MouseClickEvent event) {
      if (this.mc.currentScreen instanceof HandledScreen) {
         if (event.button == 0) {
            Slot var2 = this.getSlotAt(event.mouseX, event.mouseY, event.screenX, event.screenY);
            if (var2 != null && var2.hasStack()) {
               boolean var3 = this.isHeldAlt();
               boolean var4 = this.isHeldShift();
               if (!var3 && !var4) {
                  this.drapItem = var2.getStack().getItem();
                  this.dragStartedInContainer = this.isContainer(var2.id);
               } else {
                  if (var3) {
                     boolean var5 = this.isContainer(var2.id);
                     this.addTaskSameItem(var5, var2.getStack());
                     event.cancel();
                  } else if (var4) {
                  }
               }
            }
         }
      }
   }

   private void addTaskSameItem(boolean startFromContainer, ItemStack sourceStack) {
      DefaultedList var3 = this.mc.player.currentScreenHandler.slots;
      int var4;
      int var5;
      if (startFromContainer) {
         var4 = 0;
         var5 = this.getScreenMainSize();
      } else {
         var4 = this.getScreenMainSize();
         var5 = var4 + this.getPlayerMainSize();
      }

      Item var6 = sourceStack.getItem();
      if (HeItemUtils.isShulkerBox(var6)) {
         ShulkerBoxReader var14 = new ShulkerBoxReader(sourceStack);
         Set var15 = var14.getItemSet();

         for (int var16 = var4; var16 < var5; var16++) {
            Slot var10 = (Slot)var3.get(var16);
            ItemStack var11 = var10.getStack();
            if (HeItemUtils.isShulkerBox(var11.getItem())) {
               ShulkerBoxReader var12 = new ShulkerBoxReader(var11);
               Set var13 = var12.getItemSet();
               if (var15.equals(var13)) {
                  this.addTask(var10);
               }
            }
         }
      } else {
         for (int var7 = var4; var7 < var5; var7++) {
            Slot var8 = (Slot)var3.get(var7);
            ItemStack var9 = var8.getStack();
            if (var9.getItem() == var6) {
               this.addTask(var8);
            }
         }
      }
   }

   @EventHandler
   private void onMouseDrag(MouseDragEvent event) {
      if (this.scrollMove.get() && this.mc.currentScreen instanceof HandledScreen) {
         if (this.isHeldShift()) {
            Slot var2 = this.getSlotAt(event.mouseX, event.mouseY, event.screenX, event.screenY);
            if (var2 != null && var2.hasStack()) {
               this.addTask(var2);
               event.cancel();
            }
         }
      }
   }

   @EventHandler
   private void onMouseRelease(MouseReleaseEvent event) {
      if (event.button == 0) {
         if (this.isHeldAlt()) {
            Slot var2 = this.getSlotAt(event.mouseX, event.mouseY, event.screenX, event.screenY);
            if (var2 == null && this.drapItem != null) {
               Item var3 = this.drapItem;
               boolean var4 = this.dragStartedInContainer;
               this.clearQueue();
               this.isDrapType = true;
               ItemStack var5 = var3.getDefaultStack();
               if (!this.isContainerOpen()) {
                  this.addTaskSameItem(false, var5);
               } else {
                  this.addTaskSameItem(var4, var5);
               }

               return;
            }
         }

         this.isDrapType = false;
      }
   }

   @EventHandler
   private void onMouseScroll(MouseScrollEvent event) {
      if (this.scrollTransfer.get()) {
         if (this.mc.currentScreen instanceof HandledScreen) {
            Slot var2 = this.getSlotAt(event.getMouseX(), event.getMouseY(), event.getScreenX(), event.getScreenY());
            if (var2 != null && var2.hasStack()) {
               double var3 = event.getVerticalAmount();
               if (var3 != 0.0) {
                  boolean var5 = var3 > 0.0;
                  boolean var6 = this.isInventoryArea(var2.id);
                  boolean var7 = this.isHotbarArea(var2.id);
                  ItemStack var8 = var2.getStack();
                  int var9 = -1;
                  int var10 = -1;
                  if (var5) {
                     if (var6) {
                        var9 = this.findSourceSlot(var8, false);
                        if (this.isSameSlot(var2, var8)) {
                           var10 = var2.id;
                        }
                     } else if (var7) {
                        var9 = var2.id;
                        var10 = this.findTargetSlot(var8, true);
                     }
                  } else if (var6) {
                     var9 = var2.id;
                     var10 = this.findTargetSlot(var8, false);
                  } else if (var7) {
                     var9 = this.findSourceSlot(var8, true);
                     if (this.isSameSlot(var2, var8)) {
                        var10 = var2.id;
                     }
                  }

                  if (var9 != -1 && var10 != -1) {
                     HeInvUtils.moveOneFromSlot(var9, var10);
                     event.cancel();
                  }
               }
            }
         }
      }
   }

   @EventHandler
   private void onScreenClose(ScreenCloseEvent event) {
      this.clearQueue();
   }

   private boolean isContainerOpen() {
      return this.mc.currentScreen instanceof HandledScreen ? !(this.mc.player.currentScreenHandler instanceof PlayerScreenHandler) : false;
   }

   private Slot getSlotAt(double mouseX, double mouseY, int screenX, int screenY) {
      ScreenHandler var7 = this.mc.player.currentScreenHandler;

      for (Slot var9 : var7.slots) {
         int var10 = var9.x + screenX;
         int var11 = var9.y + screenY;
         boolean var12 = mouseX >= var10 && mouseX < var10 + 18 && mouseY >= var11 && mouseY < var11 + 18;
         if (var12) {
            return var9;
         }
      }

      return null;
   }

   private void addTask(Slot slot) {
      this.taskSet.add(slot.id);
   }

   private void clearQueue() {
      this.isDrapType = false;
      this.drapItem = null;
      this.dragStartedInContainer = false;
      this.taskSet.clear();
      this.sortClickTaskList.clear();
   }

   private boolean isSameSlot(Slot slot, ItemStack stack) {
      return !slot.hasStack() ? true : canMarge(slot.getStack(), stack);
   }

   private boolean isInventoryArea(int slotId) {
      return !(this.mc.player.currentScreenHandler instanceof PlayerScreenHandler) ? this.isContainer(slotId) : slotId >= 9 && slotId < 36;
   }

   private boolean isHotbarArea(int slotId) {
      return !(this.mc.player.currentScreenHandler instanceof PlayerScreenHandler) ? !this.isContainer(slotId) : slotId >= 36 && slotId < 45;
   }

   private int findTargetSlot(ItemStack stack, boolean inventoryArea) {
      ScreenHandler var3 = this.mc.player.currentScreenHandler;

      for (Slot var5 : var3.slots) {
         if ((!inventoryArea || this.isInventoryArea(var5.id))
            && (inventoryArea || this.isHotbarArea(var5.id))
            && var5.hasStack()
            && canMarge(var5.getStack(), stack)) {
            return var5.id;
         }
      }

      for (Slot var7 : var3.slots) {
         if ((!inventoryArea || this.isInventoryArea(var7.id)) && (inventoryArea || this.isHotbarArea(var7.id)) && !var7.hasStack()) {
            return var7.id;
         }
      }

      return -1;
   }

   private int findSourceSlot(ItemStack stack, boolean inventoryArea) {
      ScreenHandler var3 = this.mc.player.currentScreenHandler;

      for (Slot var5 : var3.slots) {
         if ((!inventoryArea || this.isInventoryArea(var5.id))
            && (inventoryArea || this.isHotbarArea(var5.id))
            && var5.hasStack()
            && isSame(var5.getStack(), stack)) {
            return var5.id;
         }
      }

      return -1;
   }

   private boolean isHeldShift() {
      long var1 = this.mc.getWindow().getHandle();
      return this.scrollMove.get() && GLFW.glfwGetKey(var1, this.scrollMoveKey.get().getValue()) == 1;
   }

   private boolean isHeldAlt() {
      long var1 = this.mc.getWindow().getHandle();
      return this.sameClickMove.get() && GLFW.glfwGetKey(var1, this.sameClickMoveKey.get().getValue()) == 1;
   }

   public static boolean isSame(ItemStack left, ItemStack right) {
      return left.getItem() != right.getItem() ? false : isSameName(left, right);
   }

   public static boolean isSameCount(ItemStack left, ItemStack right) {
      if (left.getItem() != right.getItem()) {
         return false;
      } else {
         return left.getCount() != right.getCount() ? false : isSameName(left, right);
      }
   }

   public static boolean canMarge(ItemStack left, ItemStack right) {
      Item var2 = left.getItem();
      if (var2 != right.getItem()) {
         return false;
      }

      if (left.getCount() >= left.getMaxCount()) {
         return false;
      }

      if (var2 == Items.FILLED_MAP) {
         MapIdComponent var3 = (MapIdComponent)left.get(DataComponentTypes.MAP_ID);
         MapIdComponent var4 = (MapIdComponent)right.get(DataComponentTypes.MAP_ID);
         if (var3 == null || var4 == null || var3.id() != var4.id()) {
            return false;
         }
      }

      return isSameName(left, right);
   }

   private static boolean isSameName(ItemStack left, ItemStack right) {
      Text var2 = left.getCustomName();
      Text var3 = right.getCustomName();
      if (var2 == null && var3 == null) {
         return true;
      } else {
         return var2 != null && var3 != null ? var2.getString().equals(var3.getString()) : false;
      }
   }

   public boolean startSort() {
      return !this.sortClickTaskList.isEmpty();
   }

   @Override
   public void onDeactivate() {
      this.clearQueue();
   }
}
