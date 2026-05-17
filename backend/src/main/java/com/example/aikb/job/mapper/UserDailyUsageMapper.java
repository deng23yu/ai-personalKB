package com.example.aikb.job.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.aikb.job.domain.UsageAggregate;
import com.example.aikb.job.domain.UserDailyUsage;
import java.time.LocalDateTime;
import java.util.List;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

public interface UserDailyUsageMapper extends BaseMapper<UserDailyUsage> {

    @Select("""
            SELECT user_id AS userId,
                   COUNT(*) AS uploadCount
            FROM kb_document
            WHERE created_at >= #{startAt}
              AND created_at < #{endAt}
            GROUP BY user_id
            """)
    List<UsageAggregate> selectUploadUsage(@Param("startAt") LocalDateTime startAt,
            @Param("endAt") LocalDateTime endAt);

    @Select("""
            SELECT user_id AS userId,
                   COUNT(*) AS questionCount
            FROM kb_chat_message
            WHERE created_at >= #{startAt}
              AND created_at < #{endAt}
              AND role = 'USER'
              AND deleted = 0
            GROUP BY user_id
            """)
    List<UsageAggregate> selectQuestionUsage(@Param("startAt") LocalDateTime startAt,
            @Param("endAt") LocalDateTime endAt);

    @Select("""
            SELECT user_id AS userId,
                   COALESCE(SUM(prompt_tokens), 0) AS promptTokens,
                   COALESCE(SUM(completion_tokens), 0) AS completionTokens,
                   COALESCE(SUM(total_tokens), 0) AS totalTokens
            FROM log_ai_call
            WHERE created_at >= #{startAt}
              AND created_at < #{endAt}
              AND call_type = 'CHAT'
              AND success = 1
              AND user_id IS NOT NULL
            GROUP BY user_id
            """)
    List<UsageAggregate> selectAiUsage(@Param("startAt") LocalDateTime startAt,
            @Param("endAt") LocalDateTime endAt);
}
