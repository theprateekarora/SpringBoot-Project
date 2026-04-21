package com.grid07.assignment.scheduler;

import com.grid07.assignment.service.RedisGuardrailService;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Set;

@Component
@RequiredArgsConstructor
public class NotificationSweeper {

    private final RedisGuardrailService redisGuardrailService;

    @Scheduled(fixedRate = 300000)
    public void sweepPendingNotifications() {
        Set<String> users = redisGuardrailService.getUsersWithPendingNotifications();
        for (String userIdStr : users) {
            Long userId = Long.valueOf(userIdStr);
            List<String> messages = redisGuardrailService.drainPendingNotifications(userId);
            if (!messages.isEmpty()) {
                String first = messages.get(0);
                int others = messages.size() - 1;
                if (others > 0) {
                    System.out.println("Summarized Push Notification: " + first + " and " + others + " others interacted with your posts.");
                } else {
                    System.out.println("Summarized Push Notification: " + first);
                }
            }
        }
    }
}
