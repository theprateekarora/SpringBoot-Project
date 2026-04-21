package com.grid07.assignment.dto;

import com.grid07.assignment.entity.AuthorType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class CreateCommentRequest {
    @NotNull
    private AuthorType authorType;
    @NotNull
    private Long authorId;
    @NotBlank
    private String content;
    private Long parentCommentId;
    private Long targetHumanUserId;
}
