package com.xiaohe66.mc.meteor.lotus;

import net.minecraft.item.Item;

public class PlayerWarp {
   private String playerName;
   private Item item;
   private float c;

   public PlayerWarp(String playerName, Item item, float floatValue) {
      this.playerName = playerName;
      this.item = item;
      this.c = floatValue;
   }

   public String a() {
      return this.playerName;
   }

   public void a(String playerName) {
      this.playerName = playerName;
   }

   public Item b() {
      return this.item;
   }

   public void a(Item item) {
      this.item = item;
   }

   public float c() {
      return this.c;
   }

   public void a(float floatValue) {
      this.c = floatValue;
   }
}
