package com.project.cyberassistant.user.service;

import com.project.cyberassistant.common.exception.DuplicateResourceException;
import com.project.cyberassistant.common.exception.UnauthorizedException;
import com.project.cyberassistant.document.processor.Sha256ChecksumService;
import com.project.cyberassistant.security.jwt.JwtTokenProvider;
import com.project.cyberassistant.user.dto.AuthResponse;
import com.project.cyberassistant.user.dto.LoginRequest;
import com.project.cyberassistant.user.dto.RegisterRequest;
import com.project.cyberassistant.user.dto.UserProfileDto;
import com.project.cyberassistant.user.entity.RefreshToken;
import com.project.cyberassistant.user.entity.Role;
import com.project.cyberassistant.user.entity.User;
import com.project.cyberassistant.user.repository.RefreshTokenRepository;
import com.project.cyberassistant.user.repository.UserRepository;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtTokenProvider jwtTokenProvider;
    private final Sha256ChecksumService checksumService;

    public AuthService(
            UserRepository userRepository,
            RefreshTokenRepository refreshTokenRepository,
            PasswordEncoder passwordEncoder,
            AuthenticationManager authenticationManager,
            JwtTokenProvider jwtTokenProvider,
            Sha256ChecksumService checksumService
    ) {
        this.userRepository = userRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.jwtTokenProvider = jwtTokenProvider;
        this.checksumService = checksumService;
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        String normalizedEmail = request.email().trim().toLowerCase();
        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new DuplicateResourceException("An account with this email address already exists");
        }

        String lang = (request.preferredLanguage() != null && !request.preferredLanguage().isBlank())
                ? request.preferredLanguage().toLowerCase()
                : "en";

        User user = new User(
                request.fullName().trim(),
                normalizedEmail,
                passwordEncoder.encode(request.password()),
                Role.ROLE_USER,
                lang
        );
        user = userRepository.save(user);
        return issueTokenPair(user);
    }

    @Transactional
    public AuthResponse login(LoginRequest request) {
        String normalizedEmail = request.email().trim().toLowerCase();
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(normalizedEmail, request.password())
        );

        User user = userRepository.findByEmailIgnoreCase(normalizedEmail)
                .orElseThrow(() -> new UnauthorizedException("Invalid email or password"));
        if (!user.isEnabled()) {
            throw new UnauthorizedException("Account is disabled");
        }
        return issueTokenPair(user);
    }

    @Transactional
    public AuthResponse refresh(String rawRefreshToken) {
        String tokenHash = checksumService.computeStringSha256(rawRefreshToken);
        RefreshToken stored = refreshTokenRepository.findByTokenHash(tokenHash)
                .orElseThrow(() -> new UnauthorizedException("Invalid refresh token"));

        if (stored.isRevoked() || stored.getExpiresAt().isBefore(Instant.now())) {
            throw new UnauthorizedException("Refresh token has expired or been revoked");
        }

        User user = stored.getUser();
        if (!user.isEnabled()) {
            throw new UnauthorizedException("Account is disabled");
        }

        // Rotate refresh token: revoke consumed token and issue a fresh pair
        stored.setRevoked(true);
        refreshTokenRepository.save(stored);
        return issueTokenPair(user);
    }

    @Transactional
    public void logout(String rawRefreshToken) {
        String tokenHash = checksumService.computeStringSha256(rawRefreshToken);
        refreshTokenRepository.findByTokenHash(tokenHash).ifPresent(token -> {
            token.setRevoked(true);
            refreshTokenRepository.save(token);
        });
    }

    private AuthResponse issueTokenPair(User user) {
        String accessToken = jwtTokenProvider.generateAccessToken(user);
        String rawRefreshToken = jwtTokenProvider.generateOpaqueRefreshToken();
        String refreshHash = checksumService.computeStringSha256(rawRefreshToken);
        Instant refreshExpiry = Instant.now().plusSeconds(jwtTokenProvider.getRefreshTokenExpirationSeconds());

        refreshTokenRepository.save(new RefreshToken(user, refreshHash, refreshExpiry));

        return new AuthResponse(
                accessToken,
                rawRefreshToken,
                "Bearer",
                jwtTokenProvider.getAccessTokenExpirationSeconds(),
                UserProfileDto.from(user)
        );
    }
}
