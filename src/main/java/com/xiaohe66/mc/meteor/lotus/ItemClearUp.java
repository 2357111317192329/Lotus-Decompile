package com.xiaohe66.mc.meteor.lotus;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.Map.Entry;
import meteordevelopment.meteorclient.events.world.TickEvent.Post;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.IntSetting.Builder;
import meteordevelopment.meteorclient.utils.misc.Keybind;
import meteordevelopment.meteorclient.utils.player.InvUtils;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.client.gui.screen.ingame.CreativeInventoryScreen;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.BundleContentsComponent;
import net.minecraft.component.type.MapIdComponent;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.screen.PlayerScreenHandler;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.Slot;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.text.Text;
import net.minecraft.util.collection.DefaultedList;
import org.lwjgl.glfw.GLFW;

public class ItemClearUp extends BaseModule {
   private static final Comparator<ItemStack> comparator = Comparator.comparingInt(value -> Registries.ITEM.getRawId(value.getItem()));
   private static final Comparator<ItemStack> comparator2 = (value2, value3) -> Integer.compare(value3.getCount(), value2.getCount());
   private static final Comparator<ItemStack> comparator3 = (value4, value5) -> value4.getItem() == Items.FILLED_MAP && value5.getItem() == Items.FILLED_MAP
      ? NumberNameComparator.INSTANCE.compare(c(value4), c(value5))
      : 0;
   private static final Comparator<ItemStack> comparator4 = Comparator.comparing(ItemClearUp::b);
   private static final Comparator<ItemStack> comparator5 = comparator.thenComparing(comparator3).thenComparing(comparator4).thenComparing(comparator2);
   private static final int f = 1;
   private static final int g = 2;
   private final Setting<Integer> operationsPerTick = this.defaultSettingGroup
      .add(
         ((Builder)((Builder)((Builder)new Builder().name("操作数")).description("每 tick 执行的物品操作数量（排序点击与移动/丢弃任务合计）")).min(1).sliderMax(9).defaultValue(2)).build()
      );
   private final Setting<Boolean> dragActions = this.defaultSettingGroup
      .add(
         ((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)new meteordevelopment.meteorclient.settings.BoolSetting.Builder()
                     .name("拖拽操作"))
                  .description("按住绑定的 键位 拖拽鼠标，整组移动经过的物品"))
               .defaultValue(true))
            .build()
      );
   private final Setting<Keybind> dragActionKey = this.defaultSettingGroup
      .add(
         ((meteordevelopment.meteorclient.settings.KeybindSetting.Builder)((meteordevelopment.meteorclient.settings.KeybindSetting.Builder)((meteordevelopment.meteorclient.settings.KeybindSetting.Builder)((meteordevelopment.meteorclient.settings.KeybindSetting.Builder)new meteordevelopment.meteorclient.settings.KeybindSetting.Builder()
                        .name("拖拽操作-键位"))
                     .description("按住绑定的 键位 拖拽鼠标，整组移动经过的物品"))
                  .defaultValue(Keybind.fromKey(340)))
               .visible(this.dragActions::get))
            .build()
      );
   private final Setting<Boolean> matchingItemActions = this.defaultSettingGroup
      .add(
         ((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)new meteordevelopment.meteorclient.settings.BoolSetting.Builder()
                     .name("同类操作"))
                  .description("按住绑定的 键位 点击物品移动同类型，拖拽到界面外丢弃同类型"))
               .defaultValue(true))
            .build()
      );
   private final Setting<Keybind> matchingItemActionKey = this.defaultSettingGroup
      .add(
         ((meteordevelopment.meteorclient.settings.KeybindSetting.Builder)((meteordevelopment.meteorclient.settings.KeybindSetting.Builder)((meteordevelopment.meteorclient.settings.KeybindSetting.Builder)new meteordevelopment.meteorclient.settings.KeybindSetting.Builder()
                     .name("同类操作-键位"))
                  .description("按住绑定的 键位 点击物品移动同类型，拖拽到界面外丢弃同类型"))
               .defaultValue(Keybind.fromKey(342)))
            .build()
      );
   private final Setting<Boolean> sortItems = this.defaultSettingGroup
      .add(
         ((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)new meteordevelopment.meteorclient.settings.BoolSetting.Builder()
                     .name("物品排序"))
                  .description("按下绑定键位对当前区域物品进行排序"))
               .defaultValue(true))
            .build()
      );
   private final Setting<Keybind> sortKey = this.defaultSettingGroup
      .add(
         ((meteordevelopment.meteorclient.settings.KeybindSetting.Builder)((meteordevelopment.meteorclient.settings.KeybindSetting.Builder)((meteordevelopment.meteorclient.settings.KeybindSetting.Builder)((meteordevelopment.meteorclient.settings.KeybindSetting.Builder)new meteordevelopment.meteorclient.settings.KeybindSetting.Builder()
                        .name("排序键位"))
                     .description("按下后对当前区域物品进行排序（容器/背包）"))
                  .defaultValue(Keybind.fromKey(82)))
               .visible(this.sortItems::get))
            .action(() -> {
               if ((Boolean)this.sortItems.get()) {
                  this.a();
               }
            })
            .build()
      );
   private final Setting<Boolean> sortHotbar = this.defaultSettingGroup
      .add(
         ((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)new meteordevelopment.meteorclient.settings.BoolSetting.Builder()
                        .name("排序快捷栏"))
                     .description("排序背包时是否包含快捷栏"))
                  .defaultValue(false))
               .visible(this.sortItems::get))
            .build()
      );
   private final Setting<Boolean> scrollMove = this.defaultSettingGroup
      .add(
         ((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)new meteordevelopment.meteorclient.settings.BoolSetting.Builder()
                     .name("滚轮移动"))
                  .description("启用后，在背包/容器界面中滚动鼠标滚轮可快速转移单个物品"))
               .defaultValue(true))
            .build()
      );
   private final LinkedHashSet<Integer> linkedHashSet = new LinkedHashSet<>();
   private final List<Integer> numbers = new ArrayList<>();
   private ItemStack stack;
   private boolean v;
   private boolean w;
   private int x = 0;

   public ItemClearUp() {
      super("L快捷物品操作", "快捷物品操作：shift 拖拽移动、alt 同类移动/丢弃、R 排序", 0);
   }

   @EventHandler
   private void onTick(Post event) {
      if (this.x()) {
         this.z();
      } else if (this.d()) {
         if (!this.numbers.isEmpty() || !this.linkedHashSet.isEmpty()) {
            int index = Math.max(1, (Integer)this.operationsPerTick.get());

            int index2;
            for (index2 = 0; !this.numbers.isEmpty() && index > 0; index2++) {
               Integer number = this.numbers.removeFirst();
               InvUtils.click().slotId(number);
               index--;
            }

            while (index > 0 && !this.linkedHashSet.isEmpty()) {
               Integer number2 = this.linkedHashSet.removeFirst();
               if (this.x != 0) {
                  if (this.e(number2)) {
                     index--;
                     index2++;
                  }
               } else {
                  ItemStack stack2 = this.b(number2);
                  if (stack2.isEmpty()) {
                     this.warning("想移动, 但格子空了 : " + number2, new Object[0]);
                  } else {
                     if (this.d(number2)) {
                        if (!this.a(stack2, true)) {
                           this.warning("背包满了", new Object[0]);
                           this.z();
                           return;
                        }
                     } else if (!this.a(stack2, false)) {
                        this.warning("容器满了", new Object[0]);
                        this.z();
                        return;
                     }

                     if (this.w) {
                        InvUtils.drop().slotId(number2);
                     } else {
                        InvUtils.shiftClick().slotId(number2);
                     }

                     index--;
                     index2++;
                  }
               }
            }

            if (index2 > 0) {
               this.l();
            }
         }
      }
   }

   public void a() {
      if (this.mc.currentScreen instanceof HandledScreen) {
         if (!this.x()) {
            ScreenHandler screenHandler = this.mc.player.currentScreenHandler;
            List<Integer> numbers2 = this.c();
            if (!numbers2.isEmpty()) {
               int size = numbers2.size();
               ArrayList<ItemStack> stacks = new ArrayList<>(size);

               for (Integer number : numbers2) {
                  stacks.add(screenHandler.getSlot(number).getStack().copy());
               }

               this.z();
               ArrayList items = new ArrayList();
               ArrayList items2 = new ArrayList(size);

               for (ItemStack stack2 : stacks) {
                  if (!stack2.isEmpty() && HeItemUtils.c(stack2.getItem())) {
                     items.add(stack2.copy());
                  } else {
                     items2.add(stack2);
                  }
               }

               List items3 = this.a(items2);
               if (!items.isEmpty()) {
                  items.sort(comparator5);
                  this.a(numbers2, stacks, items, items3.size());
               }

               ArrayList items4;
               List<Integer> numbers3;
               if (items.isEmpty()) {
                  numbers3 = numbers2;
                  items4 = stacks;
               } else {
                  numbers3 = new ArrayList(size);
                  items4 = new ArrayList(size);

                  for (int index = 0; index < size; index++) {
                     ItemStack stack3 = (ItemStack)stacks.get(index);
                     if (stack3.isEmpty() || !HeItemUtils.c(stack3.getItem())) {
                        numbers3.add((Integer)numbers2.get(index));
                        items4.add(stack3);
                     }
                  }
               }

               this.a((List<Integer>)numbers3, items4, items3);
            }
         }
      }
   }

   private void a(List<Integer> numbers2, List<ItemStack> stacks, List<ItemStack> stacks2, int number) {
      int size = numbers2.size();

      for (int index = 0; index < stacks2.size(); index++) {
         int number2 = number + index;
         ItemStack stack2 = (ItemStack)stacks2.get(index);
         ItemStack stack3 = (ItemStack)stacks.get(number2);
         if (!a(stack3, stack2)) {
            int number3 = -1;

            for (int index2 = 0; index2 < number; index2++) {
               if (a((ItemStack)stacks.get(index2), stack2)) {
                  number3 = index2;
                  break;
               }
            }

            if (number3 < 0) {
               for (int index3 = size - 1; index3 > number2; index3--) {
                  if (a((ItemStack)stacks.get(index3), stack2)) {
                     number3 = index3;
                     break;
                  }
               }
            }

            if (number3 < 0) {
               this.warning("错误的状态3", new Object[0]);
               return;
            }

            int number4 = (Integer)numbers2.get(number3);
            int number5 = (Integer)numbers2.get(number2);
            ItemStack stack4 = (ItemStack)stacks.get(number3);
            if (stack3.isEmpty()) {
               this.numbers.add(number4);
               this.numbers.add(number5);
               stacks.set(number3, ItemStack.EMPTY);
               stacks.set(number2, stack4);
            } else {
               int number6 = this.a(numbers2, stacks);
               if (number6 < 0) {
                  this.warning("没有空格，跳过收纳袋排序", new Object[0]);
                  return;
               }

               this.numbers.add(number5);
               this.numbers.add(number6);
               this.numbers.add(number4);
               this.numbers.add(number5);
               this.numbers.add(number6);
               this.numbers.add(number4);
               stacks.set(number3, stack3);
               stacks.set(number2, stack4);
            }
         }
      }
   }

   private int a(List<Integer> numbers2, List<ItemStack> stacks) {
      for (int index = 0; index < stacks.size(); index++) {
         if (((ItemStack)stacks.get(index)).isEmpty()) {
            return (Integer)numbers2.get(index);
         }
      }

      ScreenHandler screenHandler = this.mc.player.currentScreenHandler;
      byte byteValue;
      int number;
      if (screenHandler instanceof PlayerScreenHandler) {
         byteValue = 9;
         number = 45;
      } else {
         byteValue = 0;
         number = screenHandler.slots.size();
      }

      for (int slotIndex = byteValue; slotIndex < number; slotIndex++) {
         if (screenHandler.getSlot(slotIndex).getStack().isEmpty()) {
            return slotIndex;
         }
      }

      return -1;
   }

   private void a(List<Integer> numbers2, List<ItemStack> stacks, List<ItemStack> stacks2) {
      int size = numbers2.size();

      for (int index = 0; index < stacks2.size(); index++) {
         ItemStack stack2 = (ItemStack)stacks2.get(index);
         ItemStack stack3 = (ItemStack)stacks.get(index);
         if (!b(stack3, stack2)) {
            int index2;
            for (index2 = size - 1; index2 >= 0; index2--) {
               ItemStack stack4 = (ItemStack)stacks.get(index2);
               if (a(stack4, stack2)) {
                  if (index2 >= stacks2.size()) {
                     break;
                  }

                  ItemStack stack5 = (ItemStack)stacks2.get(index2);
                  if (!a(stack4, stack5)) {
                     break;
                  }
               }
            }

            if (index2 >= 0 && index2 != index) {
               this.numbers.add((Integer)numbers2.get(index2));
               this.numbers.add((Integer)numbers2.get(index));
               ItemStack stack6 = (ItemStack)stacks.get(index2);
               stacks.set(index2, ItemStack.EMPTY);
               ItemStack stack7;
               if (c(stack3, stack6)) {
                  int count = stack3.getMaxCount() - stack3.getCount() - stack6.getCount();
                  if (count >= 0) {
                     ItemStack stack8 = (ItemStack)stacks.get(index);
                     stack8.increment(stack6.getCount());
                     index--;
                     continue;
                  }

                  stack7 = stack6.copyWithCount(-count);
                  ItemStack stack9 = (ItemStack)stacks.get(index);
                  stack9.setCount(stack9.getMaxCount());
               } else {
                  stack7 = stack3;
                  stacks.set(index, stack6);
                  index--;
               }

               while (!stack7.isEmpty()) {
                  int index3;
                  for (index3 = index + 1; index3 < stacks2.size(); index3++) {
                     ItemStack stack10 = (ItemStack)stacks2.get(index3);
                     if (e(stack10, stack7)) {
                        ItemStack stack11 = (ItemStack)stacks.get(index3);
                        if (!e(stack11, stack10)) {
                           this.numbers.add((Integer)numbers2.get(index3));
                           stacks.set(index3, stack7);
                           stack7 = stack11;
                           break;
                        }

                        if (c(stack11, stack7)) {
                           this.numbers.add((Integer)numbers2.get(index3));
                           int count2 = stack11.getMaxCount() - stack11.getCount() - stack7.getCount();
                           if (count2 < 0) {
                              stack11.setCount(stack11.getMaxCount());
                              stack7.setCount(-count2);
                           } else {
                              stack11.increment(stack7.getCount());
                              stack7 = ItemStack.EMPTY;
                              index--;
                           }
                           break;
                        }
                     }
                  }

                  if (index3 >= stacks2.size()) {
                     this.warning("错误的状态2", new Object[0]);
                     break;
                  }
               }
            }
         }
      }
   }

   private List<Integer> c() {
      ArrayList items = new ArrayList();
      if (this.y()) {
         int index = 0;

         for (int index2 = this.o(); index < index2; index++) {
            items.add(index);
         }

         return items;
      } else {
         Set elements = LotusUtils.c();

         for (int index3 = 9; index3 < 36; index3++) {
            if (!elements.contains(index3)) {
               items.add(index3);
            }
         }

         if ((Boolean)this.sortHotbar.get()) {
            for (int index4 = 36; index4 < 45; index4++) {
               if (!elements.contains(index4 - 36)) {
                  items.add(index4);
               }
            }
         }

         return items;
      }
   }

   private List<ItemStack> a(List<ItemStack> stacks) {
      LinkedHashMap<ItemClearUpEntry, ItemStack> stackByItemClearUpEntry = new LinkedHashMap<>();

      for (ItemStack stack2 : stacks) {
         if (!stack2.isEmpty()) {
            ItemClearUpEntry itemClearUpEntry = new ItemClearUpEntry(new ItemBo(stack2, true), b(stack2));
            ItemStack stack3 = (ItemStack)stackByItemClearUpEntry.get(itemClearUpEntry);
            if (stack3 == null) {
               stackByItemClearUpEntry.put(itemClearUpEntry, stack2.copy());
            } else {
               int count = stack3.getCount() + stack2.getCount();
               stack3.setCount(count);
            }
         }
      }

      ArrayList items = new ArrayList();

      for (Entry entry : stackByItemClearUpEntry.entrySet()) {
         ItemStack value = (ItemStack)entry.getValue();
         int maxCount = value.getMaxCount();

         int count2;
         for (count2 = value.getCount(); count2 >= maxCount; count2 -= maxCount) {
            ItemStack stack4 = value.copyWithCount(maxCount);
            items.add(stack4);
         }

         if (count2 > 0) {
            ItemStack stack5 = value.copyWithCount(count2);
            items.add(stack5);
         }
      }

      items.sort(comparator5);
      return items;
   }

   @EventHandler
   private void onMouseClick(MouseClickEvent event) {
      if (this.mc.currentScreen instanceof HandledScreen) {
         if (event.button == 0) {
            Slot slot = this.a(event.mouseX, event.mouseY, event.e, event.f);
            if (slot != null && slot.hasStack()) {
               boolean condition = this.B();
               boolean condition2 = this.A();
               if (!condition && !condition2) {
                  this.stack = slot.getStack().copy();
                  this.v = this.d(slot.id);
               } else {
                  if (condition) {
                     boolean condition3 = this.d(slot.id);
                     this.a(condition3, slot.getStack());
                     event.cancel();
                  } else if (condition2) {
                  }
               }
            }
         }
      }
   }

   private void a(boolean condition, ItemStack stack2) {
      DefaultedList defaultedList = this.mc.player.currentScreenHandler.slots;
      int number;
      int number2;
      if (condition) {
         number = 0;
         number2 = this.o();
      } else {
         number = this.o();
         number2 = number + this.n();
      }

      Item item = stack2.getItem();
      boolean condition2 = HeItemUtils.a(item);
      boolean condition3 = HeItemUtils.c(item);
      if (!condition2 && !condition3) {
         boolean condition4 = item == Items.ENCHANTED_BOOK || item == Items.OMINOUS_BOTTLE;
         ItemBo itemBo = condition4 ? new ItemBo(stack2) : null;

         for (int index = number; index < number2; index++) {
            Slot slot = (Slot)defaultedList.get(index);
            ItemStack stack3 = slot.getStack();
            if (stack3.getItem() == item && (!condition4 || itemBo.equals(new ItemBo(stack3)))) {
               this.a(slot);
            }
         }
      } else {
         Set elements = a(stack2);

         for (int index2 = number; index2 < number2; index2++) {
            Slot slot2 = (Slot)defaultedList.get(index2);
            ItemStack stack4 = slot2.getStack();
            Item item2 = stack4.getItem();
            boolean condition5 = condition2 ? HeItemUtils.a(item2) : HeItemUtils.c(item2);
            if (condition5 && elements.equals(a(stack4))) {
               this.a(slot2);
            }
         }
      }
   }

   private static Set<ItemBo> a(ItemStack stack2) {
      if (HeItemUtils.a(stack2.getItem())) {
         return new ShulkerBoxReader(stack2).e();
      } else {
         HashSet elements = new HashSet();
         BundleContentsComponent bundleContentsComponent = (BundleContentsComponent)stack2.get(DataComponentTypes.BUNDLE_CONTENTS);
         if (bundleContentsComponent != null && !bundleContentsComponent.isEmpty()) {
            for (ItemStack stack3 : bundleContentsComponent.iterate()) {
               elements.add(new ItemBo(stack3));
            }
         }

         return elements;
      }
   }

   private static String b(ItemStack stack2) {
      if (!HeItemUtils.a(stack2.getItem())) {
         return "";
      } else {
         ArrayList items = new ArrayList();
         Iterator iterator = new ShulkerBoxReader(stack2).m();

         while (iterator.hasNext()) {
            ItemStack stack3 = (ItemStack)iterator.next();
            if (!stack3.isEmpty()) {
               items.add("%05d#%d".formatted(Registries.ITEM.getRawId(stack3.getItem()), stack3.getComponents().hashCode()));
            }
         }

         items.sort(null);
         return String.join(",", items);
      }
   }

   @EventHandler
   private void onMouseDrag(MouseDragEvent event) {
      if (this.mc.currentScreen instanceof HandledScreen) {
         if (!this.x()) {
            if (this.w()) {
               this.a(event);
            } else if ((Boolean)this.dragActions.get() && this.A()) {
               Slot slot = this.a(event.a, event.b, event.f, event.g);
               if (slot != null && slot.hasStack()) {
                  this.a(slot);
                  event.cancel();
               }
            }
         }
      }
   }

   private void a(MouseDragEvent event) {
      boolean condition = event.c == 0;
      boolean condition2 = event.c == 1;
      if (condition || condition2) {
         event.cancel();
         Slot slot = this.a(event.a, event.b, event.f, event.g);
         if (slot != null) {
            if (condition) {
               if (!slot.hasStack()) {
                  return;
               }

               this.x = 1;
            } else {
               if (slot.hasStack()) {
                  return;
               }

               this.x = 2;
            }

            this.a(slot);
         }
      }
   }

   private boolean e(int number) {
      if (!this.w()) {
         this.z();
         return false;
      } else {
         boolean condition = !this.b(number).isEmpty();
         if (this.x == 1) {
            if (!condition) {
               return false;
            } else {
               InvUtils.click().slotId(number);
               return true;
            }
         } else if (condition) {
            return false;
         } else {
            this.mc.interactionManager.clickSlot(this.mc.player.currentScreenHandler.syncId, number, 1, SlotActionType.PICKUP, this.mc.player);
            return true;
         }
      }
   }

   private boolean w() {
      ItemStack stack2 = this.mc.player.currentScreenHandler.getCursorStack();
      return !stack2.isEmpty() && HeItemUtils.c(stack2.getItem());
   }

   @EventHandler
   private void onMouseRelease(MouseReleaseEvent event) {
      if ((event.c == 0 || event.c == 1) && this.x != 0) {
         this.z();
         event.cancel();
      } else if (event.c == 0) {
         if (this.B()) {
            Slot slot = this.a(event.a, event.b, event.d, event.e);
            if (slot == null && this.stack != null) {
               ItemStack stack2 = this.stack;
               boolean condition = this.v;
               this.z();
               this.w = true;
               if (!this.y()) {
                  this.a(false, stack2);
               } else {
                  this.a(condition, stack2);
               }

               return;
            }
         }

         this.w = false;
      }
   }

   @EventHandler
   private void onMouseScroll(MouseScrollEvent event) {
      if ((Boolean)this.scrollMove.get()) {
         if (this.mc.currentScreen instanceof HandledScreen) {
            if (!this.x()) {
               Slot slot = this.a(event.b(), event.c(), event.d(), event.e());
               if (slot != null && slot.hasStack()) {
                  double decimalValue = event.a();
                  if (decimalValue != 0.0) {
                     boolean condition = decimalValue > 0.0;
                     boolean condition2 = this.f(slot.id);
                     boolean condition3 = this.g(slot.id);
                     ItemStack stack2 = slot.getStack();
                     int number = -1;
                     int number2 = -1;
                     if (condition) {
                        if (condition2) {
                           number = this.c(stack2, false);
                           if (this.a(slot, stack2)) {
                              number2 = slot.id;
                           }
                        } else if (condition3) {
                           number = slot.id;
                           number2 = this.b(stack2, true);
                        }
                     } else if (condition2) {
                        number = slot.id;
                        number2 = this.b(stack2, false);
                     } else if (condition3) {
                        number = this.c(stack2, true);
                        if (this.a(slot, stack2)) {
                           number2 = slot.id;
                        }
                     }

                     if (number != -1 && number2 != -1) {
                        HeInvUtils.d(number, number2);
                        event.cancel();
                     }
                  }
               }
            }
         }
      }
   }

   @EventHandler
   private void onScreenClose(ScreenCloseEvent event) {
      this.z();
   }

   private boolean x() {
      return this.mc.currentScreen instanceof CreativeInventoryScreen creativeInventoryScreen ? !creativeInventoryScreen.isInventoryTabSelected() : false;
   }

   private boolean y() {
      return this.mc.currentScreen instanceof HandledScreen ? !(this.mc.player.currentScreenHandler instanceof PlayerScreenHandler) : false;
   }

   private Slot a(double decimalValue, double decimalValue2, int number, int number2) {
      ScreenHandler screenHandler = this.mc.player.currentScreenHandler;

      for (Slot slot : screenHandler.slots) {
         int number3 = slot.x + number;
         int number4 = slot.y + number2;
         boolean condition = decimalValue >= number3 && decimalValue < number3 + 18 && decimalValue2 >= number4 && decimalValue2 < number4 + 18;
         if (condition) {
            return slot;
         }
      }

      return null;
   }

   private void a(Slot slot) {
      this.linkedHashSet.add(slot.id);
   }

   private void z() {
      this.w = false;
      this.stack = null;
      this.v = false;
      this.x = 0;
      this.linkedHashSet.clear();
      this.numbers.clear();
   }

   private boolean a(Slot slot, ItemStack stack2) {
      return d(slot.getStack(), stack2);
   }

   private static boolean d(ItemStack stack2, ItemStack stack3) {
      return stack2.isEmpty() ? true : c(stack2, stack3);
   }

   private boolean a(ItemStack stack2, boolean condition) {
      if (condition) {
         PlayerInventory inventory = this.e();
         int slotIndex = 0;

         for (int index = this.n(); slotIndex < index; slotIndex++) {
            if (d(inventory.getStack(slotIndex), stack2)) {
               return true;
            }
         }

         return false;
      } else {
         ScreenHandler screenHandler = this.mc.player.currentScreenHandler;
         int slotIndex2 = 0;

         for (int index2 = this.o(); slotIndex2 < index2; slotIndex2++) {
            if (d(screenHandler.getSlot(slotIndex2).getStack(), stack2)) {
               return true;
            }
         }

         return false;
      }
   }

   private boolean f(int number) {
      return !(this.mc.player.currentScreenHandler instanceof PlayerScreenHandler) ? this.d(number) : number >= 9 && number < 36;
   }

   private boolean g(int number) {
      return !(this.mc.player.currentScreenHandler instanceof PlayerScreenHandler) ? !this.d(number) : number >= 36 && number < 45;
   }

   private int b(ItemStack stack2, boolean condition) {
      ScreenHandler screenHandler = this.mc.player.currentScreenHandler;

      for (Slot slot : screenHandler.slots) {
         if ((!condition || this.f(slot.id)) && (condition || this.g(slot.id)) && slot.hasStack() && c(slot.getStack(), stack2)) {
            return slot.id;
         }
      }

      for (Slot slot2 : screenHandler.slots) {
         if ((!condition || this.f(slot2.id)) && (condition || this.g(slot2.id)) && !slot2.hasStack()) {
            return slot2.id;
         }
      }

      return -1;
   }

   private int c(ItemStack stack2, boolean condition) {
      ScreenHandler screenHandler = this.mc.player.currentScreenHandler;

      for (Slot slot : screenHandler.slots) {
         if ((!condition || this.f(slot.id)) && (condition || this.g(slot.id)) && slot.hasStack() && a(slot.getStack(), stack2)) {
            return slot.id;
         }
      }

      return -1;
   }

   private boolean A() {
      long longValue = this.mc.getWindow().getHandle();
      return (Boolean)this.dragActions.get() && GLFW.glfwGetKey(longValue, ((Keybind)this.dragActionKey.get()).getValue()) == 1;
   }

   private boolean B() {
      long longValue = this.mc.getWindow().getHandle();
      return (Boolean)this.matchingItemActions.get() && GLFW.glfwGetKey(longValue, ((Keybind)this.matchingItemActionKey.get()).getValue()) == 1;
   }

   public static boolean a(ItemStack stack2, ItemStack stack3) {
      if (!e(stack2, stack3)) {
         return false;
      } else {
         return !f(stack2, stack3) ? false : g(stack2, stack3);
      }
   }

   public static boolean b(ItemStack stack2, ItemStack stack3) {
      if (!e(stack2, stack3)) {
         return false;
      } else if (stack2.getCount() != stack3.getCount()) {
         return false;
      } else {
         return !f(stack2, stack3) ? false : g(stack2, stack3);
      }
   }

   private static boolean e(ItemStack stack2, ItemStack stack3) {
      if (stack2.getItem() != stack3.getItem()) {
         return false;
      } else if (stack2.getItem() == Items.OMINOUS_BOTTLE) {
         return Objects.equals(ItemBo.a(stack2), ItemBo.a(stack3));
      } else {
         return !HeItemUtils.a(stack2.getItem()) ? true : b(stack2).equals(b(stack3));
      }
   }

   public static boolean c(ItemStack stack2, ItemStack stack3) {
      if (stack2.getItem() != stack3.getItem()) {
         return false;
      } else if (stack2.getCount() >= stack2.getMaxCount()) {
         return false;
      } else if (stack2.getItem() == Items.OMINOUS_BOTTLE && !Objects.equals(ItemBo.a(stack2), ItemBo.a(stack3))) {
         return false;
      } else {
         return !f(stack2, stack3) ? false : g(stack2, stack3);
      }
   }

   private static boolean f(ItemStack stack2, ItemStack stack3) {
      if (stack2.getItem() != Items.FILLED_MAP) {
         return true;
      } else {
         MapIdComponent mapIdComponent = (MapIdComponent)stack2.get(DataComponentTypes.MAP_ID);
         MapIdComponent mapIdComponent2 = (MapIdComponent)stack3.get(DataComponentTypes.MAP_ID);
         return mapIdComponent != null && mapIdComponent2 != null ? mapIdComponent.id() == mapIdComponent2.id() : mapIdComponent == mapIdComponent2;
      }
   }

   private static String c(ItemStack stack2) {
      return stack2.getName().getString();
   }

   private static boolean g(ItemStack stack2, ItemStack stack3) {
      Text text = stack2.getCustomName();
      Text text2 = stack3.getCustomName();
      if (text == null && text2 == null) {
         return true;
      } else {
         return text != null && text2 != null ? text.getString().equals(text2.getString()) : false;
      }
   }

   public boolean b() {
      return !this.numbers.isEmpty();
   }

   public void onDeactivate() {
      this.z();
   }
}
