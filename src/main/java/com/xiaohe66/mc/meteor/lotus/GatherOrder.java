package com.xiaohe66.mc.meteor.lotus;

import java.util.Random;
import meteordevelopment.meteorclient.events.game.ReceiveMessageEvent;
import meteordevelopment.meteorclient.events.world.TickEvent.Post;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.settings.IntSetting.Builder;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.player.ChatUtils;
import meteordevelopment.orbit.EventHandler;
import net.fabricmc.loader.api.FabricLoader;
import org.apache.commons.lang3.RandomUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class GatherOrder extends Module {
   private static final Logger LOGGER = LoggerFactory.getLogger(GatherOrder.class);
   private static final String b = "{version}";
   private static final String c = "{random}";
   private static final String d = "{random} Lotus-{version}";
   private static final String e = FabricLoader.getInstance()
      .getModContainer("lotus")
      .map(value -> value.getMetadata().getVersion().getFriendlyString())
      .map(value2 -> {
         int number = value2.lastIndexOf("-");
         return number >= 0 ? value2.substring(0, number) : value2;
      })
      .orElse("");
   private static final String[] texts = new String[]{
      "长风破浪会有时，直挂云帆济沧海。",
      "天生我材必有用，千金散尽还复来。",
      "会当凌绝顶，一览众山小。",
      "欲穷千里目，更上一层楼。",
      "不畏浮云遮望眼，自缘身在最高层。",
      "沉舟侧畔千帆过，病树前头万木春。",
      "千淘万漉虽辛苦，吹尽狂沙始到金。",
      "宝剑锋从磨砺出，梅花香自苦寒来。",
      "少壮不努力，老大徒伤悲。",
      "老骥伏枥，志在千里。",
      "烈士暮年，壮心不已。",
      "及时当勉励，岁月不待人。",
      "大鹏一日同风起，扶摇直上九万里。",
      "仰天大笑出门去，我辈岂是蓬蒿人。",
      "两岸猿声啼不住，轻舟已过万重山。",
      "山重水复疑无路，柳暗花明又一村。",
      "纸上得来终觉浅，绝知此事要躬行。",
      "我劝天公重抖擞，不拘一格降人才。",
      "雄关漫道真如铁，而今迈步从头越。",
      "自信人生二百年，会当水击三千里。",
      "一万年太久，只争朝夕。",
      "世上无难事，只要肯登攀。",
      "读书破万卷，下笔如有神。",
      "俱怀逸兴壮思飞，欲上青天揽明月。",
      "春风得意马蹄疾，一日看尽长安花。",
      "少年易老学难成，一寸光阴不可轻。",
      "人生自古谁无死，留取丹心照汗青。",
      "生当作人杰，死亦为鬼雄。",
      "位卑未敢忘忧国，事定犹须待阖棺。",
      "先天下之忧而忧，后天下之乐而乐。",
      "为有牺牲多壮志，敢教日月换新天。",
      "安得广厦千万间，大庇天下寒士俱欢颜。",
      "穷且益坚，不坠青云之志。",
      "落红不是无情物，化作春泥更护花。",
      "待到山花烂漫时，她在丛中笑。",
      "春蚕到死丝方尽，蜡炬成灰泪始干。",
      "苟利国家生死以，岂因祸福避趋之。",
      "僵卧孤村不自哀，尚思为国戍轮台。",
      "愿得此身长报国，何须生入玉门关。",
      "天下兴亡，匹夫有责。",
      "海内存知己，天涯若比邻。",
      "莫愁前路无知己，天下谁人不识君。",
      "桃花潭水深千尺，不及汪伦送我情。",
      "浮云游子意，落日故人情。",
      "相知无远近，万里尚为邻。",
      "投我以木瓜，报之以琼琚。",
      "投我以桃，报之以李。",
      "一生大笑能几回，斗酒相逢须醉倒。",
      "酒逢知己千杯少，话不投机半句多。",
      "同是天涯沦落人，相逢何必曾相识。",
      "海上生明月，天涯共此时。",
      "但愿人长久，千里共婵娟。",
      "何当共剪西窗烛，却话巴山夜雨时。",
      "结交在相知，骨肉何必亲。",
      "落地为兄弟，何必骨肉亲。",
      "粉身碎骨浑不怕，要留清白在人间。",
      "出淤泥而不染，濯清涟而不妖。",
      "不要人夸好颜色，只留清气满乾坤。",
      "咬定青山不放松，立根原在破岩中。",
      "千磨万击还坚劲，任尔东西南北风。",
      "天行健，君子以自强不息。",
      "地势坤，君子以厚德载物。",
      "上善若水，水善利万物而不争。",
      "知足不辱，知止不殆。",
      "如切如磋，如琢如磨。",
      "静以修身，俭以养德。",
      "非淡泊无以明志，非宁静无以致远。",
      "勿以恶小而为之，勿以善小而不为。",
      "己所不欲，勿施于人。",
      "不以物喜，不以己悲。",
      "桃李不言，下自成蹊。",
      "非学无以广才，非志无以成学。",
      "莫听穿林打叶声，何妨吟啸且徐行。",
      "竹杖芒鞋轻胜马，一蓑烟雨任平生。",
      "谁道人生无再少，门前流水尚能西。",
      "采菊东篱下，悠然见南山。",
      "结庐在人境，而无车马喧。",
      "海阔凭鱼跃，天高任鸟飞。",
      "阳春布德泽，万物生光辉。",
      "忽如一夜春风来，千树万树梨花开。",
      "日出江花红胜火，春来江水绿如蓝。",
      "乱花渐欲迷人眼，浅草才能没马蹄。",
      "好雨知时节，当春乃发生。",
      "随风潜入夜，润物细无声。",
      "落霞与孤鹜齐飞，秋水共长天一色。",
      "春眠不觉晓，处处闻啼鸟。",
      "千里冰封，万里雪飘。",
      "千里莺啼绿映红，水村山郭酒旗风。",
      "迟日江山丽，春风花草香。",
      "两个黄鹂鸣翠柳，一行白鹭上青天。",
      "明月松间照，清泉石上流。",
      "行到水穷处，坐看云起时。",
      "晴空一鹤排云上，便引诗情到碧霄。",
      "野火烧不尽，春风吹又生。",
      "长风万里送秋雁，对此可以酣高楼。",
      "等闲识得东风面，万紫千红总是春。",
      "沾衣欲湿杏花雨，吹面不寒杨柳风。",
      "绿树村边合，青山郭外斜。",
      "三万里河东入海，五千仞岳上摩天。",
      "数风流人物，还看今朝。"
   };
   private final Random random = new Random();
   private final SettingGroup defaultSettingGroup = this.settings.getDefaultGroup();
   private final Setting<Integer> sendInterval = this.defaultSettingGroup
      .add(((Builder)((Builder)((Builder)new Builder().name("发送间隔")).description("触发后发送消息的冷却时间（分钟）")).min(1).sliderMax(60).defaultValue(30)).build());
   private final Setting<String> triggerKeyword = this.defaultSettingGroup
      .add(
         ((meteordevelopment.meteorclient.settings.StringSetting.Builder)((meteordevelopment.meteorclient.settings.StringSetting.Builder)((meteordevelopment.meteorclient.settings.StringSetting.Builder)new meteordevelopment.meteorclient.settings.StringSetting.Builder()
                     .name("监听关键字"))
                  .description("公屏消息包含此关键字时自动发送消息"))
               .defaultValue("挂电集结"))
            .build()
      );
   private final Setting<String> outgoingMessage = this.defaultSettingGroup
      .add(
         ((meteordevelopment.meteorclient.settings.StringSetting.Builder)((meteordevelopment.meteorclient.settings.StringSetting.Builder)((meteordevelopment.meteorclient.settings.StringSetting.Builder)new meteordevelopment.meteorclient.settings.StringSetting.Builder()
                     .name("发送消息"))
                  .description("触发后自动发送的内容，支持{random} 和 {version} 占位符"))
               .defaultValue("{random} Lotus-{version}"))
            .build()
      );
   private final Setting<Boolean> autoStart = this.defaultSettingGroup
      .add(
         ((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)new meteordevelopment.meteorclient.settings.BoolSetting.Builder()
                     .name("自动启动"))
                  .description("勾选后，集结令功能将自动开启"))
               .defaultValue(true))
            .build()
      );
   private long m = 0L;
   private long n = 0L;

   public GatherOrder() {
      super(Const.category, "L集结令", "监听公屏聊天，出现符合关键字时自动发送自定义消息");
   }

   public void onActivate() {
      this.m = 0L;
      this.n = 0L;
   }

   public void onDeactivate() {
      this.n = 0L;
   }

   @EventHandler
   private void onReceiveMessage(ReceiveMessageEvent event) {
      if (this.isActive()) {
         String text = event.getMessage().getString();
         String text2 = (String)this.triggerKeyword.get();
         if (!text2.isBlank()) {
            if (text.contains(text2)) {
               long longValue = ((Integer)this.sendInterval.get()).intValue() * 60L * 1000L;
               long timestampMillis = System.currentTimeMillis();
               if (timestampMillis - this.m < longValue) {
                  return;
               }

               this.m = timestampMillis;
               this.n = timestampMillis + RandomUtils.insecure().randomInt(0, 30000);
            }
         }
      }
   }

   @EventHandler
   private void onTick(Post event) {
      if (this.n != 0L && System.currentTimeMillis() >= this.n) {
         this.n = 0L;
         if (this.mc.player != null) {
            String text = this.b();
            if (!text.isBlank()) {
               ChatUtils.sendPlayerMsg(text);
            }
         }
      }
   }

   private String b() {
      String text = (String)this.outgoingMessage.get();
      if (text.contains("{random}")) {
         int randomNumber = this.random.nextInt(texts.length);
         text = text.replace("{random}", texts[randomNumber]);
      }

      if (text.contains("{version}")) {
         text = text.replace("{version}", e);
      }

      return text + "   " + System.currentTimeMillis() % 1000L;
   }

   public boolean a() {
      return (Boolean)this.autoStart.get();
   }
}
