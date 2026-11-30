package com.xiaohe66.mc.meteor.lotus;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import meteordevelopment.meteorclient.events.render.Render3DEvent;
import meteordevelopment.meteorclient.renderer.ShapeMode;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.EnumSetting.Builder;
import meteordevelopment.meteorclient.utils.player.FindItemResult;
import meteordevelopment.meteorclient.utils.player.InvUtils;
import meteordevelopment.meteorclient.utils.player.SlotUtils;
import meteordevelopment.meteorclient.utils.render.color.Color;
import meteordevelopment.meteorclient.utils.world.BlockUtils;
import meteordevelopment.orbit.EventHandler;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.EndTick;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.BundleContentsComponent;
import net.minecraft.entity.decoration.ItemFrameEntity;
import net.minecraft.item.BundleItem;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.screen.PlayerScreenHandler;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult.Type;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;

public class AutoPlaceMap extends StepModule {
   private final Setting<AutoPlaceOrder> placementOrder = this.defaultSettingGroup
      .add(((Builder)((Builder)((Builder)new Builder().name("放置顺序")).description("放置地图画的顺序")).defaultValue(AutoPlaceOrder.b)).build());
   private boolean selectionKeyWasPressed = false;
   private BlockPos firstFramePos;
   private BlockPos lastFramePos;
   private Direction wallFacing;
   private final List<PlaceMapPos> mapPlacementPositions = new ArrayList<>();
   private int nextPlacementIndex;

   public AutoPlaceMap() {
      super("M自动贴画", "开启功能后, 给2个角放置展示框后自动贴画。支持从收纳袋取画, 超出手长范围的位置会等靠近后再贴。由<hn2>友情赞助开发");
      this.a(Steps.READY, this::w);
      this.a(Steps.PLACE, this::x);
      ClientTickEvents.END_CLIENT_TICK.register((EndTick)value -> {
         if (this.mc.player != null && this.isActive() && this.currentStep != Steps.PLACE) {
            boolean condition = this.mc.options.useKey.isPressed();
            if (condition && !this.selectionKeyWasPressed) {
               this.D();
            }

            this.selectionKeyWasPressed = condition;
         }
      });
   }

   public void onActivate() {
      this.G();
   }

   private void w() {
      ItemFrameEntity itemFrameEntity = this.a(this.firstFramePos);
      ItemFrameEntity itemFrameEntity2 = this.a(this.lastFramePos);
      if (itemFrameEntity != null && itemFrameEntity2 != null) {
         Direction facing = itemFrameEntity.getFacing();
         if (facing != itemFrameEntity2.getFacing()) {
            this.warning("方向不一致", new Object[0]);
         } else {
            this.wallFacing = facing.getOpposite();
            this.mapPlacementPositions.clear();
            this.F();
            this.E();
            this.l();
            this.nextPlacementIndex = 1;
            this.currentStep = Steps.PLACE;
         }
      }
   }

   private void x() {
      HashMap<String, Integer> numberByText = new HashMap<>();

      for (PlaceMapPos placeMapPos : this.mapPlacementPositions) {
         ItemFrameEntity itemFrameEntity = this.a(placeMapPos.a());
         if (itemFrameEntity == null || itemFrameEntity.getHeldItemStack().isEmpty()) {
            numberByText.merge(placeMapPos.b(), 1, Integer::sum);
         }
      }

      if (numberByText.isEmpty()) {
         this.warning("放置完毕", new Object[0]);
         this.toggle();
      } else {
         Set elements = this.a(numberByText);
         if (elements.isEmpty() || !this.a(elements)) {
            PlaceMapPos placeMapPos2 = null;
            ItemFrameEntity itemFrameEntity2 = null;
            PlaceMapPos placeMapPos3 = null;
            ItemFrameEntity itemFrameEntity3 = null;
            PlaceMapPos placeMapPos4 = null;
            ItemFrameEntity itemFrameEntity4 = null;
            int size = this.mapPlacementPositions.size();

            for (int index = 0; index < size; index++) {
               PlaceMapPos placeMapPos5 = this.mapPlacementPositions.get(this.nextPlacementIndex);
               this.nextPlacementIndex++;
               if (this.nextPlacementIndex >= size) {
                  this.nextPlacementIndex = 0;
               }

               ItemFrameEntity itemFrameEntity5 = this.a(placeMapPos5.a());
               if ((itemFrameEntity5 == null || itemFrameEntity5.getHeldItemStack().isEmpty()) && !this.a(placeMapPos5.a(), itemFrameEntity5)) {
                  if (itemFrameEntity5 == null) {
                     if (placeMapPos4 == null) {
                        placeMapPos4 = placeMapPos5;
                     }
                  } else {
                     FindItemResult findResult = this.b(placeMapPos5.b());
                     if (findResult.found()) {
                        if (findResult.isMainHand()) {
                           placeMapPos2 = placeMapPos5;
                           itemFrameEntity2 = itemFrameEntity5;
                           break;
                        }

                        if (findResult.isHotbar()) {
                           if (placeMapPos3 == null) {
                              placeMapPos3 = placeMapPos5;
                              itemFrameEntity3 = itemFrameEntity5;
                           }
                        } else if (placeMapPos4 == null) {
                           placeMapPos4 = placeMapPos5;
                           itemFrameEntity4 = itemFrameEntity5;
                        }
                     }
                  }
               }
            }

            if (placeMapPos2 != null) {
               this.a(placeMapPos2, itemFrameEntity2);
            } else if (placeMapPos3 != null) {
               this.a(placeMapPos3, itemFrameEntity3);
            } else if (placeMapPos4 != null) {
               this.a(placeMapPos4, itemFrameEntity4);
            } else {
               if (!elements.isEmpty() && this.b(elements) == -1) {
                  this.info("缺少<地图画>, 身上和收纳袋中都没有: %s", new Object[]{elements});
               } else {
                  this.info("剩余位置超出手长范围, 等待玩家靠近", new Object[0]);
               }

               this.c(20);
            }
         }
      }
   }

   private Set<String> a(Map<String, Integer> numberByText) {
      for (int index = 0; index < 36; index++) {
         ItemStack stack = this.a(index);
         Text text = stack.getCustomName();
         if (stack.getItem() == Items.FILLED_MAP && text != null) {
            numberByText.merge(text.getString(), -stack.getCount(), Integer::sum);
         }
      }

      HashSet elements = new HashSet();
      numberByText.forEach((text2, number) -> {
         if (number > 0) {
            elements.add(text2);
         }
      });
      return elements;
   }

   private void a(PlaceMapPos placeMapPos, ItemFrameEntity itemFrameEntity) {
      if (itemFrameEntity == null) {
         FindItemResult findResult = this.C();
         if (findResult.found()) {
            HeInvUtils.a(findResult.slot(), () -> BlockUtils.place(placeMapPos.a(), findResult, 0));
            this.l();
         } else {
            this.info("缺少<展示框>", new Object[0]);
            this.toggle();
         }
      } else {
         FindItemResult findResult2 = this.b(placeMapPos.b());
         if (findResult2.found()) {
            if (findResult2.isHotbar()) {
               if (findResult2.getHand() == null) {
                  InvUtils.swap(findResult2.slot(), false);
               } else {
                  this.a(itemFrameEntity);
                  this.l();
               }
            } else {
               HeInvUtils.a(findResult2.slot(), 7);
            }
         } else {
            this.info("缺少<地图画>:" + placeMapPos.b(), new Object[0]);
            this.l();
         }
      }
   }

   private boolean a(Set<String> texts) {
      if (!(this.mc.player.currentScreenHandler instanceof PlayerScreenHandler)) {
         HeInvUtils.a();
         this.l();
         return true;
      } else {
         int slotIndex = this.b(texts);
         if (slotIndex == -1) {
            return false;
         } else {
            int slotIndex2 = this.p();
            if (slotIndex2 == -1) {
               return false;
            } else {
               HeInvUtils.d(SlotUtils.indexToId(slotIndex), SlotUtils.indexToId(slotIndex2));
               this.l();
               return true;
            }
         }
      }
   }

   private int b(Set<String> texts) {
      for (int index = 0; index < 36; index++) {
         ItemStack stack = this.a(index);
         if (stack.getItem() instanceof BundleItem) {
            BundleContentsComponent bundleContentsComponent = (BundleContentsComponent)stack.get(DataComponentTypes.BUNDLE_CONTENTS);
            if (bundleContentsComponent != null) {
               for (ItemStack stack2 : bundleContentsComponent.iterate()) {
                  Text text = stack2.getCustomName();
                  if (stack2.getItem() == Items.FILLED_MAP && text != null && texts.contains(text.getString())) {
                     return index;
                  }
               }
            }
         }
      }

      return -1;
   }

   private boolean a(BlockPos blockPos, ItemFrameEntity itemFrameEntity) {
      double decimalValue = itemFrameEntity == null ? this.mc.player.getBlockInteractionRange() : this.mc.player.getEntityInteractionRange();
      return this.mc.player.getEyePos().squaredDistanceTo(blockPos.toCenterPos()) > decimalValue * decimalValue;
   }

   private FindItemResult b(String text) {
      return InvUtils.find(value -> value.getItem() == Items.FILLED_MAP && value.getCustomName() != null && text.equals(value.getCustomName().getString()));
   }

   private FindItemResult C() {
      return InvUtils.find(value -> value.getItem() == Items.ITEM_FRAME || value.getItem() == Items.GLOW_ITEM_FRAME);
   }

   private void D() {
      ClientPlayerEntity clientPlayerEntity = this.mc.player;
      ItemStack stack = clientPlayerEntity.getStackInHand(Hand.MAIN_HAND);
      ItemStack stack2 = clientPlayerEntity.getStackInHand(Hand.OFF_HAND);
      boolean condition = stack.isOf(Items.ITEM_FRAME) || stack2.isOf(Items.ITEM_FRAME) || stack.isOf(Items.GLOW_ITEM_FRAME) || stack2.isOf(Items.GLOW_ITEM_FRAME);
      if (condition) {
         if (this.mc.crosshairTarget != null && this.mc.crosshairTarget.getType() == Type.BLOCK) {
            BlockHitResult blockHitResult = (BlockHitResult)this.mc.crosshairTarget;
            BlockPos blockPos = blockHitResult.getBlockPos();
            Direction direction = blockHitResult.getSide();
            BlockPos blockPos2 = blockPos.offset(direction);
            if (this.firstFramePos == null) {
               this.firstFramePos = new BlockPos(blockPos2);
            } else {
               this.lastFramePos = new BlockPos(blockPos2);
               this.currentStep = Steps.READY;
            }
         }
      }
   }

   private void E() {
      int index = 0;

      for (PlaceMapPos placeMapPos : this.mapPlacementPositions) {
         ItemFrameEntity itemFrameEntity = this.a(placeMapPos.a());
         if (itemFrameEntity != null && !itemFrameEntity.getHeldItemStack().isEmpty()) {
            placeMapPos.a(true);
         } else {
            index++;
         }
      }

      ArrayList items = new ArrayList();

      for (int index2 = 0; index2 < 36; index2++) {
         ItemStack stack = this.a(index2);
         if (stack.getItem() == Items.FILLED_MAP) {
            this.a(items, stack);
         } else if (stack.getItem() instanceof BundleItem) {
            BundleContentsComponent bundleContentsComponent = (BundleContentsComponent)stack.get(DataComponentTypes.BUNDLE_CONTENTS);
            if (bundleContentsComponent != null) {
               for (ItemStack stack2 : bundleContentsComponent.iterate()) {
                  if (stack2.getItem() == Items.FILLED_MAP) {
                     this.a(items, stack2);
                  }
               }
            }
         }
      }

      if (items.size() < index) {
         this.info("地图画数量不对, 还需要[%s]张, 身上和收纳袋中只有[%s]张", new Object[]{index, items.size()});
         this.toggle();
      } else {
         items.sort(NumberNameComparator.INSTANCE);
         int index3 = 0;

         for (PlaceMapPos placeMapPos2 : this.mapPlacementPositions) {
            if (!placeMapPos2.c()) {
               placeMapPos2.a((String)items.get(index3));
               index3++;
            }
         }
      }
   }

   private void a(List<String> texts, ItemStack stack) {
      Text text = stack.getCustomName();
      if (text != null) {
         int index = 0;

         for (int count = stack.getCount(); index < count; index++) {
            texts.add(text.getString());
         }
      }
   }

   private void F() {
      if (this.wallFacing == Direction.NORTH) {
         if (this.firstFramePos.getZ() != this.lastFramePos.getZ()) {
            this.info("不在平面上", new Object[0]);
            this.toggle();
            return;
         }

         if (this.placementOrder.get() == AutoPlaceOrder.b) {
            int x = this.firstFramePos.getX();

            for (int x2 = this.lastFramePos.getX(); x <= x2; x++) {
               int y = this.firstFramePos.getY();

               for (int y2 = this.lastFramePos.getY(); y >= y2; y--) {
                  this.mapPlacementPositions.add(new PlaceMapPos(x, y, this.firstFramePos.getZ()));
               }
            }
         } else {
            int y3 = this.firstFramePos.getY();

            for (int y4 = this.lastFramePos.getY(); y3 >= y4; y3--) {
               int x3 = this.firstFramePos.getX();

               for (int x4 = this.lastFramePos.getX(); x3 <= x4; x3++) {
                  this.mapPlacementPositions.add(new PlaceMapPos(x3, y3, this.firstFramePos.getZ()));
               }
            }
         }
      } else if (this.wallFacing == Direction.SOUTH) {
         if (this.firstFramePos.getZ() != this.lastFramePos.getZ()) {
            this.info("不在平面上", new Object[0]);
            this.toggle();
            return;
         }

         if (this.placementOrder.get() == AutoPlaceOrder.b) {
            int x5 = this.firstFramePos.getX();

            for (int x6 = this.lastFramePos.getX(); x5 >= x6; x5--) {
               int y5 = this.firstFramePos.getY();

               for (int y6 = this.lastFramePos.getY(); y5 >= y6; y5--) {
                  this.mapPlacementPositions.add(new PlaceMapPos(x5, y5, this.firstFramePos.getZ()));
               }
            }
         } else {
            int y7 = this.firstFramePos.getY();

            for (int y8 = this.lastFramePos.getY(); y7 >= y8; y7--) {
               int x7 = this.firstFramePos.getX();

               for (int x8 = this.lastFramePos.getX(); x7 >= x8; x7--) {
                  this.mapPlacementPositions.add(new PlaceMapPos(x7, y7, this.firstFramePos.getZ()));
               }
            }
         }
      } else if (this.wallFacing == Direction.WEST) {
         if (this.firstFramePos.getX() != this.lastFramePos.getX()) {
            this.info("不在平面上", new Object[0]);
            this.toggle();
            return;
         }

         if (this.placementOrder.get() == AutoPlaceOrder.b) {
            int z = this.firstFramePos.getZ();

            for (int z2 = this.lastFramePos.getZ(); z >= z2; z--) {
               int y9 = this.firstFramePos.getY();

               for (int y10 = this.lastFramePos.getY(); y9 >= y10; y9--) {
                  this.mapPlacementPositions.add(new PlaceMapPos(this.firstFramePos.getX(), y9, z));
               }
            }
         } else {
            int y11 = this.firstFramePos.getY();

            for (int y12 = this.lastFramePos.getY(); y11 >= y12; y11--) {
               int z3 = this.firstFramePos.getZ();

               for (int z4 = this.lastFramePos.getZ(); z3 >= z4; z3--) {
                  this.mapPlacementPositions.add(new PlaceMapPos(this.firstFramePos.getX(), y11, z3));
               }
            }
         }
      } else if (this.wallFacing == Direction.EAST) {
         if (this.firstFramePos.getX() != this.lastFramePos.getX()) {
            this.info("不在平面上", new Object[0]);
            this.toggle();
            return;
         }

         if (this.placementOrder.get() == AutoPlaceOrder.b) {
            int z5 = this.firstFramePos.getZ();

            for (int z6 = this.lastFramePos.getZ(); z5 <= z6; z5++) {
               int y13 = this.firstFramePos.getY();

               for (int y14 = this.lastFramePos.getY(); y13 >= y14; y13--) {
                  this.mapPlacementPositions.add(new PlaceMapPos(this.firstFramePos.getX(), y13, z5));
               }
            }
         } else {
            int y15 = this.firstFramePos.getY();

            for (int y16 = this.lastFramePos.getY(); y15 >= y16; y15--) {
               int z7 = this.firstFramePos.getZ();

               for (int z8 = this.lastFramePos.getZ(); z7 <= z8; z7++) {
                  this.mapPlacementPositions.add(new PlaceMapPos(this.firstFramePos.getX(), y15, z7));
               }
            }
         }
      }
   }

   public ItemFrameEntity a(BlockPos blockPos) {
      if (this.mc.world == null) {
         return null;
      } else {
         Box bounds = new Box(blockPos.getX(), blockPos.getY(), blockPos.getZ(), blockPos.getX() + 1, blockPos.getY() + 1, blockPos.getZ() + 1);
         List items = this.mc.world.getEntitiesByClass(ItemFrameEntity.class, bounds, value -> value.getBlockPos().equals(blockPos));
         return items.isEmpty() ? null : (ItemFrameEntity)items.getFirst();
      }
   }

   @EventHandler
   public void onRenderWorld(Render3DEvent event) {
      if (this.mapPlacementPositions.isEmpty()) {
         if (this.firstFramePos != null) {
            event.renderer.box(this.firstFramePos, Color.ORANGE, Color.BLUE, ShapeMode.Lines, 0);
         }
      } else {
         for (PlaceMapPos placeMapPos : this.mapPlacementPositions) {
            event.renderer.box(placeMapPos.a(), Color.ORANGE, Color.BLUE, ShapeMode.Lines, 0);
         }
      }
   }

   private void G() {
      this.firstFramePos = null;
      this.lastFramePos = null;
      this.mapPlacementPositions.clear();
      this.currentStep = Steps.NONE;
   }

   @Override
   public void onDeactivate() {
      this.G();
   }
}
