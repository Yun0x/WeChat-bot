package com.yuno.aichat.reply;

public class ReplyDecision {
    private boolean needReply;
    private String reason;

    public static ReplyDecision yes(String reason) {
        ReplyDecision decision = new ReplyDecision();
        decision.setNeedReply(true);
        decision.setReason(reason);
        return decision;
    }

    public static ReplyDecision no(String reason) {
        ReplyDecision decision = new ReplyDecision();
        decision.setNeedReply(false);
        decision.setReason(reason);
        return decision;
    }

    public boolean isNeedReply() { return needReply; }
    public void setNeedReply(boolean needReply) { this.needReply = needReply; }
    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }
}
