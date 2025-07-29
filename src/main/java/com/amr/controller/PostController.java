package com.amr.controller;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.amr.entity.Comment;
import com.amr.entity.Post;
import com.amr.entity.User;
import com.amr.dto.response.CommentResponse;
import com.amr.dto.requests.TagDto;
import com.amr.entity.Tag;
import com.amr.exception.EmptyPostException;
import com.amr.dto.response.PostResponse;
import com.amr.service.CommentService;
import com.amr.service.PostService;
import com.amr.service.TagService;
import com.amr.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Optional;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
@io.swagger.v3.oas.annotations.tags.Tag(name = "Post", description = "Operations related to posts")
public class PostController {

    private final PostService postService;
    private final CommentService commentService;
    private final UserService userService;
    private final TagService tagService;

    @Operation(summary = "Create new post", description = "Creates a new post with optional content, image, and tags")
    @ApiResponse(responseCode = "201", description = "Post created successfully")
    @PostMapping("/posts/create")
    public ResponseEntity<?> createNewPost(
            @Parameter(description = "Text content of the post") @RequestParam(value = "content", required = false) Optional<String> content,
            @Parameter(description = "Image file to attach") @RequestParam(name = "postPhoto", required = false) Optional<MultipartFile> postPhoto,
            @Parameter(description = "Comma-separated tags in JSON format") @RequestParam(name = "postTags", required = false) Optional<String> postTags)
            throws JsonProcessingException {

        if ((content.isEmpty() || content.get().length() <= 0) &&
                (postPhoto.isEmpty() || postPhoto.get().getSize() <= 0)) {
            throw new EmptyPostException();
        }

        ObjectMapper mapper = new ObjectMapper();
        String contentToAdd = content.isEmpty() ? null : content.get();
        MultipartFile postPhotoToAdd = postPhoto.isEmpty() ? null : postPhoto.get();
        List<TagDto> postTagsToAdd = postTags.isEmpty() ? null :
                mapper.readValue(postTags.get(), new TypeReference<>() {});

        Post createdPost = postService.createNewPost(contentToAdd, postPhotoToAdd, postTagsToAdd);
        return new ResponseEntity<>(createdPost, HttpStatus.CREATED);
    }

    @Operation(summary = "Update post", description = "Updates an existing post by ID with new content, image, or tags")
    @ApiResponse(responseCode = "200", description = "Post updated successfully")
    @PostMapping("/posts/{postId}/update")
    public ResponseEntity<?> updatePost(
            @Parameter(description = "ID of the post to update") @PathVariable("postId") Long postId,
            @Parameter(description = "Updated content") @RequestParam(value = "content", required = false) Optional<String> content,
            @Parameter(description = "New post photo") @RequestParam(name = "postPhoto", required = false) Optional<MultipartFile> postPhoto,
            @Parameter(description = "Updated tags in JSON format") @RequestParam(name = "postTags", required = false) Optional<String> postTags)
            throws JsonProcessingException {

        if ((content.isEmpty() || content.get().length() <= 0) &&
                (postPhoto.isEmpty() || postPhoto.get().getSize() <= 0)) {
            throw new EmptyPostException();
        }

        ObjectMapper mapper = new ObjectMapper();
        String contentToAdd = content.isEmpty() ? null : content.get();
        MultipartFile postImageToAdd = postPhoto.isEmpty() ? null : postPhoto.get();
        List<TagDto> postTagsToAdd = postTags.isEmpty() ? null :
                mapper.readValue(postTags.get(), new TypeReference<>() {});

        Post updatePost = postService.updatePost(postId, contentToAdd, postImageToAdd, postTagsToAdd);
        return new ResponseEntity<>(updatePost, HttpStatus.OK);
    }

    @Operation(summary = "Delete post", description = "Deletes a post by ID")
    @ApiResponse(responseCode = "200", description = "Post deleted successfully")
    @PostMapping("/posts/{postId}/delete")
    public ResponseEntity<?> deletePost(
            @Parameter(description = "ID of the post to delete") @PathVariable("postId") Long postId) {

        postService.deletePost(postId);
        return new ResponseEntity<>(HttpStatus.OK);
    }

    @Operation(summary = "Delete post photo", description = "Deletes only the photo of a specific post")
    @ApiResponse(responseCode = "200", description = "Post photo deleted successfully")
    @PostMapping("/posts/{postId}/photo/delete")
    public ResponseEntity<?> deletePostPhoto(
            @Parameter(description = "ID of the post to update") @PathVariable("postId") Long postId) {

        postService.deletePostPhoto(postId);
        return new ResponseEntity<>(HttpStatus.OK);
    }

    @Operation(summary = "Get post by ID", description = "Retrieves post details by its ID")
    @ApiResponse(responseCode = "200", description = "Post retrieved successfully")
    @GetMapping("/posts/{postId}")
    public ResponseEntity<?> getPostById(
            @Parameter(description = "ID of the post to retrieve") @PathVariable("postId") Long postId) {

        PostResponse foundPostResponse = postService.getPostResponseById(postId);
        return new ResponseEntity<>(foundPostResponse, HttpStatus.OK);
    }

    @Operation(summary = "Get post likes", description = "Retrieves a paginated list of users who liked the post")
    @ApiResponse(responseCode = "200", description = "Post likes retrieved successfully")
    @GetMapping("/posts/{postId}/likes")
    public ResponseEntity<?> getPostLikes(
            @Parameter(description = "ID of the post") @PathVariable("postId") Long postId,
            @Parameter(description = "Page number (starting from 1)") @RequestParam("page") Integer page,
            @Parameter(description = "Page size") @RequestParam("size") Integer size) {

        page = page < 0 ? 0 : page - 1;
        size = size <= 0 ? 5 : size;
        Post targetPost = postService.getPostById(postId);
        List<User> postLikerList = userService.getLikesByPostPaginate(targetPost, page, size);
        return new ResponseEntity<>(postLikerList, HttpStatus.OK);
    }

    @Operation(summary = "Get post shares", description = "Retrieves a paginated list of post shares")
    @ApiResponse(responseCode = "200", description = "Post shares retrieved successfully")
    @GetMapping("/posts/{postId}/shares")
    public ResponseEntity<?> getPostShares(
            @Parameter(description = "ID of the post") @PathVariable("postId") Long postId,
            @Parameter(description = "Page number (starting from 1)") @RequestParam("page") Integer page,
            @Parameter(description = "Page size") @RequestParam("size") Integer size) {

        page = page < 0 ? 0 : page - 1;
        size = size <= 0 ? 5 : size;
        Post sharedPost = postService.getPostById(postId);
        List<PostResponse> foundPostShares = postService.getPostSharesPaginate(sharedPost, page, size);
        return new ResponseEntity<>(foundPostShares, HttpStatus.OK);
    }

    @Operation(summary = "Like a post")
    @ApiResponse(responseCode = "200", description = "Post liked successfully")
    @PostMapping("/posts/{postId}/like")
    public ResponseEntity<?> likePost(@PathVariable("postId") Long postId) {
        postService.likePost(postId);
        return new ResponseEntity<>(HttpStatus.OK);
    }

    @Operation(summary = "Unlike a post")
    @ApiResponse(responseCode = "200", description = "Post unliked successfully")
    @PostMapping("/posts/{postId}/unlike")
    public ResponseEntity<?> unlikePost(@PathVariable("postId") Long postId) {
        postService.unlikePost(postId);
        return new ResponseEntity<>(HttpStatus.OK);
    }

    @Operation(summary = "Get comments for a post with pagination")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Comments fetched successfully")
    })
    @GetMapping("/posts/{postId}/comments")
    public ResponseEntity<?> getPostComments(
            @Parameter(description = "ID of the post") @PathVariable("postId") Long postId,
            @Parameter(description = "Page number") @RequestParam("page") Integer page,
            @Parameter(description = "Size of the page") @RequestParam("size") Integer size) {
        page = page < 0 ? 0 : page-1;
        size = size <= 0 ? 5 : size;
        Post targetPost = postService.getPostById(postId);
        List<CommentResponse> postCommentResponseList = commentService.getPostCommentsPaginate(targetPost, page, size);
        return new ResponseEntity<>(postCommentResponseList, HttpStatus.OK);
    }

    @Operation(summary = "Create a comment for a post")
    @ApiResponse(responseCode = "200", description = "Comment created successfully")
    @PostMapping("/posts/{postId}/comments/create")
    public ResponseEntity<?> createPostComment(
            @PathVariable("postId") Long postId,
            @RequestParam(value = "content") String content) {
        Comment savedComment = postService.createPostComment(postId, content);
        CommentResponse commentResponse = CommentResponse.builder()
                .comment(savedComment)
                .likedByAuthUser(false)
                .build();
        return new ResponseEntity<>(commentResponse, HttpStatus.OK);
    }

    @Operation(summary = "Update a comment for a post")
    @ApiResponse(responseCode = "200", description = "Comment updated successfully")
    @PostMapping("/posts/{postId}/comments/{commentId}/update")
    public ResponseEntity<?> updatePostComment(
            @PathVariable("commentId") Long commentId,
            @PathVariable("postId") Long postId,
            @RequestParam(value = "content") String content) {
        Comment savedComment = postService.updatePostComment(commentId, postId, content);
        return new ResponseEntity<>(savedComment, HttpStatus.OK);
    }

    @Operation(summary = "Delete a comment from a post")
    @ApiResponse(responseCode = "200", description = "Comment deleted successfully")
    @PostMapping("/posts/{postId}/comments/{commentId}/delete")
    public ResponseEntity<?> deletePostComment(
            @PathVariable("commentId") Long commentId,
            @PathVariable("postId") Long postId) {
        postService.deletePostComment(commentId, postId);
        return new ResponseEntity<>(HttpStatus.OK);
    }

    @Operation(summary = "Like a comment")
    @ApiResponse(responseCode = "200", description = "Comment liked successfully")
    @PostMapping("/posts/comments/{commentId}/like")
    public ResponseEntity<?> likePostComment(@PathVariable("commentId") Long commentId) {
        commentService.likeComment(commentId);
        return new ResponseEntity<>(HttpStatus.OK);
    }

    @Operation(summary = "Unlike a comment")
    @ApiResponse(responseCode = "200", description = "Comment unliked successfully")
    @PostMapping("/posts/comments/{commentId}/unlike")
    public ResponseEntity<?> unlikePostComment(@PathVariable("commentId") Long commentId) {
        commentService.unlikeComment(commentId);
        return new ResponseEntity<>(HttpStatus.OK);
    }

    @Operation(summary = "Get users who liked a comment (paginated)")
    @ApiResponse(responseCode = "200", description = "List of users retrieved")
    @GetMapping("/posts/comments/{commentId}/likes")
    public ResponseEntity<?> getCommentLikeList(
            @PathVariable("commentId") Long commentId,
            @RequestParam("page") Integer page,
            @RequestParam("size") Integer size) {
        page = page < 0 ? 0 : page-1;
        size = size <= 0 ? 5 : size;
        Comment targetComment = commentService.getCommentById(commentId);
        List<User> commentLikes = userService.getLikesByCommentPaginate(targetComment, page, size);
        return new ResponseEntity<>(commentLikes, HttpStatus.OK);
    }

    @Operation(summary = "Create a post share")
    @ApiResponse(responseCode = "200", description = "Post shared successfully")
    @PostMapping("/posts/{postId}/share/create")
    public ResponseEntity<?> createPostShare(
            @PathVariable("postId") Long postId,
            @RequestParam(value = "content", required = false) Optional<String> content) {
        String contentToAdd = content.isEmpty() ? null : content.get();
        Post postShare = postService.createPostShare(contentToAdd, postId);
        return new ResponseEntity<>(postShare, HttpStatus.OK);
    }

    @Operation(summary = "Update a post share")
    @ApiResponse(responseCode = "200", description = "Post share updated successfully")
    @PostMapping("/posts/{postShareId}/share/update")
    public ResponseEntity<?> updatePostShare(
            @PathVariable("postShareId") Long postShareId,
            @RequestParam(value = "content", required = false) Optional<String> content) {
        String contentToAdd = content.isEmpty() ? null : content.get();
        Post updatedPostShare = postService.updatePostShare(contentToAdd, postShareId);
        return new ResponseEntity<>(updatedPostShare, HttpStatus.OK);
    }

    @Operation(summary = "Delete a post share")
    @ApiResponse(responseCode = "200", description = "Post share deleted successfully")
    @PostMapping("/posts/{postShareId}/share/delete")
    public ResponseEntity<?> deletePostShare(@PathVariable("postShareId") Long postShareId) {
        postService.deletePostShare(postShareId);
        return new ResponseEntity<>(HttpStatus.OK);
    }

    @Operation(summary = "Get posts by tag with pagination")
    @ApiResponse(responseCode = "200", description = "Tagged posts retrieved successfully")
    @GetMapping("/posts/tags/{tagName}")
    public ResponseEntity<?> getPostsByTag(
            @PathVariable("tagName") String tagName,
            @RequestParam("page") Integer page,
            @RequestParam("size") Integer size) {
        page = page < 0 ? 0 : page-1;
        size = size <= 0 ? 5 : size;
        Tag targetTag = tagService.getTagByName(tagName);
        List<PostResponse> taggedPosts = postService.getPostByTagPaginate(targetTag, page, size);
        return new ResponseEntity<>(taggedPosts, HttpStatus.OK);
    }
}