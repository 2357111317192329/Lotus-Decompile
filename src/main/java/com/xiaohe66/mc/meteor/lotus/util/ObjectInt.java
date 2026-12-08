package com.xiaohe66.mc.meteor.lotus.util;

public class ObjectInt<T> {
    private final T value;
    private int count;

    private ObjectInt(T value, int count) {
        this.count = count;
        this.value = value;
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

    public static <T> ObjectInt<T> of(T value, int count) {
        return new ObjectInt<>(value, count);
    }
}
