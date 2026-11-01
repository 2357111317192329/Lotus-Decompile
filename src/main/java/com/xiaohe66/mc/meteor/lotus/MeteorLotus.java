package com.xiaohe66.mc.meteor.lotus;

import com.xiaohe66.mc.meteor.lotus.modules.ActivatedSpawnerDetector;
import com.xiaohe66.mc.meteor.lotus.modules.AutoCrafting;
import com.xiaohe66.mc.meteor.lotus.modules.AutoEnchantment;
import com.xiaohe66.mc.meteor.lotus.modules.AutoHelmet;
import com.xiaohe66.mc.meteor.lotus.modules.AutoMapCopy;
import com.xiaohe66.mc.meteor.lotus.modules.AutoPlaceMap;
import com.xiaohe66.mc.meteor.lotus.modules.AutoSignPlus;
import com.xiaohe66.mc.meteor.lotus.modules.EntityList;
import com.xiaohe66.mc.meteor.lotus.modules.GatherOrder;
import com.xiaohe66.mc.meteor.lotus.modules.I18nModule;
import com.xiaohe66.mc.meteor.lotus.modules.ItemClearUp;
import com.xiaohe66.mc.meteor.lotus.modules.LotusHelper;
import com.xiaohe66.mc.meteor.lotus.modules.MosquitoCoilScan;
import com.xiaohe66.mc.meteor.lotus.modules.PreviewTool;
import com.xiaohe66.mc.meteor.lotus.modules.RaidHelper;
import com.xiaohe66.mc.meteor.lotus.modules.RedstoneAssist;
import com.xiaohe66.mc.meteor.lotus.modules.StorageEspPlus;
import com.xiaohe66.mc.meteor.lotus.modules.i18n.I18nManager;
import com.xiaohe66.mc.meteor.lotus.util.Const;
import com.xiaohe66.mc.meteor.lotus.util.LotusUtils;
import com.xiaohe66.mc.meteor.lotus.util.ModsCheck;
import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.addons.MeteorAddon;
import meteordevelopment.meteorclient.events.game.GameJoinedEvent;
import meteordevelopment.meteorclient.events.game.GameLeftEvent;
import meteordevelopment.meteorclient.events.world.TickEvent.Post;
import meteordevelopment.meteorclient.systems.modules.Modules;
import meteordevelopment.meteorclient.utils.player.ChatUtils;
import meteordevelopment.orbit.EventHandler;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;


public class MeteorLotus extends MeteorAddon {
   private static final Logger log = LoggerFactory.getLogger(MeteorLotus.class);

   public MeteorLotus() {
   }

   @Override
   public void onInitialize() {
      log.info("Initializing Lotus");
      Modules var1 = Modules.get();
      var1.add(new ActivatedSpawnerDetector());
      var1.add(new AutoCrafting());
      var1.add(new AutoEnchantment());
      var1.add(new AutoHelmet());
      var1.add(new AutoMapCopy());
      var1.add(new AutoPlaceMap());
      var1.add(new AutoSignPlus());
      var1.add(new EntityList());
      var1.add(new GatherOrder());
      var1.add(new RedstoneAssist());
      var1.add(new I18nModule());
      var1.add(new ItemClearUp());
      var1.add(new LotusHelper());
      var1.add(new MosquitoCoilScan());
      var1.add(new PreviewTool());
      var1.add(new RaidHelper());
      var1.add(new StorageEspPlus());
      if (ModsCheck.hasBaritone()) {
         BaritoneModules.add(var1);
      }

      if (ModsCheck.hasLitematica()) {
         SchematicModules.add(var1);
      }

      if (ModsCheck.hasBaritone() && ModsCheck.hasLitematica()) {
         BaritoneSchematicModules.add(var1);
      }

      MeteorClient.EVENT_BUS.subscribe(this);
      MeteorClient.EVENT_BUS.subscribe(new MeteorLotus.DelayedI18nRefreshTask(this));
   }

   @EventHandler
   private void onGameJoinedEvent(GameJoinedEvent event) {
      ChatUtils.warning("已加载【免费】彗星插件Lotus, xiaohe66出品");
      if (!ModsCheck.hasBaritone()) {
         ChatUtils.warning("缺少男中音");
      }

      Modules var2 = Modules.get();
      GatherOrder var3 = var2.get(GatherOrder.class);
      if (var3 != null && var3.isPermanentlyDisabled() && !var3.isActive()) {
         var3.toggle();
      }

      MosquitoCoilScan var4 = var2.get(MosquitoCoilScan.class);
      if (var4 != null) {
         var4.start();
      }

      LotusHelper var5 = var2.get(LotusHelper.class);
      if (var5 != null) {
         boolean var6 = var5.serverIdMode.get() == LotusHelper.ServerIdMode.服务器名称;
         LotusUtils.setServerId(var6);
      }

      PreviewTool var7 = var2.get(PreviewTool.class);
      if (var7 != null) {
         var7.refreshAll();
      }
   }

   @EventHandler
   private void onGameLeftEvent(GameLeftEvent event) {
      Modules var2 = Modules.get();
      MosquitoCoilScan var3 = var2.get(MosquitoCoilScan.class);
      if (var3 != null) {
         var3.stop();
      }
   }

   @Override
   public void onRegisterCategories() {
      Modules.registerCategory(Const.CATEGORY);
   }

   @Override
   public String getPackage() {
      return "com.xiaohe66.mc.meteor.lotus";
   }

   static class DelayedI18nRefreshTask {
      private int tickCount = 0;

      DelayedI18nRefreshTask(MeteorLotus var1) {
      }

      @EventHandler
      private void onTick(Post var1) {
         if (++this.tickCount >= 200) {
            I18nManager.INSTANCE.exportOriginFile();
            MeteorClient.EVENT_BUS.unsubscribe(this);
         }
      }
   }
}
