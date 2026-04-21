package com.grid07.assignment.service;

import com.grid07.assignment.dto.*;
import com.grid07.assignment.entity.*;
import com.grid07.assignment.exception.ResourceNotFoundException;
import com.grid07.assignment.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class PostService {

    private final PostRepository postRepository;
    private final CommentRepository commentRepository;
    private final UserRepository userRepository;
    private final BotRepository botRepository;
    private final RedisGuardrailService redisGuardrailService;

    @Transactional
    public PostResponse createPost(CreatePostRequest request) {
        validateAuthor(request.getAuthorType(), request.getAuthorId());
        Post post = postRepository.save(Post.builder()
                .authorType(request.getAuthorType())
                .authorId(request.getAuthorId())
                .content(request.getContent())
                .createdAt(LocalDateTime.now())
                .build());
        return PostResponse.builder()
                .id(post.getId())
                .authorType(post.getAuthorType())
                .authorId(post.getAuthorId())
                .content(post.getContent())
                .createdAt(post.getCreatedAt())
                .build();
    }

    @Transactional
    public CommentResponse addComment(Long postId, CreateCommentRequest request) {
        validateAuthor(request.getAuthorType(), request.getAuthorId());
        Post post = postRepository.findById(postId)
                .orElseThrow(() -> new ResourceNotFoundException("Post not found: " + postId));

        Comment parent = null;
        int depth = 1;
        if (request.getParentCommentId() != null) {
            parent = commentRepository.findById(request.getParentCommentId())
                    .orElseThrow(() -> new ResourceNotFoundException("Parent comment not found: " + request.getParentCommentId()));
            depth = parent.getDepthLevel() + 1;
        }

        redisGuardrailService.validateVerticalCap(depth);

        boolean botComment = request.getAuthorType() == AuthorType.BOT;
        if (botComment) {
            redisGuardrailService.validateAndReserveBotReplySlot(postId);
            if (request.getTargetHumanUserId() == null) {
                throw new IllegalArgumentException("targetHumanUserId is required for bot comments.");
            }
            redisGuardrailService.validateBotHumanCooldown(request.getAuthorId(), request.getTargetHumanUserId());
        }

        try {
            Comment comment = commentRepository.save(Comment.builder()
                    .post(post)
                    .parentComment(parent)
                    .authorType(request.getAuthorType())
                    .authorId(request.getAuthorId())
                    .content(request.getContent())
                    .depthLevel(depth)
                    .createdAt(LocalDateTime.now())
                    .build());

            if (botComment) {
                redisGuardrailService.incrementViralityScore(postId, InteractionType.BOT_REPLY);
                Long targetUserId = request.getTargetHumanUserId();
                String botName = botRepository.findById(request.getAuthorId()).map(Bot::getName).orElse("Bot");
                redisGuardrailService.handleBotNotification(targetUserId, botName + " replied to your post");
            } else {
                redisGuardrailService.incrementViralityScore(postId, InteractionType.HUMAN_COMMENT);
            }

            return CommentResponse.builder()
                    .id(comment.getId())
                    .postId(post.getId())
                    .parentCommentId(parent == null ? null : parent.getId())
                    .authorType(comment.getAuthorType())
                    .authorId(comment.getAuthorId())
                    .content(comment.getContent())
                    .depthLevel(comment.getDepthLevel())
                    .createdAt(comment.getCreatedAt())
                    .build();
        } catch (RuntimeException ex) {
            if (botComment) {
                redisGuardrailService.rollbackBotReplySlot(postId);
            }
            throw ex;
        }
    }

    @Transactional
    public LikeResponse likePost(Long postId) {
        Post post = postRepository.findById(postId)
                .orElseThrow(() -> new ResourceNotFoundException("Post not found: " + postId));
        long score = redisGuardrailService.incrementViralityScore(post.getId(), InteractionType.HUMAN_LIKE);
        return new LikeResponse("Post liked successfully", score);
    }

    private void validateAuthor(AuthorType authorType, Long authorId) {
        boolean exists = switch (authorType) {
            case USER -> userRepository.existsById(authorId);
            case BOT -> botRepository.existsById(authorId);
        };
        if (!exists) {
            throw new ResourceNotFoundException(authorType + " not found with id: " + authorId);
        }
    }
}
