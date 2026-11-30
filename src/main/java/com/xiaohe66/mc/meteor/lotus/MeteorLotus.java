package com.xiaohe66.mc.meteor.lotus;

import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.addons.MeteorAddon;
import meteordevelopment.meteorclient.events.game.GameJoinedEvent;
import meteordevelopment.meteorclient.events.game.GameLeftEvent;
import meteordevelopment.meteorclient.systems.modules.Modules;
import meteordevelopment.meteorclient.utils.player.ChatUtils;
import meteordevelopment.orbit.EventHandler;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class MeteorLotus extends MeteorAddon {
   private static final Logger log = LoggerFactory.getLogger(MeteorLotus.class);

   public void onInitialize() {
      log.info("Initializing Lotus");
      Modules modules = Modules.get();
      modules.add(new ActivatedSpawnerDetector());
      modules.add(new AutoCrafting());
      modules.add(new AutoEnchantment());
      modules.add(new AutoHelmet());
      modules.add(new AutoMapCopy());
      modules.add(new AutoPlaceMap());
      modules.add(new AutoSignPlus());
      modules.add(new EntityList());
      modules.add(new GatherOrder());
      modules.add(new RedstoneAssist());
      modules.add(new I18nModule());
      modules.add(new ItemClearUp());
      modules.add(new LotusHelper());
      modules.add(new MosquitoCoilScan());
      modules.add(new PreviewTool());
      modules.add(new RaidHelper());
      modules.add(new StorageEspPlus());
      if (ModsCheck.b()) {
         BaritoneModules.a(modules);
      }

      if (ModsCheck.a()) {
         SchematicModules.a(modules);
      }

      if (ModsCheck.b() && ModsCheck.a()) {
         BaritoneSchematicModules.a(modules);
      }

      MeteorClient.EVENT_BUS.subscribe(this);
      MeteorClient.EVENT_BUS.subscribe(new MeteorLotusInitTickListener(this));
   }

   @EventHandler
   private void onGameJoinedEvent(GameJoinedEvent event) {
      ChatUtils.warning("已加载【免费】彗星插件Lotus, xiaohe66出品", new Object[0]);
      if (!ModsCheck.b()) {
         ChatUtils.warning("缺少男中音", new Object[0]);
      }

      Modules modules = Modules.get();
      GatherOrder gatherOrder = (GatherOrder)modules.get(GatherOrder.class);
      if (gatherOrder != null && gatherOrder.a() && !gatherOrder.isActive()) {
         gatherOrder.toggle();
      }

      MosquitoCoilScan mosquitoCoilScan = (MosquitoCoilScan)modules.get(MosquitoCoilScan.class);
      if (mosquitoCoilScan != null) {
         mosquitoCoilScan.w();
      }

      LotusHelper lotusHelper = (LotusHelper)modules.get(LotusHelper.class);
      if (lotusHelper != null) {
         boolean condition = lotusHelper.serverIdentificationMode.get() == LotusHelperMode.b;
         LotusUtils.a(condition);
      }

      PreviewTool previewTool = (PreviewTool)modules.get(PreviewTool.class);
      if (previewTool != null) {
         previewTool.a();
      }
   }

   @EventHandler
   private void onGameLeftEvent(GameLeftEvent event) {
      Modules modules = Modules.get();
      MosquitoCoilScan mosquitoCoilScan = (MosquitoCoilScan)modules.get(MosquitoCoilScan.class);
      if (mosquitoCoilScan != null) {
         mosquitoCoilScan.x();
      }
   }

   public void onRegisterCategories() {
      Modules.registerCategory(Const.category);
   }

   public String getPackage() {
      return "com.xiaohe66.mc.meteor.lotus";
   }
}
