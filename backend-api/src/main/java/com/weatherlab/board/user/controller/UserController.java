package com.weatherlab.board.user.controller;

import com.weatherlab.board.user.dto.UserDtos.*;
import com.weatherlab.board.user.service.PasswordResetService;
import com.weatherlab.board.user.service.UserService;
import java.util.Map;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/users")
public class UserController {

    private final UserService userService;
    private final PasswordResetService passwordResetService;

    public UserController(UserService userService, PasswordResetService passwordResetService) {
        this.userService = userService;
        this.passwordResetService = passwordResetService;
    }

    @GetMapping
    public UserListResponse listUsers(
        @RequestParam(name = "_id", required = false) Long id,
        @RequestParam(required = false) String email,
        @RequestParam(required = false) String name,
        @RequestParam(required = false) String phone,
        @RequestParam(required = false) String type,
        @RequestParam(required = false) String address,
        @RequestParam(required = false) String custom,
        @RequestParam(defaultValue = "1") int page,
        @RequestParam(defaultValue = "10") int limit,
        @RequestParam(required = false) String sort
    ) {
        return userService.listUsers(id, email, name, phone, type, address, custom, page, limit, sort);
    }

    @GetMapping("/name")
    public Map<String, Object> getByName(
        @RequestParam String name,
        @RequestParam(required = false) String email
    ) {
        return userService.getByName(name, email);
    }

    @GetMapping("/email")
    public Map<String, Object> getByEmail(@RequestParam String email) {
        return userService.getByEmail(email);
    }

    @PostMapping
    public UserItemResponse signup(@RequestBody SignupRequest request) {
        return userService.signup(request);
    }

    @PostMapping("/signup/oauth")
    public UserItemResponse signupOAuth(@RequestBody OAuthSignupRequest request) {
        return userService.signupOAuth(request);
    }

    @PostMapping("/login")
    public UserItemResponse login(
        @RequestParam(required = false, defaultValue = "1d") String expiresIn,
        @RequestBody LoginRequest request
    ) {
        return userService.login(request, expiresIn);
    }

    @PostMapping("/login/with")
    public Map<String, Object> loginWith(@RequestBody LoginWithRequest request) {
        return userService.loginWith(request);
    }

    @PostMapping("/login/google")
    public UserItemResponse loginWithGoogle(@RequestBody GoogleLoginRequest request) {
        return userService.loginWithGoogle(request);
    }

    @PostMapping("/password/reset-code")
    public SimpleOkResponse sendPasswordResetCode(@RequestBody PasswordResetCodeRequest request) {
        return passwordResetService.sendCode(request);
    }

    @PostMapping("/password/verify-code")
    public VerifyCodeResponse verifyPasswordResetCode(@RequestBody PasswordVerifyCodeRequest request) {
        return passwordResetService.verifyCode(request);
    }

    @PostMapping("/password/reset")
    public SimpleOkResponse resetPassword(@RequestBody PasswordResetRequest request) {
        return passwordResetService.resetPassword(request);
    }
}