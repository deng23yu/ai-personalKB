package com.example.aikb.infrastructure.redis;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

public final class RedisKey {

    private static final DateTimeFormatter DATE = DateTimeFormatter.BASIC_ISO_DATE;

    private RedisKey() {
    }

    public static String questionMinuteLimit(long userId, String minute) {
        return "rate:question:" + userId + ":" + minute;
    }

    public static String questionDayLimit(long userId, LocalDate date) {
        return "rate:question:day:" + userId + ":" + DATE.format(date);
    }

    public static String uploadDayLimit(long userId, LocalDate date) {
        return "rate:upload:day:" + userId + ":" + DATE.format(date);
    }

    public static String knowledgeBaseCache(long kbId) {
        return "cache:kb:" + kbId;
    }

    public static String qaCache(long kbId, String questionHash) {
        return "cache:qa:" + kbId + ":" + questionHash;
    }

    public static String documentLock(long documentId) {
        return "lock:doc:" + documentId;
    }
}
