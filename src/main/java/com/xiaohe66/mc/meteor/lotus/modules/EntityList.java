package com.xiaohe66.mc.meteor.lotus.modules;

import com.xiaohe66.mc.meteor.lotus.bo.ItemWarp;
import com.xiaohe66.mc.meteor.lotus.bo.PlayerWarp;
import com.xiaohe66.mc.meteor.lotus.modules.entitylist.DisplaySide;
import com.xiaohe66.mc.meteor.lotus.util.Const;
import com.xiaohe66.mc.meteor.lotus.util.HeItemUtils;
import com.xiaohe66.mc.meteor.lotus.util.HePosUtils;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import meteordevelopment.meteorclient.events.render.Render2DEvent;
import meteordevelopment.meteorclient.events.render.Render3DEvent;
import meteordevelopment.meteorclient.renderer.ShapeMode;
import meteordevelopment.meteorclient.renderer.text.TextRenderer;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.ColorSetting;
import meteordevelopment.meteorclient.settings.DoubleSetting;
import meteordevelopment.meteorclient.settings.EntityTypeListSetting;
import meteordevelopment.meteorclient.settings.EnumSetting;
import meteordevelopment.meteorclient.settings.IntSetting;
import meteordevelopment.meteorclient.settings.ItemListSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.systems.config.Config;
import meteordevelopment.meteorclient.systems.friends.Friends;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.Utils;
import meteordevelopment.meteorclient.utils.misc.Names;
import meteordevelopment.meteorclient.utils.render.MeteorToast;
import meteordevelopment.meteorclient.utils.render.RenderUtils;
import meteordevelopment.meteorclient.utils.render.color.Color;
import meteordevelopment.meteorclient.utils.render.color.SettingColor;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.RegistryKey;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

public class EntityList extends Module {
    private final SettingGroup sgGeneral = this.settings.getDefaultGroup();
    public final Setting<Set<EntityType<?>>> entitys = this.sgGeneral.add(new EntityTypeListSetting.Builder()
        .name("主世界实体")
        .description("仅在主世界显示的实体")
        .defaultValue(new EntityType[]{EntityType.PLAYER, EntityType.EXPERIENCE_ORB, EntityType.ZOMBIFIED_PIGLIN})
        .build());
    public final Setting<Set<EntityType<?>>> netherEntitys = this.sgGeneral.add(new EntityTypeListSetting.Builder()
        .name("下界实体")
        .description("仅在下界显示的实体")
        .defaultValue(new EntityType[]{EntityType.PLAYER, EntityType.EXPERIENCE_ORB, EntityType.COW, EntityType.SHEEP, EntityType.PIG, EntityType.HORSE, EntityType.ZOMBIE, EntityType.CREEPER, EntityType.BOGGED, EntityType.HUSK, EntityType.SLIME, EntityType.VILLAGER, EntityType.SPIDER, EntityType.CAVE_SPIDER, EntityType.DROWNED, EntityType.ZOMBIE_VILLAGER})
        .build());
    public final Setting<Set<EntityType<?>>> endEntitys = this.sgGeneral.add(new EntityTypeListSetting.Builder()
        .name("末地实体")
        .description("仅在末地显示的实体")
        .defaultValue(new EntityType[]{EntityType.PLAYER, EntityType.EXPERIENCE_ORB, EntityType.VILLAGER})
        .build());
    public final Setting<SettingColor> entitysColor = this.sgGeneral.add(new ColorSetting.Builder()
        .name("实体颜色")
        .defaultValue(Color.MAGENTA)
        .build());
    public final Setting<SettingColor> netheritePlayerColor = this.sgGeneral.add(new ColorSetting.Builder()
        .name("合金玩家颜色")
        .defaultValue(Color.MAGENTA)
        .build());
    public final Setting<SettingColor> diamondPlayerColor = this.sgGeneral.add(new ColorSetting.Builder()
        .name("钻石玩家颜色")
        .defaultValue(new Color(0, 255, 255))
        .build());
    public final Setting<SettingColor> otherPlayerColor = this.sgGeneral.add(new ColorSetting.Builder()
        .name("其他玩家颜色")
        .defaultValue(Color.ORANGE)
        .build());
    public final Setting<Integer> playerLimit = this.sgGeneral.add(new IntSetting.Builder()
        .name("玩家数量限制")
        .min(1)
        .sliderMax(64)
        .defaultValue(10)
        .build());
    private final SettingGroup itemGroup = this.settings.createGroup("物品");
    public final Setting<List<Item>> items1 = this.itemGroup.add(new ItemListSetting.Builder()
        .name("重点关注物品")
        .defaultValue(new Item[]{Items.ELYTRA, Items.SHULKER_BOX, Items.WHITE_SHULKER_BOX, Items.ORANGE_SHULKER_BOX, Items.MAGENTA_SHULKER_BOX, Items.LIGHT_BLUE_SHULKER_BOX, Items.YELLOW_SHULKER_BOX, Items.LIME_SHULKER_BOX, Items.PINK_SHULKER_BOX, Items.GRAY_SHULKER_BOX, Items.LIGHT_GRAY_SHULKER_BOX, Items.CYAN_SHULKER_BOX, Items.PURPLE_SHULKER_BOX, Items.BLUE_SHULKER_BOX, Items.BROWN_SHULKER_BOX, Items.GREEN_SHULKER_BOX, Items.RED_SHULKER_BOX, Items.BLACK_SHULKER_BOX, Items.BUNDLE, Items.WHITE_BUNDLE, Items.ORANGE_BUNDLE, Items.MAGENTA_BUNDLE, Items.LIGHT_BLUE_BUNDLE, Items.YELLOW_BUNDLE, Items.LIME_BUNDLE, Items.PINK_BUNDLE, Items.GRAY_BUNDLE, Items.LIGHT_GRAY_BUNDLE, Items.CYAN_BUNDLE, Items.PURPLE_BUNDLE, Items.BLUE_BUNDLE, Items.BROWN_BUNDLE, Items.GREEN_BUNDLE, Items.RED_BUNDLE, Items.BLACK_BUNDLE, Items.ANCIENT_DEBRIS, Items.NETHERITE_SCRAP, Items.NETHERITE_INGOT, Items.NETHERITE_BLOCK, Items.NETHERITE_SWORD, Items.NETHERITE_AXE, Items.NETHERITE_HOE, Items.NETHERITE_PICKAXE, Items.NETHERITE_SHOVEL, Items.NETHERITE_HELMET, Items.NETHERITE_CHESTPLATE, Items.NETHERITE_LEGGINGS, Items.NETHERITE_BOOTS, Items.NETHERITE_SPEAR, Items.END_CRYSTAL, Items.ENCHANTED_GOLDEN_APPLE, Items.MACE, Items.HEAVY_CORE, Items.CREEPER_HEAD, Items.ZOMBIE_HEAD, Items.SKELETON_SKULL, Items.WITHER_SKELETON_SKULL, Items.PLAYER_HEAD, Items.PIGLIN_HEAD, Items.DRAGON_HEAD})
        .onChanged(this::setItems1)
        .build());
    public final Setting<SettingColor> items1Color = this.itemGroup.add(new ColorSetting.Builder()
        .name("重点关注物品颜色")
        .defaultValue(Color.RED)
        .build());
    public final Setting<Boolean> sendNotifications = this.itemGroup.add(new BoolSetting.Builder()
        .name("重点关注物品通知")
        .defaultValue(true)
        .build());
    public final Setting<Integer> sendNotificationsCheckSeconds = this.itemGroup.add(new IntSetting.Builder()
        .name("通知检测时间")
        .min(1)
        .sliderMax(5)
        .defaultValue(2)
        .build());
    public final Setting<Integer> sendNotificationsIntervalSeconds = this.itemGroup.add(new IntSetting.Builder()
        .name("通知间隔时间")
        .min(1)
        .sliderMax(10)
        .defaultValue(5)
        .build());
    public final Setting<List<Item>> items2 = this.itemGroup.add(new ItemListSetting.Builder()
        .name("关注物品")
        .defaultValue(new Item[]{Items.DIAMOND_SWORD, Items.DIAMOND_AXE, Items.DIAMOND_HOE, Items.DIAMOND_PICKAXE, Items.DIAMOND_SHOVEL, Items.DIAMOND_HELMET, Items.DIAMOND_CHESTPLATE, Items.DIAMOND_LEGGINGS, Items.DIAMOND_BOOTS, Items.COAL_ORE, Items.DEEPSLATE_COAL_ORE, Items.IRON_ORE, Items.DEEPSLATE_IRON_ORE, Items.COPPER_ORE, Items.DEEPSLATE_COPPER_ORE, Items.GOLD_ORE, Items.DEEPSLATE_GOLD_ORE, Items.REDSTONE_ORE, Items.DEEPSLATE_REDSTONE_ORE, Items.LAPIS_ORE, Items.DEEPSLATE_LAPIS_ORE, Items.DIAMOND_ORE, Items.DEEPSLATE_DIAMOND_ORE, Items.EMERALD_ORE, Items.DEEPSLATE_EMERALD_ORE, Items.NETHER_QUARTZ_ORE, Items.NETHER_GOLD_ORE, Items.RAW_IRON, Items.RAW_COPPER, Items.RAW_GOLD, Items.COAL, Items.IRON_INGOT, Items.COPPER_INGOT, Items.GOLD_INGOT, Items.REDSTONE, Items.LAPIS_LAZULI, Items.DIAMOND, Items.EMERALD, Items.QUARTZ, Items.AMETHYST_SHARD, Items.COAL_BLOCK, Items.IRON_BLOCK, Items.COPPER_BLOCK, Items.GOLD_BLOCK, Items.REDSTONE_BLOCK, Items.LAPIS_BLOCK, Items.DIAMOND_BLOCK, Items.EMERALD_BLOCK, Items.QUARTZ_BLOCK, Items.AMETHYST_BLOCK, Items.SHULKER_SHELL, Items.ENDER_PEARL, Items.ENDER_CHEST, Items.MUSIC_DISC_13, Items.MUSIC_DISC_CAT, Items.MUSIC_DISC_BLOCKS, Items.MUSIC_DISC_CHIRP, Items.MUSIC_DISC_FAR, Items.MUSIC_DISC_MALL, Items.MUSIC_DISC_MELLOHI, Items.MUSIC_DISC_STAL, Items.MUSIC_DISC_STRAD, Items.MUSIC_DISC_WARD, Items.MUSIC_DISC_11, Items.MUSIC_DISC_WAIT, Items.MUSIC_DISC_OTHERSIDE, Items.MUSIC_DISC_5, Items.MUSIC_DISC_PIGSTEP, Items.MUSIC_DISC_RELIC, Items.ENDER_EYE, Items.END_ROD, Items.SNIFFER_EGG, Items.SEA_LANTERN, Items.VERDANT_FROGLIGHT, Items.OCHRE_FROGLIGHT, Items.PEARLESCENT_FROGLIGHT, Items.SHROOMLIGHT, Items.BEACON, Items.TNT, Items.SLIME_BALL, Items.SLIME_BLOCK, Items.DRAGON_BREATH, Items.GOLDEN_CARROT, Items.GHAST_TEAR, Items.BLAZE_ROD, Items.BREEZE_ROD, Items.NETHER_STAR, Items.GOLDEN_APPLE, Items.PORKCHOP, Items.COOKED_PORKCHOP, Items.BEEF, Items.COOKED_BEEF, Items.WIND_CHARGE, Items.GOAT_HORN, Items.RABBIT_FOOT, Items.OMINOUS_TRIAL_KEY, Items.TRIAL_KEY, Items.NETHERITE_UPGRADE_SMITHING_TEMPLATE, Items.SENTRY_ARMOR_TRIM_SMITHING_TEMPLATE, Items.VEX_ARMOR_TRIM_SMITHING_TEMPLATE, Items.WILD_ARMOR_TRIM_SMITHING_TEMPLATE, Items.COAST_ARMOR_TRIM_SMITHING_TEMPLATE, Items.DUNE_ARMOR_TRIM_SMITHING_TEMPLATE, Items.WAYFINDER_ARMOR_TRIM_SMITHING_TEMPLATE, Items.RAISER_ARMOR_TRIM_SMITHING_TEMPLATE, Items.SHAPER_ARMOR_TRIM_SMITHING_TEMPLATE, Items.HOST_ARMOR_TRIM_SMITHING_TEMPLATE, Items.WARD_ARMOR_TRIM_SMITHING_TEMPLATE, Items.SILENCE_ARMOR_TRIM_SMITHING_TEMPLATE, Items.TIDE_ARMOR_TRIM_SMITHING_TEMPLATE, Items.SNOUT_ARMOR_TRIM_SMITHING_TEMPLATE, Items.RIB_ARMOR_TRIM_SMITHING_TEMPLATE, Items.EYE_ARMOR_TRIM_SMITHING_TEMPLATE, Items.SPIRE_ARMOR_TRIM_SMITHING_TEMPLATE, Items.FLOW_ARMOR_TRIM_SMITHING_TEMPLATE, Items.BOLT_ARMOR_TRIM_SMITHING_TEMPLATE, Items.HONEY_BLOCK, Items.TOTEM_OF_UNDYING, Items.OMINOUS_BOTTLE, Items.FIREWORK_ROCKET, Items.PUMPKIN_PIE, Items.CHORUS_FRUIT})
        .onChanged(this::setItems2)
        .build());
    public final Setting<SettingColor> items2Color = this.itemGroup.add(new ColorSetting.Builder()
        .name("关注物品颜色")
        .defaultValue(Color.CYAN)
        .build());
    public final Setting<SettingColor> itemsColor = this.itemGroup.add(new ColorSetting.Builder()
        .name("其他物品颜色")
        .defaultValue(Color.YELLOW)
        .build());
    public final Setting<Integer> otherItemsLimit = this.itemGroup.add(new IntSetting.Builder()
        .name("其他物品数量限制")
        .min(5)
        .sliderMax(30)
        .defaultValue(15)
        .build());
    public final Setting<List<Item>> blackList = this.itemGroup.add(new ItemListSetting.Builder()
        .name("黑名单")
        .onChanged(this::setBlackList)
        .build());
    private final SettingGroup interfaceSettings = this.settings.createGroup("界面");
    private final SettingGroup renderSettings = this.settings.createGroup("渲染");
    public final Setting<Boolean> renderImportantItems = this.renderSettings.add(new BoolSetting.Builder()
        .name("重点关注物品渲染")
        .description("在世界中渲染重点关注物品的包围盒, 类似 ESP")
        .defaultValue(true)
        .build());
    public final Setting<ShapeMode> renderMode = this.renderSettings.add(new EnumSetting.Builder<ShapeMode>()
        .name("渲染模式")
        .description("包围盒的渲染方式")
        .defaultValue(ShapeMode.Both)
        .visible(this.renderImportantItems::get)
        .build());
    public final Setting<Double> fillOpacity = this.renderSettings.add(new DoubleSetting.Builder()
        .name("填充不透明度")
        .description("包围盒填充面的不透明度")
        .defaultValue(0.3)
        .min(0.0)
        .sliderMax(1.0)
        .visible(this.renderImportantItems::get)
        .build());
    public final Setting<Boolean> connectionLine = this.renderSettings.add(new BoolSetting.Builder()
        .name("连接线")
        .description("从屏幕中心绘制一条到重点关注物品的连接线")
        .defaultValue(true)
        .visible(this.renderImportantItems::get)
        .build());
    public final Setting<Integer> xOffset = this.interfaceSettings.add(new IntSetting.Builder()
        .name("X偏移")
        .min(0)
        .sliderMax(2048)
        .defaultValue(20)
        .build());
    public final Setting<Integer> yOffset = this.interfaceSettings.add(new IntSetting.Builder()
        .name("Y偏移")
        .min(0)
        .sliderMax(2048)
        .defaultValue(500)
        .build());
    public final Setting<DisplaySide> displaySide = this.interfaceSettings.add(new EnumSetting.Builder<DisplaySide>()
        .name("位置")
        .description("选择实体列表显示的位置")
        .defaultValue(DisplaySide.Left)
        .build());
    public final Setting<Integer> lineHeight = this.interfaceSettings.add(new IntSetting.Builder()
        .name("行高")
        .min(0)
        .sliderMax(100)
        .defaultValue(20)
        .build());
    public final Setting<Double> scale = this.interfaceSettings.add(new DoubleSetting.Builder()
        .name("字体大小")
        .min(0.0)
        .sliderMax(6.0)
        .defaultValue(1.0)
        .build());
    private final Set<Item> items1Set = new HashSet<>(this.items1.get());
    private final Set<Item> items2Set = new HashSet<>(this.items2.get());
    private final Set<Item> blackListSet = new HashSet<>(this.blackList.get());
    private final List<PlayerWarp> nonFriendPlayers = new ArrayList<>();
    private final List<PlayerWarp> friendPlayers = new ArrayList<>();
    private final Map<Item, ItemWarp> items1Map = new HashMap<>();
    private final Map<Item, ItemWarp> items2Map = new HashMap<>();
    private final Map<Item, ItemWarp> itemsMap = new HashMap<>();
    private final Map<EntityType<?>, Integer> entitysMap = new HashMap<>();
    private final Color lineRenderColor = new Color();
    private final Color fillRenderColor = new Color();
    private boolean renderFlag;
    private long startTime;
    private long prevTime;

    public EntityList() {
        super(Const.CATEGORY, "V实体列表", "显示实体列表, 可以按重要程度分组, 如红色为重点关注");
    }

    public void onActivate() {
        this.renderFlag = true;
    }

    @EventHandler
    private void onRender2D(Render2DEvent event) {
        if (!Utils.isLoading()) {
            if (this.isActive()) {
                if (this.renderFlag) {
                    this.renderFlag = false;
                    this.clearLists();
                    RegistryKey<World> worldKey = this.mc.player.getEntityWorld().getRegistryKey();
                    Set<EntityType<?>> displayEntities;
                    if (worldKey == ServerWorld.NETHER) {
                        displayEntities = this.netherEntitys.get();
                    } else if (worldKey == ServerWorld.OVERWORLD) {
                        displayEntities = this.entitys.get();
                    } else {
                        displayEntities = this.endEntitys.get();
                    }

                    Vec3d cameraPos = HePosUtils.getCameraPos();

                    for (Entity entity : this.mc.world.getEntities()) {
                        if (entity instanceof ItemEntity itemEntity) {
                            this.handleItemEntity(entity, cameraPos, itemEntity);
                        } else {
                            this.handleEntity(entity, cameraPos, displayEntities);
                        }
                    }

                    double yPos = this.yOffset.get();
                    int limit = this.playerLimit.get();
                    yPos = this.drawPlayers(this.nonFriendPlayers, null, yPos, limit);
                    if (this.nonFriendPlayers.size() < limit) {
                        int remaining = limit - this.nonFriendPlayers.size();
                        yPos = this.drawPlayers(this.friendPlayers, Config.get().friendColor.get().copy(), yPos, remaining);
                    }

                    yPos = this.drawItems(this.items1Map, this.items1Color.get(), yPos);
                    yPos = this.drawItems(this.items2Map, this.items2Color.get(), yPos);
                    yPos = this.drawItems(this.itemsMap, this.itemsColor.get(), yPos);
                    this.drawEntities(this.entitysMap, this.entitysColor.get(), yPos);
                    this.checkNotifications();
                    this.renderFlag = true;
                }
            }
        }
    }

    @EventHandler
    private void onRender3D(Render3DEvent event) {
        if (!Utils.isLoading()) {
            if (this.renderImportantItems.get()) {
                SettingColor color = this.items1Color.get();
                this.lineRenderColor.set(color);
                this.fillRenderColor.set(color).a((int)(color.a * this.fillOpacity.get()));

                for (Entity entity : this.mc.world.getEntities()) {
                    if (entity instanceof ItemEntity itemEntity) {
                        Item item = itemEntity.getStack().getItem();
                        if (this.items1Set.contains(item) && !this.blackListSet.contains(item)) {
                            double offsetX = MathHelper.lerp(event.tickDelta, entity.lastRenderX, entity.getX()) - entity.getX();
                            double offsetY = MathHelper.lerp(event.tickDelta, entity.lastRenderY, entity.getY()) - entity.getY();
                            double offsetZ = MathHelper.lerp(event.tickDelta, entity.lastRenderZ, entity.getZ()) - entity.getZ();
                            Box bounds = entity.getBoundingBox();
                            event.renderer.box(
                                offsetX + bounds.minX,
                                offsetY + bounds.minY,
                                offsetZ + bounds.minZ,
                                offsetX + bounds.maxX,
                                offsetY + bounds.maxY,
                                offsetZ + bounds.maxZ,
                                this.fillRenderColor,
                                this.lineRenderColor,
                                this.renderMode.get(),
                                0
                            );
                            if (this.connectionLine.get() && !this.mc.options.hudHidden) {
                                double height = bounds.maxY - bounds.minY;
                                event.renderer.line(
                                    RenderUtils.center.x,
                                    RenderUtils.center.y,
                                    RenderUtils.center.z,
                                    entity.getX() + offsetX,
                                    entity.getY() + offsetY + height / 2.0,
                                    entity.getZ() + offsetZ,
                                    this.lineRenderColor
                                );
                            }
                        }
                    }
                }
            }
        }
    }

    private void handleEntity(Entity entity, Vec3d cameraPos, Set<EntityType<?>> entityTypes) {
        EntityType<?> entityType = entity.getType();
        if (entityTypes.contains(entityType)) {
            if (entityType == EntityType.PLAYER) {
                if (entity != this.mc.player && this.nonFriendPlayers.size() + this.nonFriendPlayers.size() < this.playerLimit.get()) {
                    PlayerEntity playerEntity = (PlayerEntity)entity;
                    String playerName = playerEntity.getName().getString();
                    Item armorItem = this.getArmorType(playerEntity);
                    float distance = (float)cameraPos.distanceTo(entity.getEntityPos());
                    PlayerWarp playerWarp = new PlayerWarp(playerName, armorItem, distance);
                    boolean isFriend = Friends.get().get(playerName) != null;
                    if (isFriend) {
                        this.friendPlayers.add(playerWarp);
                    } else {
                        this.nonFriendPlayers.add(playerWarp);
                    }
                }
            } else if (this.entitysMap.containsKey(entityType) || this.entitysMap.size() < this.otherItemsLimit.get()) {
                Integer count = this.entitysMap.getOrDefault(entityType, 0);
                this.entitysMap.put(entityType, count + 1);
            }
        }
    }

    private void handleItemEntity(Entity entity, Vec3d cameraPos, ItemEntity itemEntity) {
        ItemStack stack = itemEntity.getStack();
        Item item = stack.getItem();
        if (!this.blackListSet.contains(item)) {
            Map<Item, ItemWarp> itemWarpMap;
            if (this.items1Set.contains(item)) {
                itemWarpMap = this.items1Map;
            } else if (this.items2Set.contains(item)) {
                itemWarpMap = this.items2Map;
            } else {
                itemWarpMap = this.itemsMap;
            }

            ItemWarp itemWarp = itemWarpMap.computeIfAbsent(item, value -> new ItemWarp());
            itemWarp.setItem(item);
            itemWarp.setCount(itemWarp.getCount() + stack.getCount());
            float distance = (float)cameraPos.distanceTo(entity.getEntityPos());
            if (distance < itemWarp.getMinDistance()) {
                itemWarp.setMinDistance(distance);
            }
        }
    }

    private void checkNotifications() {
        if (this.sendNotifications.get()) {
            long now = System.currentTimeMillis();
            if (this.items1Map.isEmpty()) {
                this.startTime = 0L;
            } else if (this.startTime == 0L) {
                this.startTime = now;
            } else if (now - this.startTime > this.sendNotificationsCheckSeconds.get() * 1000 && now - this.prevTime > this.sendNotificationsIntervalSeconds.get() * 1000) {
                this.info("捡东西啦");
                MeteorToast meteorToast = new MeteorToast.Builder(this.title).icon(Items.CHEST).text("捡东西啦~").build();
                this.mc.getToastManager().add(meteorToast);
                this.prevTime = now;
            }
        }
    }

    private double drawPlayers(List<PlayerWarp> players, Color overrideColor, double yPos, int limit) {
        if (players.isEmpty()) {
            return yPos;
        } else {
            players.sort((playerWarp, playerWarp2) -> Float.compare(playerWarp.getDistance(), playerWarp2.getDistance()));
            int count = Math.min(players.size(), limit);

            for (int index = 0; index < count; index++) {
                PlayerWarp playerWarp = players.get(index);
                Item item = playerWarp.getItem();
                String tag;
                Color lineColor;
                if (item == Items.NETHERITE_BLOCK) {
                    tag = "合金甲";
                    lineColor = this.netheritePlayerColor.get();
                } else if (item == Items.DIAMOND_BLOCK) {
                    tag = "钻石甲";
                    lineColor = this.diamondPlayerColor.get();
                } else if (item == Items.AIR) {
                    tag = "裸奔";
                    lineColor = Color.WHITE;
                } else {
                    tag = "着甲";
                    lineColor = this.otherPlayerColor.get();
                }

                String text = String.format("[%s] %s %.1fm", tag, playerWarp.getName(), playerWarp.getDistance());
                Color color = overrideColor != null ? overrideColor : lineColor;
                this.drawText(text, color, yPos);
                yPos += this.lineHeight.get() * this.scale.get();
            }

            return yPos;
        }
    }

    private double drawItems(Map<Item, ItemWarp> itemWarpMap, Color color, double yPos) {
        if (itemWarpMap.isEmpty()) {
            return yPos;
        } else {
            for (ItemWarp itemWarp : itemWarpMap.values()) {
                String itemName = Names.get(itemWarp.getItem());
                String text = String.format("%s x%s  (%.1f m)", itemName, itemWarp.getCount(), itemWarp.getMinDistance());
                this.drawText(text, color, yPos);
                yPos += this.lineHeight.get() * this.scale.get();
            }

            return yPos;
        }
    }

    private double drawEntities(Map<EntityType<?>, Integer> entitysMap, Color color, double yPos) {
        if (entitysMap.isEmpty()) {
            return yPos;
        } else {
            for (Map.Entry<EntityType<?>, Integer> entry : entitysMap.entrySet()) {
                String entityName = Names.get(entry.getKey());
                String text = String.format("%s x%s", entityName, entry.getValue());
                this.drawText(text, color, yPos);
                yPos += this.lineHeight.get() * this.scale.get();
            }

            return yPos;
        }
    }

    private void drawText(String text, Color color, double yPos) {
        TextRenderer textRenderer = TextRenderer.get();
        textRenderer.begin(this.scale.get());
        int xPos;
        if (this.displaySide.get() == DisplaySide.Right) {
            int width = (int)textRenderer.getWidth(text);
            xPos = this.mc.getWindow().getWidth() - width - this.xOffset.get();
        } else {
            xPos = this.xOffset.get();
        }

        textRenderer.render(text, xPos, yPos, color, false);
        textRenderer.end();
    }

    private Item getArmorType(PlayerEntity playerEntity) {
        Item head = playerEntity.getEquippedStack(EquipmentSlot.HEAD).getItem();
        Item chest = playerEntity.getEquippedStack(EquipmentSlot.CHEST).getItem();
        Item legs = playerEntity.getEquippedStack(EquipmentSlot.LEGS).getItem();
        Item feet = playerEntity.getEquippedStack(EquipmentSlot.FEET).getItem();
        if (HeItemUtils.allAir(head, chest, legs, feet)) {
            return Items.AIR;
        } else if (HeItemUtils.isNetheriteArmor(head) || HeItemUtils.isNetheriteArmor(chest) || HeItemUtils.isNetheriteArmor(legs) || HeItemUtils.isNetheriteArmor(feet)) {
            return Items.NETHERITE_BLOCK;
        } else {
            return !HeItemUtils.isDiamondArmor(head) && !HeItemUtils.isDiamondArmor(chest) && !HeItemUtils.isDiamondArmor(legs) && !HeItemUtils.isDiamondArmor(feet)
                ? Items.DIAMOND
                : Items.DIAMOND_BLOCK;
        }
    }

    private void clearLists() {
        this.nonFriendPlayers.clear();
        this.friendPlayers.clear();
        this.items1Map.clear();
        this.items2Map.clear();
        this.itemsMap.clear();
        this.entitysMap.clear();
    }

    private void setItems1(List<Item> items) {
        this.items1Set.clear();
        this.items1Set.addAll(items);
    }

    private void setItems2(List<Item> items) {
        this.items2Set.clear();
        this.items2Set.addAll(this.items2.get());
    }

    private void setBlackList(List<Item> items) {
        this.blackListSet.clear();
        this.blackListSet.addAll(this.blackList.get());
    }
}
