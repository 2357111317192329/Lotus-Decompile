package com.xiaohe66.mc.meteor.lotus;

public class ObjectInt<T> {
   private final T value;
   private int count;

   private ObjectInt(T value2, int number) {
      this.count = number;
      this.value = (T)value2;
   }

   public void decrement() {
      this.count--;
   }

   public boolean isNonPositive() {
      return this.count <= 0;
   }

   public int getCount() {
      return this.count;
   }

   public T getValue() {
      return this.value;
   }

   public static <T> ObjectInt<T> of(T value2, int number) {
      return new ObjectInt<>((T)value2, number);
   }
}
