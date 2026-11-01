package com.xiaohe66.mc.meteor.lotus.modules;

import com.xiaohe66.mc.meteor.lotus.util.Const;
import java.util.LinkedHashSet;
import java.util.Set;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.settings.EnumSetting.Builder;
import meteordevelopment.meteorclient.systems.modules.Module;


public class LotusHelper extends Module {
   private final SettingGroup sgGeneral = this.settings.getDefaultGroup();
   public final Setting<LotusHelper.ServerIdMode> serverIdMode = this.sgGeneral
      .add(((Builder)((Builder)((Builder)new Builder().name("服务器标识方式")).description("保存数据时, 文件夹的命名方式")).defaultValue(LotusHelper.ServerIdMode.服务器地址)).build());
   public final Setting<String> lockedSlots = this.sgGeneral
      .add(
         new meteordevelopment.meteorclient.settings.StringSetting.Builder()
            .name("锁定物品栏")
            .description("锁定的物品栏, 仓库管理时不操作该栏位的物品")
            .onChanged(this::onLockedSlotsChanged)
            .defaultValue("0,1,2,8")
            .build()
      );
   private final Set<Integer> lockedSlotSet = new LinkedHashSet<>();

   public LotusHelper() {
      super(Const.CATEGORY, "Lotus助手", "Lotus插件的辅助功能");
   }

   public void onLockedSlotsChanged(String value) {
      if (value != null && !value.isBlank()) {
         this.lockedSlotSet.clear();
         String[] var2 = value.trim().split(",");

         for (String var6 : var2) {
            try {
               int var7 = Integer.parseInt(var6);
               if (var7 >= 0 && var7 < 36) {
                  this.lockedSlotSet.add(var7);
               }
            } catch (NumberFormatException var8) {
            }
         }

         this.warning("新的锁定位: {}", this.lockedSlotSet);
      }
   }

   public Set<Integer> getLockedSlots() {
      return this.lockedSlotSet;
   }

   public enum ServerIdMode {
      服务器地址,
      服务器名称;

      ServerIdMode() {
      }
   }
}
