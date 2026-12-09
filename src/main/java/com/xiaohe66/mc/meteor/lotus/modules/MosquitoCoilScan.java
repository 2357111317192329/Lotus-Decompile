package com.xiaohe66.mc.meteor.lotus.modules;

import com.xiaohe66.mc.meteor.lotus.modules.spiral.MosquitoCoilData;
import com.xiaohe66.mc.meteor.lotus.modules.spiral.MosquitoCoilStateManager;
import com.xiaohe66.mc.meteor.lotus.modules.spiral.Pitch40Controller;
import com.xiaohe66.mc.meteor.lotus.modules.spiral.SpiralNavigator;
import com.xiaohe66.mc.meteor.lotus.modules.step.Steps;
import com.xiaohe66.mc.meteor.lotus.util.LotusUtils;
import com.xiaohe66.mc.meteor.lotus.util.TaskUtils;

import java.util.concurrent.TimeUnit;
import meteordevelopment.meteorclient.events.render.Render3DEvent;
import meteordevelopment.meteorclient.settings.BlockPosSetting;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.DoubleSetting;
import meteordevelopment.meteorclient.settings.IntSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.utils.player.InvUtils;
import meteordevelopment.meteorclient.utils.render.color.Color;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;

public class MosquitoCoilScan extends StepModule {
    private static final int UNUSED_CONSTANT = 2;

    public final Setting<BlockPos> center = sgGeneral.add(new BlockPosSetting.Builder()
            .name("中心坐标")
            .description("螺旋线中心点，仅使用 X 和 Z 坐标，Y 坐标无效")
            .defaultValue(new BlockPos(0, 0, 0))
            .build());
    public final Setting<Integer> spiralSpacing = sgGeneral.add(new IntSetting.Builder()
            .name("螺距")
            .description("每完整旋转一圈半径增加的量（区块）")
            .defaultValue(64)
            .min(10)
            .sliderMax(640)
            .build());
    public final Setting<Integer> heightRange = sgGeneral.add(new IntSetting.Builder()
            .name("高度范围")
            .description("飞行高度范围（上限 - 范围 = 下限）")
            .defaultValue(40)
            .min(40)
            .sliderMax(80)
            .build());
    public final Setting<Integer> minHeight = sgGeneral.add(new IntSetting.Builder()
            .name("高度下限")
            .description("允许下降的最低高度，低于此时会用烟花恢复高度")
            .defaultValue(320)
            .min(1)
            .sliderMax(1024)
            .build());
    public final Setting<Boolean> clockwise = sgGeneral.add(new BoolSetting.Builder()
            .name("顺时针")
            .description("true=顺时针，false=逆时针")
            .defaultValue(true)
            .build());
    public final Setting<Boolean> autoReplaceElytra = sgGeneral.add(new BoolSetting.Builder()
            .name("自动更换鞘翅")
            .description("鞘翅耐久过低时自动从背包更换")
            .defaultValue(true)
            .build());
    public final Setting<Boolean> autoFly = sgGeneral.add(new BoolSetting.Builder()
            .name("自动飞行")
            .description("开启后才会执行 Pitch40 自动飞行控制")
            .defaultValue(true)
            .build());
    public final Setting<Integer> maxRenderLength = sgGeneral.add(new IntSetting.Builder()
            .name("最大渲染长度")
            .description("螺旋线最多渲染多少长度（块），0=无限制。超出后只保留当前位置附近")
            .defaultValue(2048)
            .min(512)
            .sliderMax(4096)
            .build());
    private final SettingGroup sgControl = this.settings.createGroup("控制");
    public final Setting<Double> turnSensitivity = sgControl.add(new DoubleSetting.Builder()
            .name("转向灵敏度")
            .description("每 tick 最大转向角度，值越大转弯越灵敏（°/tick）")
            .defaultValue(10.0)
            .min(0.0)
            .sliderMax(180.0)
            .build());
    public final Setting<Double> lookaheadDistance = sgControl.add(new DoubleSetting.Builder()
            .name("前瞻距离")
            .description("飞行路径跟踪的提前距离（块），值越大飞行越平滑")
            .defaultValue(6.0)
            .min(1.0)
            .sliderMax(32.0)
            .build());

    private final SpiralNavigator navigator;
    private final Pitch40Controller pitchController;
    private MosquitoCoilData scanData;
    private boolean started;
    private long lastElytraReplaceTime;
    private long lastGlidePacketTime;
    private long lastSaveTime = 0L;

    public MosquitoCoilScan() {
        super("H螺旋扫图", "以阿基米德螺旋线方式自动使用Pitch40鞘翅飞行扫描地图。核心算法源于<Wandelion>的 MilkyAddon 中的 SpiralFlight。哞~");
        this.navigator = new SpiralNavigator(this);
        this.pitchController = new Pitch40Controller(this);
        this.addStep(Steps.NEXT, this::onMovement);
        this.addStep(Steps.FLY, this::onFly);
    }

    @Override
    public void onActivate() {
        if (this.isReady()) {
            LotusUtils.enableFreeLook();
            this.delayStart();
        }
    }

    @Override
    public void onDeactivate() {
        super.onDeactivate();
        this.setForwardKey(false);
        LotusUtils.disableFreeLook();
        this.saveData();
    }

    /**
     * 伺服器加入時呼叫：載入上次中斷的掃圖進度，並允許延遲啟動後真正開始飛行。
     */
    public void resumeSession() {
        this.loadSavedData();
        this.started = true;
    }

    /**
     * 伺服器離線時呼叫：標記本次掃圖已停止，並在模組仍啟用時寫回進度。
     * 注意：不負責重置 {@code step} / 取消延遲任務，那些由 {@link StepModule#onDeactivate()} 處理。
     */
    public void suspendSession() {
        this.started = false;
        if (this.isActive()) {
            this.saveData();
        }
    }

    @Override
    protected void delayStart() {
        this.stopTask();
        GameType gameMode = this.mc.gameMode.getPlayerMode();
        if (gameMode == GameType.SPECTATOR || gameMode == GameType.ADVENTURE) {
            return;
        }
        this.delayTask = TaskUtils.run(() -> {
            this.delayTask = null;
            if (this.started) {
                this.warning("启动");
                this.step = Steps.NEXT;
            } else {
                this.warning("延迟启动");
                this.delayStart();
            }
        }, 1000L, TimeUnit.MILLISECONDS);
    }

    private void onMovement() {
        if (!this.autoFly.get()) {
            this.warning("已开启无动力模式");
            this.startFlying();
            return;
        }
        ItemStack chestStack = this.mc.player.getItemBySlot(EquipmentSlot.CHEST);
        if (chestStack.getItem() != Items.ELYTRA) {
            return;
        }
        if (this.mc.player.onGround()) {
            this.mc.options.keyJump.setDown(true);
            return;
        }
        this.mc.options.keyJump.setDown(false);
        if (!this.mc.player.isFallFlying()) {
            if (this.mc.player.fallDistance <= 0.0) {
                return;
            }
            long now = System.currentTimeMillis();
            if (now - this.lastGlidePacketTime > 500L) {
                this.lastGlidePacketTime = now;
                this.mc.getConnection().send(new ServerboundPlayerCommandPacket(this.mc.player, ServerboundPlayerCommandPacket.Action.START_FALL_FLYING));
            }
            return;
        }
        this.mc.player.setXRot(-80.0F);
        if (this.mc.player.getDeltaMovement().y < 1.0) {
            if (this.mc.player.getY() < this.minHeight.get() + this.heightRange.get()) {
                this.pitchController.launchFirework();
                return;
            }
            this.lastSaveTime = System.currentTimeMillis();
            if (this.mc.player.isFallFlying()) {
                this.startFlying();
                this.warning("起飞完毕");
            }
        }
    }

    private void startFlying() {
        this.navigator.reset(this.center.get().getX(), this.center.get().getZ(), this.spiralSpacing.get() * 16, this.clockwise.get());
        if (this.scanData != null) {
            BlockPos centerPos = this.center.get();
            if (this.scanData.centerX == centerPos.getX() && this.scanData.centerZ == centerPos.getZ()) {
                double angle = this.navigator.getAngle(this.mc.player.getX(), this.mc.player.getZ());
                this.navigator.setCurrentAngle(angle);
                this.warning("恢复上次扫图进度（θ=%.2f，上次进度 θ=%.2f）", angle, this.scanData.angle);
            }
        }
        this.pitchController.start();
        this.step = Steps.FLY;
    }

    private void onFly() {
        if (this.autoFly.get()) {
            if (!this.mc.player.isFallFlying()) {
                this.step = Steps.NEXT;
                return;
            }
            this.pitchController.tick();
            this.setForwardKey(true);
            this.isElytraUsable();
        }
        this.navigator.update();
        this.autoSave();
    }

    private void loadSavedData() {
        String serverId = LotusUtils.getServerId();
        String worldId = LotusUtils.getWorldId();
        MosquitoCoilData data = MosquitoCoilStateManager.load(serverId, worldId);
        if (data != null) {
            this.center.set(new BlockPos(data.centerX, 0, data.centerZ));
        }
        this.scanData = data;
    }

    private boolean isElytraUsable() {
        ItemStack chestStack = this.mc.player.getItemBySlot(EquipmentSlot.CHEST);
        boolean needReplace = chestStack.getItem() != Items.ELYTRA || chestStack.getMaxDamage() - chestStack.getDamageValue() <= 2;
        long now = System.currentTimeMillis();
        if (needReplace && now - this.lastElytraReplaceTime > 1000L) {
            ItemStack replacement = this.findPlayerStack(value -> value.getItem() == Items.ELYTRA && value.getMaxDamage() - value.getDamageValue() > 2);
            if (replacement.isEmpty()) {
                this.warning("背包中的鞘翅耐久用光了！");
            } else if (this.autoReplaceElytra.get()) {
                InvUtils.move().from(this.getCurPlayerSlot()).toArmor(2);
                this.lastElytraReplaceTime = now;
                return false;
            }
        }
        return true;
    }

    private void autoSave() {
        long now = System.currentTimeMillis();
        if (now - this.lastSaveTime >= 300000L) {
            this.saveData();
            this.lastSaveTime = now;
        }
    }

    private void saveData() {
        String serverId = LotusUtils.getServerId();
        String worldId = LotusUtils.getWorldId();
        if (this.scanData == null) {
            this.scanData = new MosquitoCoilData();
        }
        this.scanData.centerX = this.center.get().getX();
        this.scanData.centerZ = this.center.get().getZ();
        this.scanData.angle = this.navigator.getCurrentAngle();
        this.scanData.savedAt = System.currentTimeMillis();
        this.scanData.dimensionId = worldId;
        MosquitoCoilStateManager.save(serverId, worldId, this.scanData);
    }

    private void setForwardKey(boolean pressed) {
        if (this.mc.options != null && this.mc.options.keyUp != null) {
            this.mc.options.keyUp.setDown(pressed);
        }
    }

    private double getAngleAtDistance(double startAngle, int direction, double maxDistance, double circumference, double centerX, double centerZ, boolean clockwise) {
        if (maxDistance <= 0.0) {
            return startAngle;
        }
        double angleStep = 0.05;
        double angle = startAngle;
        double traveled = 0.0;
        double[] previousPoint = SpiralNavigator.spiralPoint(startAngle, circumference, centerX, centerZ, clockwise);
        while (traveled < maxDistance) {
            angle += direction * angleStep;
            if (clockwise && angle < 0.0) {
                return 0.0;
            }
            if (!clockwise && angle > 0.0) {
                return 0.0;
            }
            double[] currentPoint = SpiralNavigator.spiralPoint(angle, circumference, centerX, centerZ, clockwise);
            double dx = currentPoint[0] - previousPoint[0];
            double dz = currentPoint[1] - previousPoint[1];
            traveled += Math.sqrt(dx * dx + dz * dz);
            previousPoint = currentPoint;
        }
        return angle;
    }

    @EventHandler
    private void onRender3D(Render3DEvent event) {
        if (!this.isReady()) {
            return;
        }
        double circumference = this.spiralSpacing.get() * 16 / (Math.PI * 2);
        boolean clockwise = this.clockwise.get();
        double centerX = this.navigator.getCenterX();
        double centerZ = this.navigator.getCenterZ();
        double renderY = this.pitchController.getHeightLimit() - this.heightRange.get() / 2.0;
        double currentAngle = this.navigator.getCurrentAngle();
        double angleStep = 0.05;
        double stepDirection = clockwise ? angleStep : -angleStep;
        double startAngle;
        double endAngle;
        if (this.maxRenderLength.get() > 0) {
            double maxLength = this.maxRenderLength.get();
            double startDistance = maxLength * 0.25;
            double endDistance = maxLength * 0.75;
            int startDirection = clockwise ? -1 : 1;
            startAngle = this.getAngleAtDistance(currentAngle, startDirection, startDistance, circumference, centerX, centerZ, clockwise);
            startAngle = clockwise ? Math.max(0.0, startAngle) : Math.min(0.0, startAngle);
            int endDirection = clockwise ? 1 : -1;
            endAngle = this.getAngleAtDistance(currentAngle, endDirection, endDistance, circumference, centerX, centerZ, clockwise);
        } else {
            endAngle = currentAngle + (clockwise ? Math.PI * 4 : -Math.PI * 4);
            startAngle = 0.0;
        }
        double[] startPoint = SpiralNavigator.spiralPoint(startAngle, circumference, centerX, centerZ, clockwise);
        double previousX = startPoint[0];
        double previousZ = startPoint[1];
        for (double angle = startAngle + stepDirection; clockwise ? angle <= endAngle : angle >= endAngle; angle += stepDirection) {
            double[] point = SpiralNavigator.spiralPoint(angle, circumference, centerX, centerZ, clockwise);
            double x = point[0];
            double z = point[1];
            boolean passed = clockwise ? angle <= currentAngle : angle >= currentAngle;
            Color color = passed ? new Color(0, 255, 0, 180) : new Color(255, 255, 255, 180);
            event.renderer.line(previousX, renderY, previousZ, x, renderY, z, color);
            previousX = x;
            previousZ = z;
        }
    }
}
