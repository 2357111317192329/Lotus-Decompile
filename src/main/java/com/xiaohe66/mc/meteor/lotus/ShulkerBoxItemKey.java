package com.xiaohe66.mc.meteor.lotus;

import java.util.Objects;
import net.minecraft.component.ComponentMap;
import net.minecraft.item.Item;

record ShulkerBoxItemKey(Item item, ComponentMap components) {
   public final String a() { return toString(); }
   public Item b() { return item; }
   public ComponentMap c() { return components; }
   @Override public boolean equals(Object other) { return other instanceof ShulkerBoxItemKey key && item == key.item && Objects.equals(components, key.components); }
   @Override public int hashCode() { return Objects.hash(item, components); }
}
