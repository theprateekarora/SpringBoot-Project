package com.grid07.assignment.service;

import com.grid07.assignment.entity.InteractionType;
import com.grid07.assignment.exception.GuardrailViolationException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.Collections;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class RedisGuardrailService {

    private final StringRedisTemplate redisTemplate;

    public long incrementViralityScore(Long postId, InteractionType interactionType) {
        long points = switch (interactionType) {
            case BOT_REPLY -> 1;
            case HUMAN_LIKE -> 20;
            case HUMAN_COMMENT -> 50;
        };
        Long score = redisTemplate.opsForValue().increment(viralityKey(postId), points);
        return score == null ? points : score;
    }

    public void validateVerticalCap(int depthLevel) {
        if (depthLevel > 20) {
            throw new GuardrailViolationException("Vertical cap exceeded. Max depth is 20.", HttpStatus.TOO_MANY_REQUESTS);
        }
    }

    public void validateAndReserveBotReplySlot(Long postId) {
        Long current = redisTemplate.opsForValue().increment(botCountKey(postId));
        if (current != null && current > 100) {
            redisTemplate.opsForValue().decrement(botCountKey(postId));
            throw new GuardrailViolationException("Horizontal cap exceeded. Max 100 bot replies per post.", HttpStatus.TOO_MANY_REQUESTS);
        }
    }

    public void rollbackBotReplySlot(Long postId) {
        redisTemplate.opsForValue().decrement(botCountKey(postId));
    }

    public void validateBotHumanCooldown(Long botId, Long humanUserId) {
        String key = cooldownKey(botId, humanUserId);
        Boolean exists = redisTemplate.hasKey(key);
        if (Boolean.TRUE.equals(exists)) {
            throw new GuardrailViolationException("Cooldown active for this bot-human interaction.", HttpStatus.TOO_MANY_REQUESTS);
        }
        redisTemplate.opsForValue().set(key, "1", Duration.ofMinutes(10));
    }

    public void handleBotNotification(Long userId, String message) {
        String cooldownKey = notificationCooldownKey(userId);
        Boolean exists = redisTemplate.hasKey(cooldownKey);
        if (Boolean.TRUE.equals(exists)) {
            redisTemplate.opsForList().rightPush(pendingNotificationKey(userId), message);
            redisTemplate.opsForSet().add(pendingUsersKey(), userId.toString());
        } else {
            System.out.println("Push Notification Sent to User " + userId + ": " + message);
            redisTemplate.opsForValue().set(cooldownKey, "1", Duration.ofMinutes(15));
        }
    }

    public Set<String> getUsersWithPendingNotifications() {
        Set<String> members = redisTemplate.opsForSet().members(pendingUsersKey());
        return members == null ? Collections.emptySet() : members;
    }

    public java.util.List<String> drainPendingNotifications(Long userId) {
        String key = pendingNotificationKey(userId);
        Long size = redisTemplate.opsForList().size(key);
        if (size == null || size == 0) {
            redisTemplate.opsForSet().remove(pendingUsersKey(), userId.toString());
            return java.util.Collections.emptyList();
        }
        java.util.List<String> messages = redisTemplate.opsForList().range(key, 0, size - 1);
        redisTemplate.delete(key);
        redisTemplate.opsForSet().remove(pendingUsersKey(), userId.toString());
        return messages == null ? java.util.Collections.emptyList() : messages;
    }

    private String viralityKey(Long postId) { return "post:%d:virality_score".formatted(postId); }
    private String botCountKey(Long postId) { return "post:%d:bot_count".formatted(postId); }
    private String cooldownKey(Long botId, Long humanId) { return "cooldown:bot_%d:human_%d".formatted(botId, humanId); }
    private String notificationCooldownKey(Long userId) { return "user:%d:notif_cooldown".formatted(userId); }
    private String pendingNotificationKey(Long userId) { return "user:%d:pending_notifs".formatted(userId); }
    private String pendingUsersKey() { return "pending_notif_users"; }
}
