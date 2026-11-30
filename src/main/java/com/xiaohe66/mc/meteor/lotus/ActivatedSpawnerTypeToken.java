package com.xiaohe66.mc.meteor.lotus;

import com.google.common.reflect.TypeToken;
import java.util.List;

class ActivatedSpawnerTypeToken extends TypeToken<List<BlockPosBo>> {
   // $VF: synthetic field
   final ActivatedSpawnerDetector activatedSpawnerDetector;

   ActivatedSpawnerTypeToken(ActivatedSpawnerDetector activatedSpawnerDetector) {
      this.activatedSpawnerDetector = activatedSpawnerDetector;
   }
}
