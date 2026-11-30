package com.xiaohe66.mc.meteor.lotus;

import java.util.LinkedHashSet;
import java.util.Set;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.settings.EnumSetting.Builder;
import meteordevelopment.meteorclient.systems.modules.Module;

public class LotusHelper extends Module {
   private final SettingGroup defaultSettingGroup = this.settings.getDefaultGroup();
   public final Setting<LotusHelperMode> serverIdentificationMode = this.defaultSettingGroup
      .add(((Builder)((Builder)((Builder)new Builder().name("服务器标识方式")).description("保存数据时, 文件夹的命名方式")).defaultValue(LotusHelperMode.a)).build());
   public final Setting<String> lockedInventorySlots = this.defaultSettingGroup
      .add(
         ((meteordevelopment.meteorclient.settings.StringSetting.Builder)((meteordevelopment.meteorclient.settings.StringSetting.Builder)((meteordevelopment.meteorclient.settings.StringSetting.Builder)((meteordevelopment.meteorclient.settings.StringSetting.Builder)new meteordevelopment.meteorclient.settings.StringSetting.Builder()
                        .name("锁定物品栏"))
                     .description("锁定的物品栏, 仓库管理时不操作该栏位的物品"))
                  .onChanged(this::a))
               .defaultValue("0,1,2,8"))
            .build()
      );
   private final Set<Integer> numbers = new LinkedHashSet<>();

   public LotusHelper() {
      super(Const.category, "Lotus助手", "Lotus插件的辅助功能");
   }

   public void a(String text) {
      if (text != null && !text.isBlank()) {
         this.numbers.clear();
         String[] texts = text.trim().split(",");

         for (String text2 : texts) {
            try {
               int number = Integer.parseInt(text2);
               if (number >= 0 && number < 36) {
                  this.numbers.add(number);
               }
            } catch (NumberFormatException exception) {
            }
         }

         this.warning("新的锁定位: {}", new Object[]{this.numbers});
      }
   }

   public Set<Integer> a() {
      return this.numbers;
   }
}
