package com.example.sharelink.service;

import org.apache.commons.lang3.RandomStringUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;


import java.time.Duration;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;


@Service
public class CodeService {


    private final RedisTemplate<String, String> redisTemplate;
    private final Duration ttl;
    // in-memory fallback for local/demo (not for multi-instance prod)
    private final ConcurrentHashMap<String, String> localMap = new ConcurrentHashMap<>();


    public CodeService(RedisTemplate<String, String> redisTemplate,
                       @Value("${app.code-ttl-seconds:120}") long ttlSeconds) {
        this.redisTemplate = redisTemplate;
        this.ttl = Duration.ofSeconds(ttlSeconds);
    }


    public String generateAndStore(String payload) {
        String code = generateCode();
        try {
            redisTemplate.opsForValue().set(code, payload, ttl);
        } catch (Exception ex) {
// fallback to local in-memory map if redis is not available
            localMap.put(code, payload);
// schedule removal in background thread
            new Thread(() -> {
                try { Thread.sleep(ttl.toMillis()); } catch (InterruptedException ignored) {}
                localMap.remove(code);
            }).start();
        }
        return code;
    }


    public Optional<String> consume(String code) {
        try {
            String val = redisTemplate.opsForValue().get(code);
            if (val != null) {
// delete after read
                redisTemplate.delete(code);
                return Optional.of(val);
            }
        } catch (Exception ex) {
// redis not available, check local map
            String v = localMap.remove(code);
            return Optional.ofNullable(v);
        }
        return Optional.empty();
    }


    private String generateCode() {
// 6-digit numeric code. ensure non-leading zeros by using numeric generation
        return RandomStringUtils.randomNumeric(6);
    }
}