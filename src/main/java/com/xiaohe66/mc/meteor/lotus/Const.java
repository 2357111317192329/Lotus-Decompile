package com.xiaohe66.mc.meteor.lotus;

import java.nio.file.Path;
import meteordevelopment.meteorclient.systems.modules.Category;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

public class Const {
   public static final String a = "lotus";
   public static final String b = "meteor";
   public static final String c = "other";
   public static final Category category = new Category("Lotus", new ItemStack(Items.LILY_PAD));
   public static final Path path = FabricLoader.getInstance().getGameDir().resolve("Lotus");
}
