package com.xiaohe66.mc.meteor.lotus;

import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.events.world.TickEvent.Post;
import meteordevelopment.orbit.EventHandler;

class MeteorLotusInitTickListener {
   private int initializationTicks = 0;

   MeteorLotusInitTickListener(MeteorLotus meteorLotus) {
   }

   @EventHandler
   private void onTick(Post event) {
      if (++this.initializationTicks >= 200) {
         I18nManager.INSTANCE.b();
         MeteorClient.EVENT_BUS.unsubscribe(this);
      }
   }
}
