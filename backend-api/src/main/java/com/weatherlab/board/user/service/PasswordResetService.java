package com.weatherlab.board.user.service;

import com.weatherlab.board.user.dto.UserDtos.*;
import com.weatherlab.board.user.entity.UserEntity;
import com.weatherlab.board.user.repository.UserRepository;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PasswordResetService {

    private static final Logger log = LoggerFactory.getLogger(PasswordResetService.class);
    private static final long CODE_TTL_SECONDS = 10 * 60;
    private static final long TOKEN_TTL_SECONDS = 10 * 60;

    private final UserRepository userRepository;
    private final JavaMailSender mailSender;
    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();
    private final SecureRandom random = new SecureRandom();
    private final Map<String, ResetEntry> entries = new ConcurrentHashMap<>();

    private record ResetEntry(String code, Instant codeExpiresAt, String resetToken, Instant tokenExpiresAt, boolean verified) {}

    public PasswordResetService(UserRepository userRepository, JavaMailSender mailSender) {
        this.userRepository = userRepository;
        this.mailSender = mailSender;
    }

    public SimpleOkResponse sendCode(PasswordResetCodeRequest req) {
        String email = normalize(req.email());
        if (email == null) throw new IllegalArgumentException("email은(는) 필수입니다.");

        // 존재 여부를 직접 노출하지 않기 위해 항상 성공 응답
        userRepository.findByEmail(email).ifPresent(user -> {
            String code = String.format("%06d", random.nextInt(1_000_000));
            ResetEntry entry = new ResetEntry(code, Instant.now().plusSeconds(CODE_TTL_SECONDS), null, null, false);
            entries.put(email, entry);
            sendMail(email, code);
            log.info("Password reset code issued for {}", email);
        });

        return new SimpleOkResponse(1, "인증 코드를 확인해 주세요. (가입된 이메일인 경우 메일이 발송됩니다)");
    }

    public VerifyCodeResponse verifyCode(PasswordVerifyCodeRequest req) {
        String email = normalize(req.email());
        String code = normalize(req.code());
        if (email == null || code == null) throw new IllegalArgumentException("email과 code는 필수입니다.");

        ResetEntry entry = entries.get(email);
        if (entry == null || entry.codeExpiresAt().isBefore(Instant.now())) {
            throw new IllegalArgumentException("인증 코드가 만료되었거나 존재하지 않습니다.");
        }
        if (!entry.code().equals(code)) {
            throw new IllegalArgumentException("인증 코드가 올바르지 않습니다.");
        }

        String token = UUID.randomUUID().toString().replace("-", "");
        entries.put(email, new ResetEntry(entry.code(), entry.codeExpiresAt(), token, Instant.now().plusSeconds(TOKEN_TTL_SECONDS), true));
        return new VerifyCodeResponse(1, token);
    }

    @Transactional
    public SimpleOkResponse resetPassword(PasswordResetRequest req) {
        String email = normalize(req.email());
        String token = normalize(req.resetToken());
        String newPassword = req.newPassword() == null ? "" : req.newPassword();
        if (email == null || token == null) throw new IllegalArgumentException("email과 resetToken은 필수입니다.");
        if (newPassword.length() < 8) throw new IllegalArgumentException("비밀번호는 8자 이상이어야 합니다.");

        ResetEntry entry = entries.get(email);
        if (entry == null || !entry.verified() || entry.resetToken() == null || !entry.resetToken().equals(token)) {
            throw new IllegalArgumentException("비밀번호 재설정 토큰이 유효하지 않습니다.");
        }
        if (entry.tokenExpiresAt() == null || entry.tokenExpiresAt().isBefore(Instant.now())) {
            throw new IllegalArgumentException("비밀번호 재설정 토큰이 만료되었습니다.");
        }

        UserEntity user = userRepository.findByEmail(email)
            .orElseThrow(() -> new IllegalArgumentException("사용자를 찾을 수 없습니다."));
        user.setPasswordHash(passwordEncoder.encode(newPassword));
        userRepository.save(user);
        entries.remove(email);

        return new SimpleOkResponse(1, "비밀번호가 재설정되었습니다.");
    }

    private void sendMail(String email, String code) {
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setTo(email);
            message.setSubject("[WeatherLab] 비밀번호 재설정 인증 코드");
            message.setText("인증 코드: " + code + "\n\n10분 내에 입력해 주세요.");
            mailSender.send(message);
        } catch (Exception e) {
            // 메일 발송 실패 시에도 개발/테스트를 위해 로그에 남김
            log.warn("Password reset mail send failed for {}: {}", email, e.getMessage());
            log.info("Password reset code (fallback log) for {}: {}", email, code);
        }
    }

    private String normalize(String value) {
        if (value == null) return null;
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}