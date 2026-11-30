package com.xiaohe66.mc.meteor.lotus;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;

public class TaskUtils {
   private static final ScheduledExecutorService scheduledExecutorService = Executors.newScheduledThreadPool(1);

   public static ScheduledFuture<?> a(Runnable action, long longValue, TimeUnit timeUnit) {
      return scheduledExecutorService.schedule(action, longValue, timeUnit);
   }
}
