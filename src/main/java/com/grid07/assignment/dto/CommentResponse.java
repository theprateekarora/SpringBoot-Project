package com.grid07.assignment.dto;

import com.grid07.assignment.entity.AuthorType;
import lombok.Builder;
import lombok.Value;

import java.time.LocalDateTime;

@Value
@Builder
public class CommentResponse {
    Long id;
    Long postId;
    Long parentCommentId;
    AuthorType authorType;
    Long authorId;
    String content;
    Integer depthLevel;
    LocalDateTime createdAt;
}
