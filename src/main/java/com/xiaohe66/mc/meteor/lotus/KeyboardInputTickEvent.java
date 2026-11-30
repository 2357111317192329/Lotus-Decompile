package com.xiaohe66.mc.meteor.lotus;

import net.minecraft.util.PlayerInput;

public class KeyboardInputTickEvent extends Event {
   private PlayerInput playerInput;

   public KeyboardInputTickEvent() {
      super(EventPhase.b);
   }

   public PlayerInput a() {
      return this.playerInput;
   }

   public void a(PlayerInput playerInput) {
      this.playerInput = playerInput;
   }
}
