package com.xiaohe66.mc.meteor.lotus;


public record OffsetRegion(int minX, int minY, int minZ, int maxX, int maxY, int maxZ) {
   public final String a() { return toString(); }
   public int b() { return minX; }
   public int c() { return minY; }
   public int d() { return minZ; }
   public int e() { return maxX; }
   public int f() { return maxY; }
   public int g() { return maxZ; }
}
