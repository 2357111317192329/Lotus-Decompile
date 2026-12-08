package com.xiaohe66.mc.meteor.lotus.event;

public class ElytraTakeoffEvent extends Event {
    private final ElytraTakeoffResult result;
    private final String reason;

    public ElytraTakeoffEvent(ElytraTakeoffResult result) {
        this(result, null);
    }

    public ElytraTakeoffEvent(ElytraTakeoffResult result, String reason) {
        super(Stage.Post);
        this.result = result;
        this.reason = reason;
    }

    public ElytraTakeoffResult getResult() {
        return this.result;
    }

    public String getReason() {
        return this.reason;
    }

    public boolean isSuccess() {
        return this.result == ElytraTakeoffResult.SUCCESS;
    }

    public boolean isFailed() {
        return this.result == ElytraTakeoffResult.FAILED;
    }
}
