package com.grid07.assignment.config;

import com.grid07.assignment.entity.Bot;
import com.grid07.assignment.entity.User;
import com.grid07.assignment.repository.BotRepository;
import com.grid07.assignment.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@RequiredArgsConstructor
public class DataSeeder {

    private final UserRepository userRepository;
    private final BotRepository botRepository;

    @Bean
    CommandLineRunner seedData() {
        return args -> {
            if (userRepository.count() == 0) {
                userRepository.save(User.builder().username("alice").isPremium(true).build());
                userRepository.save(User.builder().username("bob").isPremium(false).build());
            }
            if (botRepository.count() == 0) {
                botRepository.save(Bot.builder().name("grid-bot-1").personaDescription("Helpful assistant bot").build());
                botRepository.save(Bot.builder().name("grid-bot-2").personaDescription("Analytical engagement bot").build());
            }
        };
    }
}
