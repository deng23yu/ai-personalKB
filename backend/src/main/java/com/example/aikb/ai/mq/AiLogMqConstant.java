package com.example.aikb.ai.mq;

public final class AiLogMqConstant {

    public static final String TOPIC_AI_LOG = "ai_log";
    public static final String TAG_CHAT_COMPLETED = "chat_completed";
    public static final String DESTINATION_CHAT_COMPLETED = TOPIC_AI_LOG + ":" + TAG_CHAT_COMPLETED;

    private AiLogMqConstant() {
    }
}
