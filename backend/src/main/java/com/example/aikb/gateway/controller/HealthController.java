package com.example.aikb.gateway.controller;

import co.elastic.clients.elasticsearch.ElasticsearchClient;
import com.example.aikb.common.api.ApiResponse;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.sql.DataSource;
import java.sql.Connection;
import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class HealthController {

    private final DataSource dataSource;
    private final StringRedisTemplate redisTemplate;
    private final ElasticsearchClient elasticsearchClient;

    public HealthController(
            DataSource dataSource,
            StringRedisTemplate redisTemplate,
            ElasticsearchClient elasticsearchClient
    ) {
        this.dataSource = dataSource;
        this.redisTemplate = redisTemplate;
        this.elasticsearchClient = elasticsearchClient;
    }

    @GetMapping("/health")
    public ApiResponse<Map<String, String>> health() {
        Map<String, String> status = new LinkedHashMap<>();
        status.put("status", "UP");
        status.put("mysql", checkMysql());
        status.put("redis", checkRedis());
        status.put("rocketmq", "CONFIGURED");
        status.put("elasticsearch", checkElasticsearch());
        return ApiResponse.success(status);
    }

    private String checkMysql() {
        try (Connection ignored = dataSource.getConnection()) {
            return "UP";
        } catch (Exception ex) {
            return "DOWN";
        }
    }

    private String checkRedis() {
        try {
            return Boolean.TRUE.equals(redisTemplate.hasKey("__health_probe__")) ? "UP" : "UP";
        } catch (Exception ex) {
            return "DOWN";
        }
    }

    private String checkElasticsearch() {
        try {
            elasticsearchClient.info();
            return "UP";
        } catch (Exception ex) {
            return "DOWN";
        }
    }
}
