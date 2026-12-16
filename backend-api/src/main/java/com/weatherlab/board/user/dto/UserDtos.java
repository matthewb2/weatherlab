package com.weatherlab.board.user.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.Map;

public class UserDtos {

    public record TokenDto(String accessToken, String refreshToken) {}

    public record UserResponse(
        @JsonProperty("_id") Long id,
        String email,
        String name,
        String type,
        String loginType,
        String phone,
        String address,
        String image,
        Map<String, Object> extra,
        String createdAt,
        String updatedAt,
        int notifications,
        TokenDto token
    ) {}

    public record PaginationDto(int page, int limit, long total, int totalPages) {}

    public record UserListResponse(int ok, java.util.List<UserResponse> item, PaginationDto pagination) {}

    public record UserItemResponse(int ok, UserResponse item) {}

    public record SignupRequest(
        String email,
        String password,
        String name,
        String phone,
        String address,
        String image,
        Map<String, Object> extra
    ) {}

    public record LoginRequest(String email, String password) {}

    public record OAuthSignupRequest(
        String loginType,
        String email,
        String name,
        String image,
        Map<String, Object> extra
    ) {}

    public record LoginWithRequest(String providerAccountId) {}

    public record PasswordResetCodeRequest(String email) {}
    public record PasswordVerifyCodeRequest(String email, String code) {}
    public record PasswordResetRequest(String email, String resetToken, String newPassword) {}
    public record SimpleOkResponse(int ok, String message) {}
    public record VerifyCodeResponse(int ok, String resetToken) {}
    public record GoogleLoginRequest(String credential) {}
}