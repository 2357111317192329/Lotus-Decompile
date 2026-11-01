package com.xiaohe66.mc.meteor.lotus.modules;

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
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import com.xiaohe66.mc.meteor.lotus.modules.placemap.AutoPlaceOrder;
import com.xiaohe66.mc.meteor.lotus.modules.placemap.PlaceMapPos;
import com.xiaohe66.mc.meteor.lotus.modules.step.Steps;
import com.xiaohe66.mc.meteor.lotus.util.HeInvUtils;
import com.xiaohe66.mc.meteor.lotus.util.NumberNameComparator;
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

public class AutoPlaceMap extends StepModule {
   private final Setting<AutoPlaceOrder> placeOrder = this.sgGeneral
      .add(((Builder)((Builder)((Builder)new Builder().name("放置顺序")).description("放置地图画的顺序")).defaultValue(AutoPlaceOrder.先竖后横)).build());
   private boolean wasRightClicking = false;
   private BlockPos blockPos1;
   private BlockPos blockPos2;
   private Direction playerDirection;
   private final List<PlaceMapPos> placePosList = new ArrayList<>();
   private int placeIndex;

   public AutoPlaceMap() {
      super("M自动贴画", "开启功能后, 给2个角放置展示框后自动贴画。支持从收纳袋取画, 超出手长范围的位置会等靠近后再贴。由<hn2>友情赞助开发");
      this.addStep(Steps.READY, this::preparePlace);
      this.addStep(Steps.PLACE, this::place);
      ClientTickEvents.END_CLIENT_TICK.register(var1 -> {
         if (this.mc.player != null && this.isActive() && this.step != Steps.PLACE) {
            boolean var2 = this.mc.options.useKey.isPressed();
            if (var2 && !this.wasRightClicking) {
               this.checkItemFramePlacement();
            }

            this.wasRightClicking = var2;
         }
      });
   }

   @Override
   public void onActivate() {
      this.init();
   }

   private void preparePlace() {
      ItemFrameEntity var1 = this.getItemFrameAtPosition(this.blockPos1);
      ItemFrameEntity var2 = this.getItemFrameAtPosition(this.blockPos2);
      if (var1 != null && var2 != null) {
         Direction var3 = var1.getFacing();
         if (var3 != var2.getFacing()) {
            this.warning("方向不一致");
         } else {
            this.playerDirection = var3.getOpposite();
            this.placePosList.clear();
            this.readyPlacePos();
            this.readyMap();
            this.setDelay();
            this.placeIndex = 1;
            this.step = Steps.PLACE;
         }
      }
   }

   private void place() {
      Map<String, Integer> var1 = new HashMap<>();

      for (PlaceMapPos var3 : this.placePosList) {
         ItemFrameEntity var4 = this.getItemFrameAtPosition(var3.getBlockPos());
         if (var4 == null || var4.getHeldItemStack().isEmpty()) {
            var1.merge(var3.getName(), 1, Integer::sum);
         }
      }

      if (var1.isEmpty()) {
         this.warning("放置完毕");
         this.toggle();
      } else {
         Set var14 = this.subtractInventoryCounts(var1);
         if (var14.isEmpty() || !this.moveMissingToInventory(var14)) {
            PlaceMapPos var15 = null;
            ItemFrameEntity var16 = null;
            PlaceMapPos var5 = null;
            ItemFrameEntity var6 = null;
            PlaceMapPos var7 = null;
            ItemFrameEntity var8 = null;
            int var9 = this.placePosList.size();

            for (int var10 = 0; var10 < var9; var10++) {
               PlaceMapPos var11 = this.placePosList.get(this.placeIndex);
               this.placeIndex++;
               if (this.placeIndex >= var9) {
                  this.placeIndex = 0;
               }

               ItemFrameEntity var12 = this.getItemFrameAtPosition(var11.getBlockPos());
               if ((var12 == null || var12.getHeldItemStack().isEmpty()) && !this.isOutOfReach(var11.getBlockPos(), var12)) {
                  if (var12 == null) {
                     if (var7 == null) {
                        var7 = var11;
                     }
                  } else {
                     FindItemResult var13 = this.findMap(var11.getName());
                     if (var13.found()) {
                        if (var13.isMainHand()) {
                           var15 = var11;
                           var16 = var12;
                           break;
                        }

                        if (var13.isHotbar()) {
                           if (var5 == null) {
                              var5 = var11;
                              var6 = var12;
                           }
                        } else if (var7 == null) {
                           var7 = var11;
                           var8 = var12;
                        }
                     }
                  }
               }
            }

            if (var15 != null) {
               this.lambda$doPlace$5(var15, var16);
            } else if (var5 != null) {
               this.lambda$doPlace$5(var5, var6);
            } else if (var7 != null) {
               this.lambda$doPlace$5(var7, var8);
            } else {
               if (!var14.isEmpty() && this.findBundleSlotWithAny(var14) == -1) {
                  this.info("缺少<地图画>, 身上和收纳袋中都没有: %s", var14);
               } else {
                  this.info("剩余位置超出手长范围, 等待玩家靠近");
               }

               this.setDelay(20);
            }
         }
      }
   }

   private Set<String> subtractInventoryCounts(Map<String, Integer> needCount) {
      for (int var2 = 0; var2 < 36; var2++) {
         ItemStack var3 = this.getItemStack(var2);
         Text var4 = var3.getCustomName();
         if (var3.getItem() == Items.FILLED_MAP && var4 != null) {
            needCount.merge(var4.getString(), -var3.getCount(), Integer::sum);
         }
      }

      Set var5 = new HashSet();
      needCount.forEach((var1, var2x) -> {
         if (var2x > 0) {
            var5.add(var1);
         }
      });
      return var5;
   }

   private void lambda$doPlace$5(PlaceMapPos placeMapPos, ItemFrameEntity itemFrame) {
      if (itemFrame == null) {
         FindItemResult var4 = this.findFrame();
         if (var4.found()) {
            HeInvUtils.withItemInHand(var4.slot(), () -> BlockUtils.place(placeMapPos.getBlockPos(), var4, 0));
            this.setDelay();
         } else {
            this.info("缺少<展示框>");
            this.toggle();
         }
      } else {
         FindItemResult var3 = this.findMap(placeMapPos.getName());
         if (var3.found()) {
            if (var3.isHotbar()) {
               if (var3.getHand() == null) {
                  InvUtils.swap(var3.slot(), false);
               } else {
                  this.interactEntity(itemFrame);
                  this.setDelay();
               }
            } else {
               HeInvUtils.swap(var3.slot(), 7);
            }
         } else {
            this.info("缺少<地图画>:" + placeMapPos.getName());
            this.setDelay();
         }
      }
   }

   private boolean moveMissingToInventory(Set<String> missingNames) {
      if (!(this.mc.player.currentScreenHandler instanceof PlayerScreenHandler)) {
         HeInvUtils.closeCurScreen();
         this.setDelay();
         return true;
      }

      int var2 = this.findBundleSlotWithAny(missingNames);
      if (var2 == -1) {
         return false;
      }

      int var3 = this.getFirstEmptySlot();
      if (var3 == -1) {
         return false;
      }

      HeInvUtils.stopSprinting();
      HeInvUtils.moveOneFromSlot(SlotUtils.indexToId(var2), SlotUtils.indexToId(var3));
      HeInvUtils.startSprinting();
      this.setDelay();
      return true;
   }

   private int findBundleSlotWithAny(Set<String> names) {
      for (int var2 = 0; var2 < 36; var2++) {
         ItemStack var3 = this.getItemStack(var2);
         if (var3.getItem() instanceof BundleItem) {
            BundleContentsComponent var4 = (BundleContentsComponent)var3.get(DataComponentTypes.BUNDLE_CONTENTS);
            if (var4 != null) {
               for (ItemStack var6 : var4.iterate()) {
                  Text var7 = var6.getCustomName();
                  if (var6.getItem() == Items.FILLED_MAP && var7 != null && names.contains(var7.getString())) {
                     return var2;
                  }
               }
            }
         }
      }

      return -1;
   }

   private boolean isOutOfReach(BlockPos pos, ItemFrameEntity itemFrame) {
      double var3 = itemFrame == null ? this.mc.player.getBlockInteractionRange() : this.mc.player.getEntityInteractionRange();
      return this.mc.player.getEyePos().squaredDistanceTo(pos.toCenterPos()) > var3 * var3;
   }

   private FindItemResult findMap(String mapName) {
      return InvUtils.find(
         var1 -> var1.getItem() == Items.FILLED_MAP && var1.getCustomName() != null && mapName.equals(var1.getCustomName().getString())
      );
   }

   private FindItemResult findFrame() {
      return InvUtils.find(var0 -> var0.getItem() == Items.ITEM_FRAME || var0.getItem() == Items.GLOW_ITEM_FRAME);
   }

   private void checkItemFramePlacement() {
      ClientPlayerEntity var1 = this.mc.player;
      ItemStack var2 = var1.getStackInHand(Hand.MAIN_HAND);
      ItemStack var3 = var1.getStackInHand(Hand.OFF_HAND);
      boolean var4 = var2.isOf(Items.ITEM_FRAME)
         || var3.isOf(Items.ITEM_FRAME)
         || var2.isOf(Items.GLOW_ITEM_FRAME)
         || var3.isOf(Items.GLOW_ITEM_FRAME);
      if (var4) {
         if (this.mc.crosshairTarget != null && this.mc.crosshairTarget.getType() == HitResult.Type.BLOCK) {
            BlockHitResult var5 = (BlockHitResult)this.mc.crosshairTarget;
            BlockPos var6 = var5.getBlockPos();
            Direction var7 = var5.getSide();
            BlockPos var8 = var6.offset(var7);
            if (this.blockPos1 == null) {
               this.blockPos1 = new BlockPos(var8);
            } else {
               this.blockPos2 = new BlockPos(var8);
               this.step = Steps.READY;
            }
         }
      }
   }

   private void readyMap() {
      int var1 = 0;

      for (PlaceMapPos var3 : this.placePosList) {
         ItemFrameEntity var4 = this.getItemFrameAtPosition(var3.getBlockPos());
         if (var4 != null && !var4.getHeldItemStack().isEmpty()) {
            var3.setDone(true);
         } else {
            var1++;
         }
      }

      List var8 = new ArrayList();

      for (int var9 = 0; var9 < 36; var9++) {
         ItemStack var11 = this.getItemStack(var9);
         if (var11.getItem() == Items.FILLED_MAP) {
            this.addMapNames(var8, var11);
         } else if (var11.getItem() instanceof BundleItem) {
            BundleContentsComponent var5 = (BundleContentsComponent)var11.get(DataComponentTypes.BUNDLE_CONTENTS);
            if (var5 != null) {
               for (ItemStack var7 : var5.iterate()) {
                  if (var7.getItem() == Items.FILLED_MAP) {
                     this.addMapNames(var8, var7);
                  }
               }
            }
         }
      }

      if (var8.size() < var1) {
         this.info("地图画数量不对, 还需要[%s]张, 身上和收纳袋中只有[%s]张", var1, var8.size());
         this.toggle();
      } else {
         var8.sort(NumberNameComparator.INSTANCE);
         int var10 = 0;

         for (PlaceMapPos var13 : this.placePosList) {
            if (!var13.isDone()) {
               var13.setName((String)var8.get(var10));
               var10++;
            }
         }
      }
   }

   private void addMapNames(List<String> mapNames, ItemStack stack) {
      Text var3 = stack.getCustomName();
      if (var3 != null) {
         int var4 = 0;

         for (int var5 = stack.getCount(); var4 < var5; var4++) {
            mapNames.add(var3.getString());
         }
      }
   }

   private void readyPlacePos() {
      if (this.playerDirection == Direction.NORTH) {
         if (this.blockPos1.getZ() != this.blockPos2.getZ()) {
            this.info("不在平面上");
            this.toggle();
            return;
         }

         if (this.placeOrder.get() == AutoPlaceOrder.先竖后横) {
            int var1 = this.blockPos1.getX();

            for (int var2 = this.blockPos2.getX(); var1 <= var2; var1++) {
               int var3 = this.blockPos1.getY();

               for (int var4 = this.blockPos2.getY(); var3 >= var4; var3--) {
                  this.placePosList.add(new PlaceMapPos(var1, var3, this.blockPos1.getZ()));
               }
            }
         } else {
            int var5 = this.blockPos1.getY();

            for (int var12 = this.blockPos2.getY(); var5 >= var12; var5--) {
               int var19 = this.blockPos1.getX();

               for (int var26 = this.blockPos2.getX(); var19 <= var26; var19++) {
                  this.placePosList.add(new PlaceMapPos(var19, var5, this.blockPos1.getZ()));
               }
            }
         }
      } else if (this.playerDirection == Direction.SOUTH) {
         if (this.blockPos1.getZ() != this.blockPos2.getZ()) {
            this.info("不在平面上");
            this.toggle();
            return;
         }

         if (this.placeOrder.get() == AutoPlaceOrder.先竖后横) {
            int var6 = this.blockPos1.getX();

            for (int var13 = this.blockPos2.getX(); var6 >= var13; var6--) {
               int var20 = this.blockPos1.getY();

               for (int var27 = this.blockPos2.getY(); var20 >= var27; var20--) {
                  this.placePosList.add(new PlaceMapPos(var6, var20, this.blockPos1.getZ()));
               }
            }
         } else {
            int var7 = this.blockPos1.getY();

            for (int var14 = this.blockPos2.getY(); var7 >= var14; var7--) {
               int var21 = this.blockPos1.getX();

               for (int var28 = this.blockPos2.getX(); var21 >= var28; var21--) {
                  this.placePosList.add(new PlaceMapPos(var21, var7, this.blockPos1.getZ()));
               }
            }
         }
      } else if (this.playerDirection == Direction.WEST) {
         if (this.blockPos1.getX() != this.blockPos2.getX()) {
            this.info("不在平面上");
            this.toggle();
            return;
         }

         if (this.placeOrder.get() == AutoPlaceOrder.先竖后横) {
            int var8 = this.blockPos1.getZ();

            for (int var15 = this.blockPos2.getZ(); var8 >= var15; var8--) {
               int var22 = this.blockPos1.getY();

               for (int var29 = this.blockPos2.getY(); var22 >= var29; var22--) {
                  this.placePosList.add(new PlaceMapPos(this.blockPos1.getX(), var22, var8));
               }
            }
         } else {
            int var9 = this.blockPos1.getY();

            for (int var16 = this.blockPos2.getY(); var9 >= var16; var9--) {
               int var23 = this.blockPos1.getZ();

               for (int var30 = this.blockPos2.getZ(); var23 >= var30; var23--) {
                  this.placePosList.add(new PlaceMapPos(this.blockPos1.getX(), var9, var23));
               }
            }
         }
      } else if (this.playerDirection == Direction.EAST) {
         if (this.blockPos1.getX() != this.blockPos2.getX()) {
            this.info("不在平面上");
            this.toggle();
            return;
         }

         if (this.placeOrder.get() == AutoPlaceOrder.先竖后横) {
            int var10 = this.blockPos1.getZ();

            for (int var17 = this.blockPos2.getZ(); var10 <= var17; var10++) {
               int var24 = this.blockPos1.getY();

               for (int var31 = this.blockPos2.getY(); var24 >= var31; var24--) {
                  this.placePosList.add(new PlaceMapPos(this.blockPos1.getX(), var24, var10));
               }
            }
         } else {
            int var11 = this.blockPos1.getY();

            for (int var18 = this.blockPos2.getY(); var11 >= var18; var11--) {
               int var25 = this.blockPos1.getZ();

               for (int var32 = this.blockPos2.getZ(); var25 <= var32; var25++) {
                  this.placePosList.add(new PlaceMapPos(this.blockPos1.getX(), var11, var25));
               }
            }
         }
      }
   }

   public ItemFrameEntity getItemFrameAtPosition(BlockPos framePos) {
      if (this.mc.world == null) {
         return null;
      }

      Box var2 = new Box(
         framePos.getX(),
         framePos.getY(),
         framePos.getZ(),
         framePos.getX() + 1,
         framePos.getY() + 1,
         framePos.getZ() + 1
      );
      List var3 = this.mc.world.getEntitiesByClass(ItemFrameEntity.class, var2, var1 -> var1.getBlockPos().equals(framePos));
      return var3.isEmpty() ? null : (ItemFrameEntity)var3.getFirst();
   }

   @EventHandler
   public void onRenderWorld(Render3DEvent event) {
      if (this.placePosList.isEmpty()) {
         if (this.blockPos1 != null) {
            event.renderer.box(this.blockPos1, Color.ORANGE, Color.BLUE, ShapeMode.Lines, 0);
         }
      } else {
         for (PlaceMapPos var3 : this.placePosList) {
            event.renderer.box(var3.getBlockPos(), Color.ORANGE, Color.BLUE, ShapeMode.Lines, 0);
         }
      }
   }

   private void init() {
      this.blockPos1 = null;
      this.blockPos2 = null;
      this.placePosList.clear();
      this.step = Steps.NONE;
   }

   @Override
   public void onDeactivate() {
      this.init();
   }
}
