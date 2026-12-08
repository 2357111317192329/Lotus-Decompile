package com.xiaohe66.mc.meteor.lotus.modules.printer;

public enum MovementDirection {
    FORWARD(0.0F),
    FORWARD_LEFT(45.0F),
    LEFT(90.0F),
    BACKWARD_LEFT(135.0F),
    BACKWARD(180.0F),
    BACKWARD_RIGHT(-135.0F),
    RIGHT(-90.0F),
    FORWARD_RIGHT(-45.0F),
    NONE(Float.NaN);

    private final float angle;

    private MovementDirection(float angle) {
        this.angle = angle;
    }

    public float getAngle() {
        return this.angle;
    }

    public static MovementDirection fromAngle(float angle) {
        angle = MovementHandler.normalizeAngle(angle);
        MovementDirection result = NONE;
        float minDifference = Float.MAX_VALUE;

        for (MovementDirection direction : values()) {
            if (direction != NONE) {
                float difference = Math.abs(MovementHandler.normalizeAngle(angle - direction.angle));
                if (difference < minDifference) {
                    minDifference = difference;
                    result = direction;
                }
            }
        }

        return result;
    }
}
