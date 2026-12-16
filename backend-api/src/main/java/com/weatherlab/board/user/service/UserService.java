package com.weatherlab.board.user.service;

import com.weatherlab.board.user.dto.UserDtos.*;
import com.weatherlab.board.user.entity.UserEntity;
import com.weatherlab.board.user.repository.UserRepository;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class UserService {

    private static final DateTimeFormatter ISO = DateTimeFormatter.ISO_INSTANT;

    private final UserRepository userRepository;
    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    public UserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public UserListResponse listUsers(Long id, String email, String name, String phone, String type,
                                      String address, String custom, int page, int limit, String sort) {
        int safePage = Math.max(page, 1);
        int safeLimit = Math.min(Math.max(limit, 1), 100);
        Pageable pageable = PageRequest.of(safePage - 1, safeLimit, resolveSort(sort));

        String emailFilter = blankToNull(email);
        String nameFilter = blankToNull(name);
        String phoneFilter = blankToNull(phone);
        String typeFilter = blankToNull(type);
        String addressFilter = blankToNull(address);
        // "custom" is accepted by API but not mapped to a specific column in this implementation.

        Page<UserEntity> result = userRepository.search(id, emailFilter, nameFilter, phoneFilter, typeFilter, addressFilter, pageable);
        List<UserResponse> items = result.getContent().stream().map(u -> toResponse(u, null)).toList();
        return new UserListResponse(1, items, new PaginationDto(safePage, safeLimit, result.getTotalElements(), result.getTotalPages()));
    }

    public Map<String, Object> getByName(String name, String email) {
        String n = blankToNull(name);
        if (n == null) throw new IllegalArgumentException("name은 필수입니다.");
        UserEntity user = userRepository.findByName(n)
            .orElseThrow(() -> new IllegalArgumentException("사용자를 찾을 수 없습니다."));
        if (email != null && !email.isBlank() && !user.getEmail().equalsIgnoreCase(email.trim())) {
            throw new IllegalArgumentException("사용자를 찾을 수 없습니다.");
        }
        return Map.of("ok", 1, "item", toResponse(user, null));
    }

    public Map<String, Object> getByEmail(String email) {
        String e = blankToNull(email);
        if (e == null) throw new IllegalArgumentException("email은 필수입니다.");
        UserEntity user = userRepository.findByEmail(e)
            .orElseThrow(() -> new IllegalArgumentException("사용자를 찾을 수 없습니다."));
        return Map.of("ok", 1, "item", toResponse(user, null));
    }

    @Transactional
    public UserItemResponse signup(SignupRequest req) {
        String email = requireText(req.email(), "email");
        String password = requireText(req.password(), "password");
        String name = requireText(req.name(), "name");
        if (password.length() < 8) throw new IllegalArgumentException("password는 8자 이상이어야 합니다.");
        if (userRepository.existsByEmail(email)) throw new IllegalArgumentException("이미 등록된 이메일입니다.");

        UserEntity user = new UserEntity();
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(password));
        user.setName(name);
        user.setPhone(blankToNull(req.phone()));
        user.setAddress(blankToNull(req.address()));
        user.setImage(blankToNull(req.image()));
        user.setExtra(req.extra());
        user.setType("user");
        user.setLoginType("email");

        UserEntity saved = userRepository.save(user);
        return new UserItemResponse(1, toResponse(saved, issueToken()));
    }

    @Transactional
    public UserItemResponse signupOAuth(OAuthSignupRequest req) {
        String email = requireText(req.email(), "email");
        String name = requireText(req.name(), "name");
        if (userRepository.existsByEmail(email)) {
            UserEntity existing = userRepository.findByEmail(email).orElseThrow();
            if (req.loginType() != null && !req.loginType().isBlank()) existing.setLoginType(req.loginType());
            if (req.image() != null && !req.image().isBlank()) existing.setImage(req.image());
            if (req.extra() != null) existing.setExtra(req.extra());
            return new UserItemResponse(1, toResponse(existing, issueToken()));
        }
        UserEntity user = new UserEntity();
        user.setEmail(email);
        user.setName(name);
        user.setType("user");
        user.setLoginType(blankToNull(req.loginType()) != null ? req.loginType() : "oauth");
        user.setImage(blankToNull(req.image()));
        user.setExtra(req.extra());
        UserEntity saved = userRepository.save(user);
        return new UserItemResponse(1, toResponse(saved, issueToken()));
    }

    public UserItemResponse login(LoginRequest req, String expiresIn) {
        String email = requireText(req.email(), "email");
        String password = requireText(req.password(), "password");
        UserEntity user = userRepository.findByEmail(email)
            .orElseThrow(() -> new IllegalArgumentException("이메일 또는 비밀번호가 올바르지 않습니다."));
        if (user.getPasswordHash() == null || !passwordEncoder.matches(password, user.getPasswordHash())) {
            throw new IllegalArgumentException("이메일 또는 비밀번호가 올바르지 않습니다.");
        }
        return new UserItemResponse(1, toResponse(user, issueToken()));
    }

    public Map<String, Object> loginWith(LoginWithRequest req) {
        String providerAccountId = requireText(req.providerAccountId(), "providerAccountId");
        // 실제 소셜 연동 테이블이 없으므로 providerAccountId를 email처럼 조회 시도
        return userRepository.findByEmail(providerAccountId)
            .<Map<String, Object>>map(u -> Map.of("ok", 1, "item", toResponse(u, issueToken())))
            .orElseGet(() -> Map.of("ok", 0, "message", "연결된 사용자를 찾을 수 없습니다.", "providerAccountId", providerAccountId));
    }

    private UserResponse toResponse(UserEntity u, TokenDto token) {
        return new UserResponse(
            u.getId(),
            u.getEmail(),
            u.getName(),
            u.getType(),
            u.getLoginType(),
            u.getPhone(),
            u.getAddress(),
            u.getImage(),
            u.getExtra(),
            u.getCreatedAtUtc() != null ? ISO.format(u.getCreatedAtUtc()) : null,
            u.getUpdatedAtUtc() != null ? ISO.format(u.getUpdatedAtUtc()) : null,
            u.getNotifications(),
            token
        );
    }

    @Transactional
    public UserItemResponse loginWithGoogle(GoogleLoginRequest req) {
        String credential = requireText(req.credential(), "credential");
        Map<String, Object> payload = decodeJwtPayload(credential);

        String email = stringValue(payload.get("email"));
        String name = stringValue(payload.get("name"));
        String picture = stringValue(payload.get("picture"));
        String sub = stringValue(payload.get("sub"));

        if (email == null || email.isBlank()) {
            throw new IllegalArgumentException("Google 계정 이메일을 확인할 수 없습니다.");
        }
        if (name == null || name.isBlank()) {
            name = email.split("@")[0];
        }

        UserEntity user = userRepository.findByEmail(email).orElseGet(UserEntity::new);
        boolean isNew = (user.getId() == null);
        user.setEmail(email);
        user.setName(name);
        if (isNew) {
            user.setType("user");
        }
        user.setLoginType("google");
        if (picture != null && !picture.isBlank()) {
            user.setImage(picture);
        }
        Map<String, Object> extra = user.getExtra();
        if (sub != null && !sub.isBlank()) {
            extra = new java.util.LinkedHashMap<>(extra);
            extra.put("googleSub", sub);
            user.setExtra(extra);
        }

        UserEntity saved = userRepository.save(user);
        return new UserItemResponse(1, toResponse(saved, issueToken()));
    }

    private Map<String, Object> decodeJwtPayload(String jwt) {
        try {
            String[] parts = jwt.split("\\.");
            if (parts.length < 2) throw new IllegalArgumentException("잘못된 Google credential 형식입니다.");
            byte[] decoded = java.util.Base64.getUrlDecoder().decode(parts[1]);
            String json = new String(decoded, java.nio.charset.StandardCharsets.UTF_8);
            return new com.fasterxml.jackson.databind.ObjectMapper().readValue(
                json, new com.fasterxml.jackson.core.type.TypeReference<Map<String, Object>>() {}
            );
        } catch (IllegalArgumentException e) {
            throw e;
        } catch (Exception e) {
            throw new IllegalArgumentException("Google credential을 처리할 수 없습니다.");
        }
    }

    private String stringValue(Object value) {
        return value == null ? null : String.valueOf(value);
    }

    private TokenDto issueToken() {
        // 계약 호환용 토큰 발급(간단한 랜덤 토큰). 실제 JWT 검증이 필요하면 확장.
        return new TokenDto(UUID.randomUUID().toString().replace("-", ""), UUID.randomUUID().toString().replace("-", ""));
    }

    private Sort resolveSort(String sort) {
        if (sort == null || sort.isBlank()) return Sort.by(Sort.Direction.DESC, "id");
        String s = sort.trim();
        Sort.Direction direction = Sort.Direction.ASC;
        if (s.startsWith("-")) {
            direction = Sort.Direction.DESC;
            s = s.substring(1);
        } else if (s.startsWith("+")) {
            s = s.substring(1);
        }
        // 허용 필드만 매핑
        String property = switch (s) {
            case "id", "_id" -> "id";
            case "email" -> "email";
            case "name" -> "name";
            case "createdAt" -> "createdAtUtc";
            case "updatedAt" -> "updatedAtUtc";
            default -> "id";
        };
        return Sort.by(direction, property);
    }

    private String requireText(String value, String field) {
        if (value == null || value.isBlank()) throw new IllegalArgumentException(field + "은(는) 필수입니다.");
        return value.trim();
    }

    private String blankToNull(String value) {
        return (value == null || value.isBlank()) ? null : value.trim();
    }
}