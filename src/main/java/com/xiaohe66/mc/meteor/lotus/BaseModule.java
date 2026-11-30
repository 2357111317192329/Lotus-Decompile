package com.xiaohe66.mc.meteor.lotus;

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

public abstract class BaseModule extends Module {
   protected final SettingGroup defaultSettingGroup = this.settings.getDefaultGroup();
   public final Setting<Integer> delayTicks;
   private int remainingDelayTicks;
   private int inventoryScanIndex;
   private int containerScanIndex;
   private Step openingState = Steps.LEVEL2;
   private long lastOpenAttemptMillis = 0L;
   private BlockPos openingBlockPos;
   private static final long OPEN_TIMEOUT_MILLIS = 2000L;

   public BaseModule(String moduleName, String moduleDescription) {
      this(moduleName, moduleDescription, 5);
   }

   public BaseModule(String moduleName, String moduleDescription, int number) {
      this(moduleName, moduleDescription, number, 40);
   }

   public BaseModule(String moduleName, String moduleDescription, int number, int number2) {
      super(Const.category, moduleName, moduleDescription);
      boolean condition = number >= 0;
      this.delayTicks = this.defaultSettingGroup.add(((Builder)((Builder)((Builder)new Builder().name("延迟")).min(0).sliderMax(number2).defaultValue(number)).visible(() -> condition)).build());
   }

   protected boolean d() {
      if (this.remainingDelayTicks > 0) {
         this.remainingDelayTicks--;
         return false;
      } else {
         return true;
      }
   }

   protected PlayerInventory e() {
      return this.mc.player.getInventory();
   }

   protected ItemStack a(int slotIndex) {
      return this.e().getStack(slotIndex);
   }

   protected ItemStack b(int slotIndex) {
      ScreenHandler screenHandler = this.mc.player.currentScreenHandler;
      return screenHandler.getSlot(slotIndex).getStack();
   }

   protected ItemStack a(Predicate<ItemStack> predicate) {
      ItemStack stack2 = this.a((Function<ItemStack, ItemStack>)(value -> predicate.test(value) ? value.copy() : null));
      return stack2 == null ? ItemStack.EMPTY : stack2;
   }

   protected ItemStack b(Predicate<ItemStack> predicate) {
      return this.a((Predicate<ItemStack>)(value -> !LotusUtils.a(this.inventoryScanIndex) && predicate.test(value)));
   }

   protected <T> T a(Function<ItemStack, T> mapper) {
      int number = this.n();
      if (number <= 0) {
         return null;
      } else {
         for (int index = 0; index < number; index++) {
            this.inventoryScanIndex = (this.inventoryScanIndex + 1) % number;
            ItemStack stack2 = this.a(this.inventoryScanIndex);
            if (!stack2.isEmpty()) {
               Object value = mapper.apply(stack2);
               if (value != null) {
                  return (T)value;
               }
            }
         }

         return null;
      }
   }

   protected ShulkerBoxReader c(Predicate<ShulkerBoxReader> predicate) {
      return this.a((Function<ItemStack, ShulkerBoxReader>)(value -> {
         if (HeItemUtils.a(value.getItem())) {
            ShulkerBoxReader shulkerBoxReader = new ShulkerBoxReader(value);
            if (predicate.test(shulkerBoxReader)) {
               return shulkerBoxReader;
            }
         }

         return null;
      }));
   }

   protected ItemStack d(Predicate<ItemStack> predicate) {
      ItemStack stack2 = this.b((Function<ItemStack, ItemStack>)(value -> predicate.test(value) ? value.copy() : null));
      return stack2 == null ? ItemStack.EMPTY : stack2;
   }

   protected <T> T b(Function<ItemStack, T> mapper) {
      ScreenHandler screenHandler = this.mc.player.currentScreenHandler;
      int number = this.o();
      if (number <= 0) {
         return null;
      } else {
         for (int index = 0; index < number; index++) {
            this.containerScanIndex = (this.containerScanIndex + 1) % number;
            ItemStack stack2 = screenHandler.getSlot(this.containerScanIndex).getStack();
            if (!stack2.isEmpty()) {
               Object value = mapper.apply(stack2);
               if (value != null) {
                  return (T)value;
               }
            }
         }

         return null;
      }
   }

   protected ShulkerBoxReader e(Predicate<ShulkerBoxReader> predicate) {
      return this.b((Function<ItemStack, ShulkerBoxReader>)(value -> {
         if (HeItemUtils.a(value.getItem())) {
            ShulkerBoxReader shulkerBoxReader = new ShulkerBoxReader(value);
            if (predicate.test(shulkerBoxReader)) {
               return shulkerBoxReader;
            }
         }

         return null;
      }));
   }

   protected boolean f() {
      ScreenHandler screenHandler = this.mc.player.currentScreenHandler;
      int number = this.o();

      for (int slotIndex = 0; slotIndex < number; slotIndex++) {
         ItemStack stack2 = screenHandler.getSlot(slotIndex).getStack();
         if (stack2.isEmpty()) {
            return false;
         }
      }

      return true;
   }

   protected void a(BlockPos blockPos5, Consumer<ScreenHandler> consumer) {
      this.a(blockPos5, null, consumer);
   }

   protected void a(BlockPos blockPos5, Direction direction, Consumer<ScreenHandler> consumer) {
      ScreenHandler screenHandler = this.mc.player.currentScreenHandler;
      if (screenHandler instanceof PlayerScreenHandler || !blockPos5.equals(this.openingBlockPos)) {
         this.c(blockPos5, direction);
      } else if (!(screenHandler instanceof GenericContainerScreenHandler) && !(screenHandler instanceof ShulkerBoxScreenHandler)) {
         this.openingState = Steps.LEVEL2;
         HeInvUtils.a();
         this.warning("打开的容器错误", new Object[0]);
         this.l();
      } else {
         if (screenHandler.getRevision() <= 0) {
            if (System.currentTimeMillis() - this.lastOpenAttemptMillis > 2000L) {
               this.warning("容器内容未同步, 重新打开", new Object[0]);
               this.openingState = Steps.LEVEL2;
               this.openingBlockPos = null;
               HeInvUtils.a();
            }

            this.l();
            return;
         }

         this.openingState = Steps.LEVEL2;
         consumer.accept(screenHandler);
      }
   }

   protected void b(BlockPos blockPos5) {
      this.a(blockPos5, (Direction) null);
   }

   protected void a(BlockPos blockPos5, Direction direction) {
      Direction direction2 = direction == null ? BlockUtils.getDirection(blockPos5) : direction;
      Vec3i offset = direction2.getVector();
      double decimalValue = 0.45;
      Vec3d z2 = new Vec3d(blockPos5.getX() + 0.5 + offset.getX() * decimalValue, blockPos5.getY() + 0.5 + offset.getY() * decimalValue, blockPos5.getZ() + 0.5 + offset.getZ() * decimalValue);
      HeRotationUtils.a(z2, () -> HeBlockUtils.a(blockPos5, direction2, z2));
   }

   private void c(BlockPos blockPos5, Direction direction) {
      long timestampMillis = System.currentTimeMillis();
      if (this.openingState != Steps.LEVEL2 && timestampMillis - this.lastOpenAttemptMillis <= 1000L) {
         this.warning("打开没有反应...", new Object[0]);
      } else {
         if (direction == null) {
            HeBlockUtils.c(blockPos5);
         } else {
            HeBlockUtils.b(blockPos5, direction);
         }

         this.openingState = Steps.OPENING;
         this.lastOpenAttemptMillis = timestampMillis;
         this.openingBlockPos = new BlockPos(blockPos5);
      }

      this.l();
   }

   protected void b(BlockPos blockPos5, Direction direction) {
      Vec3d position;
      if (direction == Direction.UP) {
         double x2 = this.mc.player.getX();
         double z2 = this.mc.player.getZ();
         double x3 = blockPos5.getX() + 0.5;
         double z3 = blockPos5.getZ() + 0.5;
         double decimalValue = Math.abs(x2 - x3);
         double decimalValue2 = Math.abs(z2 - z3);
         double decimalValue3 = 0.4;
         double decimalValue4 = 0.5;
         double decimalValue5 = 0.5;
         if (decimalValue > decimalValue2) {
            decimalValue4 = x2 > x3 ? 0.5 + decimalValue3 : 0.5 - decimalValue3;
         } else {
            decimalValue5 = z2 > z3 ? 0.5 + decimalValue3 : 0.5 - decimalValue3;
         }

         double y2 = blockPos5.getY() + 0.95;
         position = new Vec3d(blockPos5.getX() + decimalValue4, y2, blockPos5.getZ() + decimalValue5);
      } else {
         Vec3i offset = direction.getVector();
         double decimalValue6 = 0.5;
         position = new Vec3d(blockPos5.getX() + 0.5 + offset.getX() * decimalValue6, blockPos5.getY() + 0.5 + offset.getY() * decimalValue6, blockPos5.getZ() + 0.5 + offset.getZ() * decimalValue6);
      }

      HeRotationUtils.a(position, () -> HeBlockUtils.a(blockPos5, direction, position));
   }

   protected void a(Entity entity) {
      Vec3d position = this.mc.player.getEntityPos();
      Vec3d position2 = entity.getEntityPos();
      EntityHitResult entityHitResult = ProjectileUtil.raycast(this.mc.player, position, position2, entity.getBoundingBox(), Entity::canHit, position.squaredDistanceTo(position2));
      if (entityHitResult == null) {
         HeRotationUtils.b(entity.getEyePos());
         this.mc.interactionManager.interactEntity(this.mc.player, entity, Hand.MAIN_HAND);
      } else {
         HeRotationUtils.b(entity.getEyePos());
         ActionResult actionResult = this.mc.interactionManager.interactEntityAtLocation(this.mc.player, entity, entityHitResult, Hand.MAIN_HAND);
         if (!actionResult.isAccepted()) {
            this.mc.interactionManager.interactEntity(this.mc.player, entity, Hand.MAIN_HAND);
         }
      }
   }

   protected boolean a(Predicate<ItemStack> predicate, String text) {
      FindItemResult findResult = InvUtils.find(predicate);
      if (!findResult.found()) {
         this.error(text, new Object[0]);
         this.toggle();
         return false;
      } else if (!findResult.isMainHand()) {
         HeInvUtils.a(findResult.slot(), this.g());
         return false;
      } else {
         return true;
      }
   }

   protected boolean f(Predicate<ItemStack> predicate) {
      FindItemResult findResult = InvUtils.find(predicate);
      if (!findResult.found()) {
         return false;
      } else if (!findResult.isMainHand()) {
         HeInvUtils.a(findResult.slot(), this.g());
         return false;
      } else {
         return true;
      }
   }

   protected int g() {
      return HeInvUtils.f();
   }

   protected boolean h() {
      return this.mc.player != null && this.mc.world != null;
   }

   protected long i() {
      return this.mc.world.getTimeOfDay();
   }

   protected long j() {
      return this.mc.world.getTimeOfDay() / 24000L;
   }

   protected long k() {
      return this.mc.world.getTimeOfDay() % 24000L;
   }

   protected void l() {
      this.remainingDelayTicks = (Integer)this.delayTicks.get();
   }

   protected void c(int remainingDelayTicks) {
      this.remainingDelayTicks = remainingDelayTicks;
   }

   public int m() {
      return this.remainingDelayTicks;
   }

   public int n() {
      return HeInvUtils.h();
   }

   public int o() {
      return HeInvUtils.g();
   }

   public boolean d(int number) {
      return number < this.o();
   }

   public int p() {
      PlayerInventory inventory = this.e();

      for (int slotIndex = 0; slotIndex < 36; slotIndex++) {
         ItemStack stack2 = inventory.getStack(slotIndex);
         if (stack2.isEmpty()) {
            return slotIndex;
         }
      }

      return -1;
   }

   public boolean q() {
      int number = this.o();
      ScreenHandler screenHandler = this.mc.player.currentScreenHandler;

      for (int slotIndex = 0; slotIndex < number; slotIndex++) {
         ItemStack stack2 = screenHandler.getSlot(slotIndex).getStack();
         if (stack2.isEmpty()) {
            return false;
         }
      }

      return true;
   }

   public boolean r() {
      int number = this.n();
      PlayerInventory inventory = this.e();

      for (int slotIndex = 0; slotIndex < number; slotIndex++) {
         ItemStack stack2 = inventory.getStack(slotIndex);
         if (stack2.isEmpty()) {
            return false;
         }
      }

      return true;
   }

   public void s() {
      this.inventoryScanIndex = this.n() - 1;
   }

   public int t() {
      return this.inventoryScanIndex;
   }

   public void u() {
      this.containerScanIndex = this.o() - 1;
   }

   public int v() {
      return this.containerScanIndex;
   }
}
