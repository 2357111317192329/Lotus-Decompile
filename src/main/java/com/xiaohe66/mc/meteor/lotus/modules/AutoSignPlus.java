package com.xiaohe66.mc.meteor.lotus.modules;

import com.xiaohe66.mc.meteor.lotus.event.HeOpenScreenEvent;
import meteordevelopment.meteorclient.events.game.OpenScreenEvent;
import meteordevelopment.meteorclient.events.packets.PacketEvent;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.mixin.AbstractSignEditScreenAccessor;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.StringSetting;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.block.entity.SignBlockEntity;
import net.minecraft.block.entity.SignText;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.AbstractSignEditScreen;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.c2s.play.UpdateSignC2SPacket;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.util.DyeColor;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayDeque;
import java.util.Queue;

public class AutoSignPlus extends BaseModule {
    private static final Logger LOGGER = LoggerFactory.getLogger(AutoSignPlus.class);
    private static final String PLAYER_NAME_PLACEHOLDER = "${name}";
    private static final String TIME_PLACEHOLDER_PREFIX = "$time{";
    private static final String PLACEHOLDER_SUFFIX = "}";
    private static final DateTimeFormatter DATE_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy.MM.dd HH:mm");
    private final Setting<String> line1 = sgGeneral.add(new StringSetting.Builder().name("第1行").defaultValue("${name}").build());
    private final Setting<String> line2 = sgGeneral.add(new StringSetting.Builder().name("第2行").defaultValue("was here,到此一游").build());
    private final Setting<String> line3 = sgGeneral.add(new StringSetting.Builder().name("第3行").defaultValue("lotus by xiaohe66").build());
    private final Setting<String> line4 = sgGeneral.add(new StringSetting.Builder().name("第4行").defaultValue("$time{yyyy.MM.dd HH:mm}").build());
    private final Setting<Boolean> onlyEmpty = sgGeneral.add(new BoolSetting.Builder().name("只填写空白牌子").defaultValue(true).build());
    private final Setting<Boolean> autoSubmit = sgGeneral.add(new BoolSetting.Builder().name("自动提交").description("自动提交告示牌文本，不需要手动点击确定").defaultValue(true).build());
    private final Setting<Boolean> syncSettings = sgGeneral.add(new BoolSetting.Builder().name("同步设置").description("手动编辑告示牌时，同步更新行文本设置").defaultValue(false).build());
    private final Queue<UpdateSignC2SPacket> pendingPackets = new ArrayDeque<>();

    public AutoSignPlus() {
        super("L自动签名", "自动写牌子。${name}:玩家ID; $time{yyyy.MM.dd HH:mm}:时间可自定义表达式", 10);
    }

    @Override
    public void onDeactivate() {
        this.pendingPackets.clear();
    }

    @EventHandler
    private void onOpenScreen(OpenScreenEvent event) {
        if (!this.autoSubmit.get()) {
            return;
        }
        if (!(event.screen instanceof AbstractSignEditScreen signEditScreen)) {
            return;
        }
        SignBlockEntity sign = ((AbstractSignEditScreenAccessor) signEditScreen).meteor$getSign();
        if (this.onlyEmpty.get()) {
            SignText frontText = sign.getFrontText();
            for (Text text : frontText.getMessages(false)) {
                if (StringUtils.isNotBlank(text.getString())) {
                    return;
                }
            }
        }
        this.pendingPackets.add(new UpdateSignC2SPacket(sign.getPos(), true, this.format(this.line1.get()), this.format(this.line2.get()), this.format(this.line3.get()), this.format(this.line4.get())));
        event.cancel();
    }

    @EventHandler
    private void onTick(TickEvent.Post event) {
        if (this.mc.player != null && !this.pendingPackets.isEmpty()) {
            if (this.checkAndDecrement()) {
                this.mc.player.networkHandler.sendPacket(this.pendingPackets.poll());
                this.setDelay();
            }
        }
    }

    @EventHandler
    private void onSendPacket(PacketEvent.Send event) {
        if (!this.syncSettings.get()) {
            return;
        }
        if (event.packet instanceof UpdateSignC2SPacket updatePacket) {
            LOGGER.info("UpdateSignC2SPacket : {}", updatePacket);
            if (updatePacket.isFront()) {
                String[] lineTexts = updatePacket.getText();
                this.updateLine(this.line1, lineTexts, 0);
                this.updateLine(this.line2, lineTexts, 1);
                this.updateLine(this.line3, lineTexts, 2);
                this.updateLine(this.line4, lineTexts, 3);
            }
        }
    }

    private void updateLine(Setting<String> lineSetting, String[] lineTexts, int index) {
        String lineText = lineSetting.get();
        String newText = lineTexts[index];
        if (!lineText.contains(PLAYER_NAME_PLACEHOLDER) && (!lineText.startsWith(TIME_PLACEHOLDER_PREFIX) || !lineText.endsWith(PLACEHOLDER_SUFFIX))) {
            lineSetting.set(newText);
        }
    }

    @EventHandler
    private void onHeOpenScreenEvent(HeOpenScreenEvent event) {
        if (!this.autoSubmit.get()) {
            LOGGER.info("onHeOpenScreenEvent : {}", event.screen);
            if (event.screen instanceof AbstractSignEditScreen signEditScreen) {
                this.handleOpenScreen(event, signEditScreen);
            }
        }
    }

    private void handleOpenScreen(HeOpenScreenEvent event, AbstractSignEditScreen signEditScreen) {
        SignBlockEntity sign = ((AbstractSignEditScreenAccessor) signEditScreen).meteor$getSign();
        boolean allBlank = true;
        SignText frontText = sign.getFrontText();
        Text[] messages = frontText.getMessages(false);
        for (Text text : messages) {
            if (StringUtils.isNotBlank(text.getString())) {
                allBlank = false;
            }
        }
        if (!this.onlyEmpty.get() || allBlank) {
            Text[] lines = new Text[]{this.formatText(this.line1.get()), this.formatText(this.line2.get()), this.formatText(this.line3.get()), this.formatText(this.line4.get())};
            SignText signText = new SignText(lines, lines, DyeColor.BLACK, false);
            event.setSignText(signText);
        }
    }

    private MutableText formatText(String text) {
        return Text.literal(this.format(text));
    }

    private String format(String text) {
        if (text.startsWith(TIME_PLACEHOLDER_PREFIX) && text.endsWith(PLACEHOLDER_SUFFIX)) {
            String pattern = text.substring(PLAYER_NAME_PLACEHOLDER.length(), text.length() - 1);
            try {
                DateTimeFormatter formatter = DateTimeFormatter.ofPattern(pattern);
                return formatter.format(LocalDateTime.now());
            } catch (Exception exception) {
                this.warning("时间表达式错误");
                return DATE_TIME_FORMATTER.format(LocalDateTime.now());
            }
        }
        return text.replace(PLAYER_NAME_PLACEHOLDER, this.mc.player.getName().getString());
    }
}
