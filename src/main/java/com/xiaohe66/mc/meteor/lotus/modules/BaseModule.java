package com.xiaohe66.mc.meteor.lotus.modules;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.entity.projectile.ProjectileUtil;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.GenericContainerScreenHandler;
import net.minecraft.screen.PlayerScreenHandler;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.ShulkerBoxScreenHandler;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.Vec3i;
import com.xiaohe66.mc.meteor.lotus.modules.step.Step;
import com.xiaohe66.mc.meteor.lotus.modules.step.Steps;
import com.xiaohe66.mc.meteor.lotus.util.Const;
import com.xiaohe66.mc.meteor.lotus.util.HeBlockUtils;
import com.xiaohe66.mc.meteor.lotus.util.HeInvUtils;
import com.xiaohe66.mc.meteor.lotus.util.HeItemUtils;
import com.xiaohe66.mc.meteor.lotus.util.HeRotationUtils;
import com.xiaohe66.mc.meteor.lotus.util.LotusUtils;
import com.xiaohe66.mc.meteor.lotus.util.ShulkerBoxReader;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.settings.IntSetting.Builder;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.player.FindItemResult;
import meteordevelopment.meteorclient.utils.player.InvUtils;
import meteordevelopment.meteorclient.utils.world.BlockUtils;

public abstract class BaseModule extends Module {
   protected final SettingGroup sgGeneral = this.settings.getDefaultGroup();
   public final Setting<Integer> delay;
   private int delayTimer;
   private int curPlayerSlot;
   private int curScreenSlot;
   private Step openStatus = Steps.IDLE;
   private long lastOpenTime = 0L;
   private BlockPos lastBlockPos;

   public BaseModule(String name, String description) {
      this(name, description, 5);
   }

   public BaseModule(String name, String description, int defaultDelay) {
      this(name, description, defaultDelay, 40);
   }

   public BaseModule(String name, String description, int defaultDelay, int max) {
      super(Const.CATEGORY, name, description);
      boolean var5 = defaultDelay >= 0;
      this.delay = this.sgGeneral.add(new Builder().name("延迟").min(0).sliderMax(max).defaultValue(defaultDelay).visible(() -> var5).build());
   }

   protected boolean checkAndDecrement() {
      if (this.delayTimer > 0) {
         this.delayTimer--;
         return false;
      } else {
         return true;
      }
   }

   protected PlayerInventory getPlayerInventory() {
      return this.mc.player.getInventory();
   }

   protected ItemStack getItemStack(int slot) {
      return this.getPlayerInventory().getStack(slot);
   }

   protected ItemStack getItemStackBySlotId(int slotId) {
      ScreenHandler var2 = this.mc.player.currentScreenHandler;
      return var2.getSlot(slotId).getStack();
   }

   protected ItemStack findPlayerStack(Predicate<ItemStack> predicate) {
      ItemStack var2 = this.findPlayerStackByFunction(var1 -> predicate.test(var1) ? var1.copy() : null);
      return var2 == null ? ItemStack.EMPTY : var2;
   }

   protected ItemStack findPlayerStackSkipLocked(Predicate<ItemStack> predicate) {
      return this.findPlayerStack(var2 -> !LotusUtils.isLockedSlot(this.curPlayerSlot) && predicate.test(var2));
   }

   protected <T> T findPlayerStackByFunction(Function<ItemStack, T> function) {
      int var2 = this.curPlayerSlot;
      int var3 = this.getPlayerMainSize() - 1;

      do {
         if (this.curPlayerSlot >= var3) {
            this.curPlayerSlot = 0;
         } else {
            this.curPlayerSlot++;
         }

         ItemStack var4 = this.getItemStack(this.curPlayerSlot);
         if (!var4.isEmpty()) {
            Object var5 = function.apply(var4);
            if (var5 != null) {
               return (T)var5;
            }
         }
      } while (this.curPlayerSlot != var2);

      return null;
   }

   protected ShulkerBoxReader findShulkerInPlayer(Predicate<ShulkerBoxReader> predicate) {
      return this.findPlayerStackByFunction(var1 -> {
         if (HeItemUtils.isShulkerBox(var1.getItem())) {
            ShulkerBoxReader var2 = new ShulkerBoxReader(var1);
            if (predicate.test(var2)) {
               return var2;
            }
         }

         return null;
      });
   }

   protected ItemStack findScreenStack(Predicate<ItemStack> predicate) {
      ItemStack var2 = this.findScreenStackByFunction(var1 -> predicate.test(var1) ? var1.copy() : null);
      return var2 == null ? ItemStack.EMPTY : var2;
   }

   protected <T> T findScreenStackByFunction(Function<ItemStack, T> function) {
      ScreenHandler var2 = this.mc.player.currentScreenHandler;
      int var3 = this.getScreenMainSize() - 1;
      int var4 = this.curScreenSlot;

      do {
         if (this.curScreenSlot >= var3) {
            this.curScreenSlot = 0;
         } else {
            this.curScreenSlot++;
         }

         ItemStack var5 = var2.getSlot(this.curScreenSlot).getStack();
         if (!var5.isEmpty()) {
            Object var6 = function.apply(var5);
            if (var6 != null) {
               return (T)var6;
            }
         }
      } while (this.curScreenSlot != var4);

      return null;
   }

   protected ShulkerBoxReader findShulkerInScreen(Predicate<ShulkerBoxReader> predicate) {
      return this.findScreenStackByFunction(var1 -> {
         if (HeItemUtils.isShulkerBox(var1.getItem())) {
            ShulkerBoxReader var2 = new ShulkerBoxReader(var1);
            if (predicate.test(var2)) {
               return var2;
            }
         }

         return null;
      });
   }

   protected boolean hasScreenFull() {
      ScreenHandler var1 = this.mc.player.currentScreenHandler;
      int var2 = this.getScreenMainSize();

      for (int var3 = 0; var3 < var2; var3++) {
         ItemStack var4 = var1.getSlot(var3).getStack();
         if (var4.isEmpty()) {
            return false;
         }
      }

      return true;
   }

   protected void openChest(BlockPos blockPos, Consumer<ScreenHandler> consumer) {
      this.openKit(blockPos, null, consumer);
   }

   protected void openKit(BlockPos blockPos, Direction direction, Consumer<ScreenHandler> consumer) {
      ScreenHandler var4 = this.mc.player.currentScreenHandler;
      if (var4 instanceof PlayerScreenHandler || !blockPos.equals(this.lastBlockPos)) {
         this.tryRotateAndOpen(blockPos, direction);
      } else if (!(var4 instanceof GenericContainerScreenHandler) && !(var4 instanceof ShulkerBoxScreenHandler)) {
         this.openStatus = Steps.IDLE;
         HeInvUtils.closeCurScreen();
         this.warning("打开的容器错误");
         this.setDelay();
      } else {
         this.openStatus = Steps.IDLE;
         consumer.accept(var4);
      }
   }

   protected void rotateAndOpen(BlockPos blockPos) {
      this.rotateAndOpen(blockPos, null);
   }

   protected void rotateAndOpen(BlockPos blockPos, Direction direction) {
      Direction var3 = direction == null ? BlockUtils.getDirection(blockPos) : direction;
      Vec3i var4 = var3.getVector();
      double var5 = 0.45;
      Vec3d var7 = new Vec3d(
         blockPos.getX() + 0.5 + var4.getX() * var5,
         blockPos.getY() + 0.5 + var4.getY() * var5,
         blockPos.getZ() + 0.5 + var4.getZ() * var5
      );
      HeRotationUtils.rotate(var7, () -> HeBlockUtils.open(blockPos, var3, var7));
   }

   private void tryRotateAndOpen(BlockPos blockPos, Direction direction) {
      long var3 = System.currentTimeMillis();
      if (this.openStatus != Steps.IDLE && var3 - this.lastOpenTime <= 1000L) {
         this.warning("打开没有反应...");
      } else {
         if (direction == null) {
            HeBlockUtils.clickAdjacentBlock(blockPos);
         } else {
            HeBlockUtils.open(blockPos, direction);
         }

         this.openStatus = Steps.OPENING;
         this.lastOpenTime = var3;
         this.lastBlockPos = new BlockPos(blockPos);
      }

      this.setDelay();
   }

   protected void rotateAndOpenWithOffset(BlockPos var1, Direction var2) {
      Vec3d var3;
      if (var2 == Direction.UP) {
         double var4 = this.mc.player.getX();
         double var6 = this.mc.player.getZ();
         double var8 = var1.getX() + 0.5;
         double var10 = var1.getZ() + 0.5;
         double var12 = Math.abs(var4 - var8);
         double var14 = Math.abs(var6 - var10);
         double var16 = 0.4;
         double var18 = 0.5;
         double var20 = 0.5;
         if (var12 > var14) {
            var18 = var4 > var8 ? 0.5 + var16 : 0.5 - var16;
         } else {
            var20 = var6 > var10 ? 0.5 + var16 : 0.5 - var16;
         }

         double var22 = var1.getY() + 0.95;
         var3 = new Vec3d(var1.getX() + var18, var22, var1.getZ() + var20);
      } else {
         Vec3i var24 = var2.getVector();
         double var5 = 0.5;
         var3 = new Vec3d(
            var1.getX() + 0.5 + var24.getX() * var5,
            var1.getY() + 0.5 + var24.getY() * var5,
            var1.getZ() + 0.5 + var24.getZ() * var5
         );
      }

      HeRotationUtils.rotate(var3, () -> HeBlockUtils.open(var1, var2, var3));
   }

   protected void interactEntity(Entity entity) {
      Vec3d var2 = this.mc.player.getEntityPos();
      Vec3d var3 = entity.getEntityPos();
      EntityHitResult var4 = ProjectileUtil.raycast(this.mc.player, var2, var3, entity.getBoundingBox(), Entity::canHit, var2.squaredDistanceTo(var3));
      if (var4 == null) {
         HeRotationUtils.keepRotation(entity.getEyePos());
         this.mc.interactionManager.interactEntity(this.mc.player, entity, Hand.MAIN_HAND);
      } else {
         HeRotationUtils.keepRotation(entity.getEyePos());
         ActionResult var5 = this.mc.interactionManager.interactEntityAtLocation(this.mc.player, entity, var4, Hand.MAIN_HAND);
         if (!var5.isAccepted()) {
            this.mc.interactionManager.interactEntity(this.mc.player, entity, Hand.MAIN_HAND);
         }
      }
   }

   protected boolean ensureItemInMainHand(Predicate<ItemStack> predicate, String notFoundMessage) {
      FindItemResult var3 = InvUtils.find(predicate);
      if (!var3.found()) {
         this.error(notFoundMessage);
         this.toggle();
         return false;
      } else if (!var3.isMainHand()) {
         HeInvUtils.swap(var3.slot(), this.getMainSlot());
         return false;
      } else {
         return true;
      }
   }

   protected boolean swapToMainHand(Predicate<ItemStack> predicate) {
      FindItemResult var2 = InvUtils.find(predicate);
      if (!var2.found()) {
         return false;
      } else if (!var2.isMainHand()) {
         HeInvUtils.swap(var2.slot(), this.getMainSlot());
         return false;
      } else {
         return true;
      }
   }

   protected int getMainSlot() {
      return HeInvUtils.getMainSlot();
   }

   protected boolean isReady() {
      return this.mc.player != null && this.mc.world != null;
   }

   protected long mcTime() {
      return this.mc.world.getTimeOfDay();
   }

   protected long mcDay() {
      return this.mc.world.getTimeOfDay() / 24000L;
   }

   protected long mcTimeOfDay() {
      return this.mc.world.getTimeOfDay() % 24000L;
   }

   protected void setDelay() {
      this.delayTimer = this.delay.get();
   }

   protected void setDelay(int delay) {
      this.delayTimer = delay;
   }

   public int getDelayTimer() {
      return this.delayTimer;
   }

   public int getPlayerMainSize() {
      return HeInvUtils.getPlayerMainSize();
   }

   public int getScreenMainSize() {
      return HeInvUtils.getScreenMainSize();
   }

   public boolean isContainer(int slotId) {
      return slotId < this.getScreenMainSize();
   }

   public int getFirstEmptySlot() {
      PlayerInventory var1 = this.getPlayerInventory();

      for (int var2 = 0; var2 < 36; var2++) {
         ItemStack var3 = var1.getStack(var2);
         if (var3.isEmpty()) {
            return var2;
         }
      }

      return -1;
   }

   public boolean isContainerFull() {
      int var1 = this.getScreenMainSize();
      ScreenHandler var2 = this.mc.player.currentScreenHandler;

      for (int var3 = 0; var3 < var1; var3++) {
         ItemStack var4 = var2.getSlot(var3).getStack();
         if (var4.isEmpty()) {
            return false;
         }
      }

      return true;
   }

   public boolean isInvFull() {
      int var1 = this.getPlayerMainSize();
      PlayerInventory var2 = this.getPlayerInventory();

      for (int var3 = 0; var3 < var1; var3++) {
         ItemStack var4 = var2.getStack(var3);
         if (var4.isEmpty()) {
            return false;
         }
      }

      return true;
   }

   public void initCurPlayerSlot() {
      this.curPlayerSlot = this.getPlayerMainSize() - 1;
   }

   public int getCurPlayerSlot() {
      return this.curPlayerSlot;
   }

   public void initCurScreenSlot() {
      this.curPlayerSlot = this.getScreenMainSize() - 1;
   }

   public int getCurScreenSlot() {
      return this.curScreenSlot;
   }
}
