package com.xiaohe66.mc.meteor.lotus.modules.printer;

import meteordevelopment.meteorclient.MeteorClient;
import org.lwjgl.glfw.GLFW;

/**
 * 按相機視角重映射 WASD 按鍵：把「相對相機」的按鍵方向換算成「相對玩家實體」的按鍵。
 */
public class MovementHandler {
    private MovementDirection currentDirection = MovementDirection.NONE;

    public void update(float cameraYaw) {
        boolean forward = this.isKeyDown(GLFW.GLFW_KEY_W);
        boolean back = this.isKeyDown(GLFW.GLFW_KEY_S);
        boolean left = this.isKeyDown(GLFW.GLFW_KEY_A);
        boolean right = this.isKeyDown(GLFW.GLFW_KEY_D);
        MovementDirection keyDirection = this.resolveDirection(forward, back, left, right);
        if (keyDirection == MovementDirection.NONE) {
            this.release();
        } else {
            float playerYaw = MeteorClient.mc.player.getYaw();
            float directionAngle = keyDirection.getAngle();
            float angle = directionAngle + playerYaw;
            float relativeAngle = angle - cameraYaw;
            MovementDirection targetDirection = MovementDirection.fromAngle(relativeAngle);
            if (targetDirection != this.currentDirection) {
                this.applyDirection(targetDirection);
                this.currentDirection = targetDirection;
            }
        }
    }

    public void release() {
        this.releaseKeys();
        this.currentDirection = MovementDirection.NONE;
    }

    private boolean isKeyDown(int keyCode) {
        return GLFW.glfwGetKey(MeteorClient.mc.getWindow().getHandle(), keyCode) == 1;
    }

    void releaseKeys() {
        MeteorClient.mc.options.forwardKey.setPressed(false);
        MeteorClient.mc.options.backKey.setPressed(false);
        MeteorClient.mc.options.leftKey.setPressed(false);
        MeteorClient.mc.options.rightKey.setPressed(false);
    }

    private MovementDirection resolveDirection(boolean forward, boolean back, boolean left, boolean right) {
        if (forward && left) {
            return MovementDirection.FORWARD_LEFT;
        } else if (forward && right) {
            return MovementDirection.FORWARD_RIGHT;
        } else if (back && left) {
            return MovementDirection.BACKWARD_LEFT;
        } else if (back && right) {
            return MovementDirection.BACKWARD_RIGHT;
        } else if (forward) {
            return MovementDirection.FORWARD;
        } else if (back) {
            return MovementDirection.BACKWARD;
        } else if (left) {
            return MovementDirection.LEFT;
        } else {
            return right ? MovementDirection.RIGHT : MovementDirection.NONE;
        }
    }

    private void applyDirection(MovementDirection direction) {
        this.releaseKeys();
        switch (direction) {
            case FORWARD:
                MeteorClient.mc.options.forwardKey.setPressed(true);
                break;
            case FORWARD_LEFT:
                MeteorClient.mc.options.forwardKey.setPressed(true);
                MeteorClient.mc.options.leftKey.setPressed(true);
                break;
            case LEFT:
                MeteorClient.mc.options.leftKey.setPressed(true);
                break;
            case BACKWARD_LEFT:
                MeteorClient.mc.options.backKey.setPressed(true);
                MeteorClient.mc.options.leftKey.setPressed(true);
                break;
            case BACKWARD:
                MeteorClient.mc.options.backKey.setPressed(true);
                break;
            case BACKWARD_RIGHT:
                MeteorClient.mc.options.backKey.setPressed(true);
                MeteorClient.mc.options.rightKey.setPressed(true);
                break;
            case RIGHT:
                MeteorClient.mc.options.rightKey.setPressed(true);
                break;
            case FORWARD_RIGHT:
                MeteorClient.mc.options.forwardKey.setPressed(true);
                MeteorClient.mc.options.rightKey.setPressed(true);
                break;
            case NONE:
                break;
        }
    }

    static float normalizeAngle(float angle) {
        angle %= 360.0F;
        if (angle >= 180.0F) {
            angle -= 360.0F;
        }

        if (angle < -180.0F) {
            angle += 360.0F;
        }

        return angle;
    }
}
