package com.Finverse.RateLimit;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;

@Service
public class RateLimitService {


    private final StringRedisTemplate stringRedisTemplate;


    public RateLimitService(StringRedisTemplate stringRedisTemplate) {
        this.stringRedisTemplate = stringRedisTemplate;
    }

    public boolean isAllowed(String key, int limit) {

        Long count = stringRedisTemplate.opsForValue().increment(key);

        System.out.println("Redis Key: " + key);
        System.out.println("Request Count: " + count);

        if (count == 1) {
            stringRedisTemplate.expire(key, Duration.ofMinutes(1));
        }

        return count <= limit;
    }

}
