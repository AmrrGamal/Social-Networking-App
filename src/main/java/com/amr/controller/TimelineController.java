package com.amr.controller;

import com.amr.entity.Tag;
import com.amr.service.PostService;
import com.amr.service.TagService;
import com.amr.dto.response.PostResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import java.util.List;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
@io.swagger.v3.oas.annotations.tags.Tag(name = "Timeline", description = "Timeline operations including posts and tags")
public class TimelineController {

    private final PostService postService;
    private final TagService tagService;

    @Operation(summary = "Get timeline posts", description = "Fetches a paginated list of timeline posts for the authenticated user")
    @ApiResponse(responseCode = "200", description = "Timeline posts retrieved successfully")
    @GetMapping("/")
    public ResponseEntity<?> getTimelinePosts(
            @Parameter(description = "Page number (starting from 1)") @RequestParam("page") Integer page,
            @Parameter(description = "Page size") @RequestParam("size") Integer size) {

        page = page < 0 ? 0 : page - 1;
        size = size <= 0 ? 5 : size;
        List<PostResponse> timelinePosts = postService.getTimelinePostsPaginate(page, size);
        return new ResponseEntity<>(timelinePosts, HttpStatus.OK);
    }

    @Operation(summary = "Get timeline tags", description = "Fetches all tags used in the timeline")
    @ApiResponse(responseCode = "200", description = "Tags retrieved successfully")
    @GetMapping("/tags")
    public ResponseEntity<?> getTimelineTags() {
        List<Tag> timelineTags = tagService.getTimelineTags();
        return new ResponseEntity<>(timelineTags, HttpStatus.OK);
    }
}
