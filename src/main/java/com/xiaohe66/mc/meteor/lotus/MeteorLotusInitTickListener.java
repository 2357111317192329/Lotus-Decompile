package com.xiaohe66.mc.meteor.lotus;

import com.xiaohe66.mc.meteor.lotus.modules.i18n.I18nManager;
import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.orbit.EventHandler;

class MeteorLotusInitTickListener {
    private int tickCount;

    MeteorLotusInitTickListener(MeteorLotus meteorLotus) {
    }

    @EventHandler
    private void onTick(TickEvent.Post event) {
        if (++this.tickCount >= 200) {
            I18nManager.INSTANCE.exportOriginFile();
            MeteorClient.EVENT_BUS.unsubscribe(this);
        }
    }
}
