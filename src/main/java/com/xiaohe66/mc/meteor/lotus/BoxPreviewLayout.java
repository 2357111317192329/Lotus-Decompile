package com.xiaohe66.mc.meteor.lotus;

import java.util.ArrayList;
import java.util.List;

class BoxPreviewLayout {
   int a;
   int b;
   int c;
   int d;
   int e;
   int f;
   final List<BoxPreviewItemCell> boxPreviewItemCellList = new ArrayList<>();

   BoxPreviewLayout() {
   }

   boolean a(int number, int number2) {
      return number >= this.c && number < this.c + this.e && number2 >= this.d && number2 < this.d + this.f;
   }
}
