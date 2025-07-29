package com.amr.controller;

import com.amr.util.AppConstants;
import com.amr.security.UserPrincipal;
import com.amr.dto.requests.*;
import com.amr.entity.User;
import com.amr.dto.response.PostResponse;
import com.amr.dto.response.UserResponse;
import com.amr.security.JwtAuthorizationFilter;
import com.amr.service.PostService;
import com.amr.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import javax.validation.Valid;
import java.util.List;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
@Tag(name = "User Controller", description = "Handles user account operations")
public class UserController {

    private final UserService userService;
    private final PostService postService;
    private final JwtAuthorizationFilter.JwtTokenService jwtTokenService;
    private final AuthenticationManager authenticationManager;

    @Operation(summary = "Sign up a new user")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "User registered successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid input data")
    })
    @PostMapping("/signup")
    public ResponseEntity<?> signup(@RequestBody @Valid SignupDto signupDto) {
        User savedUser = userService.createNewUser(signupDto);
        return new ResponseEntity<>(savedUser, HttpStatus.CREATED);
    }
    @Operation(summary = "login user")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "User logged successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid input data")
    })
    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody @Valid LoginDto loginDto) {
        authenticationManager.authenticate(new UsernamePasswordAuthenticationToken(
                loginDto.getEmail(), loginDto.getPassword())
        );
        User loginUser = userService.getUserByEmail(loginDto.getEmail());
        UserPrincipal userPrincipal = new UserPrincipal(loginUser);
        HttpHeaders newHttpHeaders = new HttpHeaders();
        newHttpHeaders.add(AppConstants.TOKEN_HEADER, jwtTokenService.generateToken(userPrincipal));
        return new ResponseEntity<>(loginUser, newHttpHeaders, HttpStatus.OK);
    }

    @Operation(summary = "Get current user's profile")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "User profile returned"),
            @ApiResponse(responseCode = "403", description = "Unauthorized access")
    })
    @GetMapping("/profile")
    public ResponseEntity<?> showUserProfile(Authentication authentication) {
        User user = userService.getUserByEmail(authentication.getPrincipal().toString());
        return new ResponseEntity<>(user, HttpStatus.OK);
    }

    @Operation(summary = "Update user's personal info")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "User info updated successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid input data")
    })
    @PostMapping("/account/update/info")
    public ResponseEntity<?> updateUserInfo(@RequestBody @Valid UpdateUserInfoDto updateUserInfoDto) {
        User updatedUser = userService.updateUserInfo(updateUserInfoDto);
        return new ResponseEntity<>(updatedUser, HttpStatus.OK);
    }

    @Operation(summary = "Update user's email")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Email updated successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid email format or already in use")
    })
    @PostMapping("/account/update/email")
    public ResponseEntity<?> updateUserEmail(@RequestBody @Valid UpdateEmailDto updateEmailDto) {
        userService.updateEmail(updateEmailDto);
        return new ResponseEntity<>(HttpStatus.OK);
    }

    @Operation(summary = "Update user's password")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Password updated successfully"),
            @ApiResponse(responseCode = "400", description = "Password validation failed")
    })
    @PostMapping("/account/update/password")
    public ResponseEntity<?> updateUserPassword(@RequestBody @Valid UpdatePasswordDto updatePasswordDto) {
        userService.updatePassword(updatePasswordDto);
        return new ResponseEntity<>(HttpStatus.OK);
    }

    @Operation(summary = "Update user's profile photo")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Profile photo updated successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid file or upload failed")
    })
    @PostMapping("/account/update/profile-photo")
    public ResponseEntity<?> updateProfilePhoto(
            @Parameter(description = "Profile photo file") @RequestParam("profilePhoto") MultipartFile profilePhoto) {
        User updatedUser = userService.updateProfilePhoto(profilePhoto);
        return new ResponseEntity<>(updatedUser, HttpStatus.OK);
    }

    @Operation(summary = "Update user's cover photo")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Cover photo updated successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid file or upload failed")
    })
    @PostMapping("/account/update/cover-photo")
    public ResponseEntity<?> updateCoverPhoto(
            @Parameter(description = "Cover photo file") @RequestParam("coverPhoto") MultipartFile coverPhoto) {
        User updatedUser = userService.updateCoverPhoto(coverPhoto);
        return new ResponseEntity<>(updatedUser, HttpStatus.OK);
    }

    @PostMapping("/account/delete")
    @Operation(summary = "Delete user account")
    @ApiResponse(responseCode = "200", description = "User account deleted")
    public ResponseEntity<?> deleteUserAccount() {
        userService.deleteUserAccount();
        return new ResponseEntity<>(HttpStatus.OK);
    }

    @PostMapping("/account/follow/{userId}")
    @Operation(summary = "Follow another user")
    public ResponseEntity<?> followUser(
            @Parameter(description = "ID of the user to follow") @PathVariable("userId") Long userId) {
        userService.followUser(userId);
        return new ResponseEntity<>(HttpStatus.OK);
    }

    @PostMapping("/account/unfollow/{userId}")
    @Operation(summary = "Unfollow a user")
    public ResponseEntity<?> unfollowUser(
            @Parameter(description = "ID of the user to unfollow") @PathVariable("userId") Long userId) {
        userService.unfollowUser(userId);
        return new ResponseEntity<>(HttpStatus.OK);
    }

    @GetMapping("/users/{userId}/following")
    @Operation(summary = "Get users that a user is following")
    public ResponseEntity<?> getUserFollowingUsers(
            @Parameter(description = "User ID") @PathVariable("userId") Long userId,
            @Parameter(description = "Page number") @RequestParam("page") Integer page,
            @Parameter(description = "Page size") @RequestParam("size") Integer size) {
        page = page < 0 ? 0 : page - 1;
        size = size <= 0 ? 5 : size;
        List<UserResponse> followingList = userService.getFollowingUsersPaginate(userId, page, size);
        return new ResponseEntity<>(followingList, HttpStatus.OK);
    }

    @GetMapping("/users/{userId}/follower")
    @Operation(summary = "Get users that follow a user")
    public ResponseEntity<?> getUserFollowerUsers(
            @Parameter(description = "User ID") @PathVariable("userId") Long userId,
            @Parameter(description = "Page number") @RequestParam("page") Integer page,
            @Parameter(description = "Page size") @RequestParam("size") Integer size) {
        page = page < 0 ? 0 : page - 1;
        size = size <= 0 ? 5 : size;
        List<UserResponse> followerList = userService.getFollowerUsersPaginate(userId, page, size);
        return new ResponseEntity<>(followerList, HttpStatus.OK);
    }

    @GetMapping("/users/{userId}")
    @Operation(summary = "Get user by ID")
    public ResponseEntity<?> getUserById(
            @Parameter(description = "User ID") @PathVariable("userId") Long userId) {
        User authUser = userService.getAuthenticatedUser();
        User targetUser = userService.getUserById(userId);
        UserResponse userResponse = UserResponse.builder()
                .user(targetUser)
                .followedByAuthUser(targetUser.getFollowerUsers().contains(authUser))
                .build();
        return new ResponseEntity<>(userResponse, HttpStatus.OK);
    }

    @GetMapping("/users/{userId}/posts")
    @Operation(summary = "Get posts created by a user")
    public ResponseEntity<?> getUserPosts(
            @Parameter(description = "User ID") @PathVariable("userId") Long userId,
            @Parameter(description = "Page number") @RequestParam("page") Integer page,
            @Parameter(description = "Page size") @RequestParam("size") Integer size) {
        page = page < 0 ? 0 : page - 1;
        size = size <= 0 ? 5 : size;
        User targetUser = userService.getUserById(userId);
        List<PostResponse> userPosts = postService.getPostsByUserPaginate(targetUser, page, size);
        return new ResponseEntity<>(userPosts, HttpStatus.OK);
    }

    @GetMapping("/users/search")
    @Operation(summary = "Search users by name or email")
    public ResponseEntity<?> searchUser(
            @Parameter(description = "Search keyword") @RequestParam("key") String key,
            @Parameter(description = "Page number") @RequestParam("page") Integer page,
            @Parameter(description = "Page size") @RequestParam("size") Integer size) {
        page = page < 0 ? 0 : page - 1;
        size = size <= 0 ? 5 : size;
        List<UserResponse> userSearchResult = userService.getUserSearchResult(key, page, size);
        return new ResponseEntity<>(userSearchResult, HttpStatus.OK);
    }

    @PostMapping("/verify-email/{token}")
    @Operation(summary = "Verify user email")
    public ResponseEntity<?> verifyEmail(
            @Parameter(description = "Verification token") @PathVariable("token") String token) {
        userService.verifyEmail(token);
        return new ResponseEntity<>(HttpStatus.OK);
    }

    @PostMapping("/forgot-password")
    @Operation(summary = "Trigger forgot password email")
    public ResponseEntity<?> forgotPassword(
            @Parameter(description = "User email") @RequestParam("email") String email) {
        userService.forgotPassword(email);
        return new ResponseEntity<>(HttpStatus.OK);
    }

    @PostMapping("/reset-password/{token}")
    @Operation(summary = "Reset password using a token")
    public ResponseEntity<?> resetPassword(
            @RequestBody @Valid ResetPasswordDto resetPasswordDto,
            @Parameter(description = "Reset token") @PathVariable("token") String token) {
        userService.resetPassword(token, resetPasswordDto);
        return new ResponseEntity<>(HttpStatus.OK);
    }
}