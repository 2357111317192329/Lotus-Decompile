package com.xiaohe66.mc.meteor.lotus.modules;

import net.minecraft.block.entity.SignBlockEntity;
import net.minecraft.block.entity.SignText;
import net.minecraft.client.gui.screen.ingame.AbstractSignEditScreen;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.c2s.play.UpdateSignC2SPacket;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.util.DyeColor;
import com.xiaohe66.mc.meteor.lotus.event.HeOpenScreenEvent;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayDeque;
import java.util.Queue;
import meteordevelopment.meteorclient.events.game.OpenScreenEvent;
import meteordevelopment.meteorclient.events.packets.PacketEvent.Send;
import meteordevelopment.meteorclient.events.world.TickEvent.Post;
import meteordevelopment.meteorclient.mixin.AbstractSignEditScreenAccessor;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.StringSetting.Builder;
import meteordevelopment.orbit.EventHandler;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;


public class AutoSignPlus extends BaseModule {
   private static final Logger log = LoggerFactory.getLogger(AutoSignPlus.class);
   private static final String PLAYER_NAME_KEY = "${name}";
   private static final String TIME_KEY_START = "$time{";
   private static final String TIME_KEY_END = "}";
   private static final DateTimeFormatter DATE_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy.MM.dd HH:mm");
   private final Setting<String> line1 = this.sgGeneral.add(new Builder().name("第1行").defaultValue("${name}").build());
   private final Setting<String> line2 = this.sgGeneral.add(new Builder().name("第2行").defaultValue("was here,到此一游").build());
   private final Setting<String> line3 = this.sgGeneral.add(new Builder().name("第3行").defaultValue("lotus by xiaohe66").build());
   private final Setting<String> line4 = this.sgGeneral.add(new Builder().name("第4行").defaultValue("$time{yyyy.MM.dd HH:mm}").build());
   private final Setting<Boolean> onlyEmpty = this.sgGeneral
      .add(new meteordevelopment.meteorclient.settings.BoolSetting.Builder().name("只填写空白牌子").defaultValue(true).build());
   private final Setting<Boolean> autoSubmit = this.sgGeneral
      .add(new meteordevelopment.meteorclient.settings.BoolSetting.Builder().name("自动提交").description("自动提交告示牌文本，不需要手动点击确定").defaultValue(true).build());
   private final Setting<Boolean> syncSettings = this.sgGeneral
      .add(new meteordevelopment.meteorclient.settings.BoolSetting.Builder().name("同步设置").description("手动编辑告示牌时，同步更新行文本设置").defaultValue(false).build());
   private final Queue<UpdateSignC2SPacket> pendingPackets = new ArrayDeque<>();

   public AutoSignPlus() {
      super("L自动签名", "自动写牌子。${name}:玩家ID; $time{yyyy.MM.dd HH:mm}:时间可自定义表达式", 10);
   }

   @Override
   public void onDeactivate() {
      this.pendingPackets.clear();
   }

   @EventHandler
   private void onOpenScreen(OpenScreenEvent openScreenEvent) {
      if (this.autoSubmit.get()) {
         if (openScreenEvent.screen instanceof AbstractSignEditScreen var2) {
            SignBlockEntity var9 = ((AbstractSignEditScreenAccessor)var2).meteor$getSign();
            if (this.onlyEmpty.get()) {
               SignText var4 = var9.getFrontText();

               for (Text var8 : var4.getMessages(false)) {
                  if (StringUtils.isNotBlank(var8.getString())) {
                     return;
                  }
               }
            }

            this.pendingPackets
               .add(
                  new UpdateSignC2SPacket(
                     var9.getPos(),
                     true,
                     this.format(this.line1.get()),
                     this.format(this.line2.get()),
                     this.format(this.line3.get()),
                     this.format(this.line4.get())
                  )
               );
            openScreenEvent.cancel();
         }
      }
   }

   @EventHandler
   private void onTick(Post var1) {
      if (this.mc.player != null && !this.pendingPackets.isEmpty()) {
         if (this.checkAndDecrement()) {
            this.mc.player.networkHandler.sendPacket((Packet)this.pendingPackets.poll());
            this.setDelay();
         }
      }
   }

   @EventHandler
   private void onSendPacket(Send var1) {
      if (this.syncSettings.get()) {
         if (var1.packet instanceof UpdateSignC2SPacket var2) {
            log.info("UpdateSignC2SPacket : {}", var2);
            if (var2.isFront()) {
               String[] var4 = var2.getText();
               this.updateLine(this.line1, var4, 0);
               this.updateLine(this.line2, var4, 1);
               this.updateLine(this.line3, var4, 2);
               this.updateLine(this.line4, var4, 3);
            }
         }
      }
   }

   private void updateLine(Setting<String> lineSetting, String[] lineArr, int index) {
      String var4 = (String)lineSetting.get();
      String var5 = lineArr[index];
      if (!var4.contains("${name}") && (!var4.startsWith("$time{") || !var4.endsWith("}"))) {
         lineSetting.set(var5);
      }
   }

   @EventHandler
   private void onHeOpenScreenEvent(HeOpenScreenEvent event) {
      if (!this.autoSubmit.get()) {
         log.info("onHeOpenScreenEvent : {}", event.screen);
         if (event.screen instanceof AbstractSignEditScreen var2) {
            this.handleOpenScreen(event, var2);
         }
      }
   }

   private void handleOpenScreen(HeOpenScreenEvent event, AbstractSignEditScreen screen) {
      SignBlockEntity var3 = ((AbstractSignEditScreenAccessor)screen).meteor$getSign();
      boolean var4 = true;
      SignText var5 = var3.getFrontText();
      Text[] var6 = var5.getMessages(false);

      for (Text var10 : var6) {
         String var11 = var10.getString();
         if (StringUtils.isNotBlank(var11)) {
            var4 = false;
         }
      }

      if (!this.onlyEmpty.get() || var4) {
         Text[] var12 = new Text[]{
            this.formatText(this.line1.get()), this.formatText(this.line2.get()), this.formatText(this.line3.get()), this.formatText(this.line4.get())
         };
         SignText var13 = new SignText(var12, var12, DyeColor.BLACK, false);
         event.setSignText(var13);
      }
   }

   private MutableText formatText(String text) {
      return Text.literal(this.format(text));
   }

   private String format(String text) {
      if (text.startsWith("$time{") && text.endsWith("}")) {
         String var2 = text.substring("${name}".length(), text.length() - 1);

         try {
            DateTimeFormatter var3 = DateTimeFormatter.ofPattern(var2);
            return var3.format(LocalDateTime.now());
         } catch (Exception var4) {
            this.warning("时间表达式错误");
            return DATE_TIME_FORMATTER.format(LocalDateTime.now());
         }
      } else {
         return text.replace("${name}", this.mc.player.getName().getString());
      }
   }
}
