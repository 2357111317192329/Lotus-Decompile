package com.xiaohe66.mc.meteor.lotus;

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
import net.minecraft.block.entity.SignBlockEntity;
import net.minecraft.block.entity.SignText;
import net.minecraft.client.gui.screen.ingame.AbstractSignEditScreen;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.c2s.play.UpdateSignC2SPacket;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.util.DyeColor;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class AutoSignPlus extends BaseModule {
   private static final Logger LOGGER = LoggerFactory.getLogger(AutoSignPlus.class);
   private static final String PLAYER_NAME_PLACEHOLDER = "${name}";
   private static final String TIME_PLACEHOLDER_PREFIX = "$time{";
   private static final String PLACEHOLDER_SUFFIX = "}";
   private static final DateTimeFormatter dateTimeFormatter = DateTimeFormatter.ofPattern("yyyy.MM.dd HH:mm");
   private final Setting<String> firstLine = this.defaultSettingGroup.add(((Builder)((Builder)new Builder().name("第1行")).defaultValue("${name}")).build());
   private final Setting<String> secondLine = this.defaultSettingGroup.add(((Builder)((Builder)new Builder().name("第2行")).defaultValue("was here,到此一游")).build());
   private final Setting<String> thirdLine = this.defaultSettingGroup.add(((Builder)((Builder)new Builder().name("第3行")).defaultValue("lotus by xiaohe66")).build());
   private final Setting<String> fourthLine = this.defaultSettingGroup.add(((Builder)((Builder)new Builder().name("第4行")).defaultValue("$time{yyyy.MM.dd HH:mm}")).build());
   private final Setting<Boolean> onlyBlankSigns = this.defaultSettingGroup
      .add(
         ((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)new meteordevelopment.meteorclient.settings.BoolSetting.Builder()
                  .name("只填写空白牌子"))
               .defaultValue(true))
            .build()
      );
   private final Setting<Boolean> autoSubmit = this.defaultSettingGroup
      .add(
         ((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)new meteordevelopment.meteorclient.settings.BoolSetting.Builder()
                     .name("自动提交"))
                  .description("自动提交告示牌文本，不需要手动点击确定"))
               .defaultValue(true))
            .build()
      );
   private final Setting<Boolean> syncSettings = this.defaultSettingGroup
      .add(
         ((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)new meteordevelopment.meteorclient.settings.BoolSetting.Builder()
                     .name("同步设置"))
                  .description("手动编辑告示牌时，同步更新行文本设置"))
               .defaultValue(false))
            .build()
      );
   private final Queue<UpdateSignC2SPacket> updateSignC2SPacketSet = new ArrayDeque<>();

   public AutoSignPlus() {
      super("L自动签名", "自动写牌子。${name}:玩家ID; $time{yyyy.MM.dd HH:mm}:时间可自定义表达式", 10);
   }

   public void onDeactivate() {
      this.updateSignC2SPacketSet.clear();
   }

   @EventHandler
   private void onOpenScreen(OpenScreenEvent event) {
      if ((Boolean)this.autoSubmit.get()) {
         if (event.screen instanceof AbstractSignEditScreen abstractSignEditScreen) {
            SignBlockEntity signBlockEntity = ((AbstractSignEditScreenAccessor)abstractSignEditScreen).meteor$getSign();
            if ((Boolean)this.onlyBlankSigns.get()) {
               SignText signText = signBlockEntity.getFrontText();

               for (Text text : signText.getMessages(false)) {
                  if (StringUtils.isNotBlank(text.getString())) {
                     return;
                  }
               }
            }

            this.updateSignC2SPacketSet
               .add(
                  new UpdateSignC2SPacket(
                     signBlockEntity.getPos(),
                     true,
                     this.b((String)this.firstLine.get()),
                     this.b((String)this.secondLine.get()),
                     this.b((String)this.thirdLine.get()),
                     this.b((String)this.fourthLine.get())
                  )
               );
            event.cancel();
         }
      }
   }

   @EventHandler
   private void onTick(Post event) {
      if (this.mc.player != null && !this.updateSignC2SPacketSet.isEmpty()) {
         if (this.d()) {
            this.mc.player.networkHandler.sendPacket((Packet)this.updateSignC2SPacketSet.poll());
            this.l();
         }
      }
   }

   @EventHandler
   private void onSendPacket(Send send) {
      if ((Boolean)this.syncSettings.get()) {
         if (send.packet instanceof UpdateSignC2SPacket updateSignC2SPacket) {
            LOGGER.info("UpdateSignC2SPacket : {}", updateSignC2SPacket);
            if (updateSignC2SPacket.isFront()) {
               String[] texts = updateSignC2SPacket.getText();
               this.a(this.firstLine, texts, 0);
               this.a(this.secondLine, texts, 1);
               this.a(this.thirdLine, texts, 2);
               this.a(this.fourthLine, texts, 3);
            }
         }
      }
   }

   private void a(Setting<String> setting, String[] texts, int number) {
      String text = (String)setting.get();
      String text2 = texts[number];
      if (!text.contains("${name}") && (!text.startsWith("$time{") || !text.endsWith("}"))) {
         setting.set(text2);
      }
   }

   @EventHandler
   private void onHeOpenScreenEvent(HeOpenScreenEvent event) {
      if (!(Boolean)this.autoSubmit.get()) {
         LOGGER.info("onHeOpenScreenEvent : {}", event.screen);
         if (event.screen instanceof AbstractSignEditScreen abstractSignEditScreen) {
            this.a(event, abstractSignEditScreen);
         }
      }
   }

   private void a(HeOpenScreenEvent event, AbstractSignEditScreen abstractSignEditScreen) {
      SignBlockEntity signBlockEntity = ((AbstractSignEditScreenAccessor)abstractSignEditScreen).meteor$getSign();
      boolean condition = true;
      SignText signText = signBlockEntity.getFrontText();
      Text[] texts = signText.getMessages(false);

      for (Text text : texts) {
         String text2 = text.getString();
         if (StringUtils.isNotBlank(text2)) {
            condition = false;
         }
      }

      if (!(Boolean)this.onlyBlankSigns.get() || condition) {
         Text[] texts2 = new Text[]{this.a((String)this.firstLine.get()), this.a((String)this.secondLine.get()), this.a((String)this.thirdLine.get()), this.a((String)this.fourthLine.get())};
         SignText signText2 = new SignText(texts2, texts2, DyeColor.BLACK, false);
         event.a(signText2);
      }
   }

   private MutableText a(String text) {
      return Text.literal(this.b(text));
   }

   private String b(String text) {
      if (text.startsWith("$time{") && text.endsWith("}")) {
         String text2 = text.substring("${name}".length(), text.length() - 1);

         try {
            DateTimeFormatter dateTimeFormatter2 = DateTimeFormatter.ofPattern(text2);
            return dateTimeFormatter2.format(LocalDateTime.now());
         } catch (Exception exception) {
            this.warning("时间表达式错误", new Object[0]);
            return dateTimeFormatter.format(LocalDateTime.now());
         }
      } else {
         return text.replace("${name}", this.mc.player.getName().getString());
      }
   }
}
