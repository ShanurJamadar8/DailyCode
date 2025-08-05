package com.smarttable.service;

import com.smarttable.model.TableStatus;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.Map;
import java.util.Set;

@Service
public class TableCacheService {
    
    private static final String TABLE_STATUS_PREFIX = "table:status:";
    private static final String TABLE_REQUEST_COOLDOWN_PREFIX = "table:cooldown:";
    private static final Duration COOLDOWN_DURATION = Duration.ofMinutes(5);
    
    @Autowired
    private RedisTemplate<String, Object> redisTemplate;
    
    public void updateTableStatus(Long tableId, TableStatus status) {
        String key = TABLE_STATUS_PREFIX + tableId;
        redisTemplate.opsForValue().set(key, status.name(), Duration.ofHours(24));
    }
    
    public TableStatus getTableStatus(Long tableId) {
        String key = TABLE_STATUS_PREFIX + tableId;
        String status = (String) redisTemplate.opsForValue().get(key);
        return status != null ? TableStatus.valueOf(status) : null;
    }
    
    public void removeTableStatus(Long tableId) {
        String key = TABLE_STATUS_PREFIX + tableId;
        redisTemplate.delete(key);
    }
    
    public void setRequestCooldown(Long tableId) {
        String key = TABLE_REQUEST_COOLDOWN_PREFIX + tableId;
        redisTemplate.opsForValue().set(key, "ACTIVE", COOLDOWN_DURATION);
    }
    
    public boolean isInCooldown(Long tableId) {
        String key = TABLE_REQUEST_COOLDOWN_PREFIX + tableId;
        return redisTemplate.hasKey(key);
    }
    
    public Long getCooldownRemaining(Long tableId) {
        String key = TABLE_REQUEST_COOLDOWN_PREFIX + tableId;
        return redisTemplate.getExpire(key);
    }
    
    public Map<Object, Object> getAllTableStatuses() {
        Set<String> keys = redisTemplate.keys(TABLE_STATUS_PREFIX + "*");
        if (keys.isEmpty()) {
            return Map.of();
        }
        return redisTemplate.opsForValue().multiGet(keys)
                .stream()
                .collect(
                    java.util.stream.Collectors.toMap(
                        entry -> keys.iterator().next().replace(TABLE_STATUS_PREFIX, ""),
                        entry -> entry
                    )
                );
    }
    
    public void clearAllTableStatuses() {
        Set<String> keys = redisTemplate.keys(TABLE_STATUS_PREFIX + "*");
        if (!keys.isEmpty()) {
            redisTemplate.delete(keys);
        }
    }
}