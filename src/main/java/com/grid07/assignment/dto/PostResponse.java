package com.grid07.assignment.dto;

import com.grid07.assignment.entity.AuthorType;
import lombok.Builder;
import lombok.Value;

import java.time.LocalDateTime;

@Value
@Builder
public class PostResponse {
    Long id;
    AuthorType authorType;
    Long authorId;
    String content;
    LocalDateTime createdAt;
}
