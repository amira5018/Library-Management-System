package com.library.members.service;

import com.library.members.dto.LoginRequest;
import com.library.members.dto.MemberResponse;
import com.library.members.dto.RegisterRequest;
import com.library.members.dto.TokenResponse;
import com.library.members.entity.Member;
import com.library.members.entity.MemberStatus;
import com.library.members.entity.Role;
import com.library.members.repository.MemberRepository;
import com.library.shared.error.BusinessRuleException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Locale;

@Service
public class AuthService {

    static final String INVALID_CREDENTIALS = "Invalid email or password";
    static final String ACCOUNT_SUSPENDED = "Account is suspended";
    static final String EMAIL_TAKEN = "Email already registered";

    private final MemberRepository members;
    private final PasswordEncoder passwordEncoder;
    private final JwtEncoder jwtEncoder;
    private final Duration tokenLifetime;

    public AuthService(MemberRepository members,
                       PasswordEncoder passwordEncoder,
                       JwtEncoder jwtEncoder,
                       @Value("${jwt.expiry-minutes:60}") long expiryMinutes) {
        this.members = members;
        this.passwordEncoder = passwordEncoder;
        this.jwtEncoder = jwtEncoder;
        this.tokenLifetime = Duration.ofMinutes(expiryMinutes);
    }

    /** Registration always gives ROLE_MEMBER and ACTIVE. */
    public MemberResponse register(RegisterRequest request) {
        Member member = newMember(request.fullName(), request.email(), request.password(),
                request.phone(), Role.ROLE_MEMBER);
        return MemberResponse.from(save(member));
    }

    /** A wrong email and a wrong password give the same message. A suspended member cannot log in. */
    public TokenResponse login(LoginRequest request) {
        Member member = members.findByEmail(normalize(request.email()))
                .filter(m -> passwordEncoder.matches(request.password(), m.getPasswordHash()))
                .orElseThrow(() -> new BadCredentialsException(INVALID_CREDENTIALS));
        if (member.getStatus() != MemberStatus.ACTIVE) {
            throw new DisabledException(ACCOUNT_SUSPENDED);
        }
        return issueToken(member);
    }

    /** Called by AdminSeeder only. */
    public MemberResponse createAdmin(String fullName, String email, String rawPassword) {
        return MemberResponse.from(save(newMember(fullName, email, rawPassword, null, Role.ROLE_ADMIN)));
    }

    /** One place for the rules of a new account. */
    Member newMember(String fullName, String email, String rawPassword, String phone, Role role) {
        String normalized = normalize(email);
        if (members.existsByEmail(normalized)) {
            throw new BusinessRuleException(EMAIL_TAKEN);
        }
        Member m = new Member();
        m.setFullName(fullName.trim());
        m.setEmail(normalized);
        m.setPasswordHash(passwordEncoder.encode(rawPassword));
        m.setPhone(phone);
        m.setRole(role);
        m.setStatus(MemberStatus.ACTIVE);
        m.setCreatedAt(Instant.now());
        return m;
    }

    Member save(Member member) {
        try {
            return members.save(member);
        } catch (DuplicateKeyException e) {
            // Two registrations with the same email at the same time: the unique index stops the second one.
            throw new BusinessRuleException(EMAIL_TAKEN);
        }
    }

    private TokenResponse issueToken(Member member) {
        Instant now = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .subject(member.getId())
                .claim("email", member.getEmail())
                .claim("roles", List.of(member.getRole().name()))
                .issuedAt(now)
                .expiresAt(now.plus(tokenLifetime))
                .build();
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        String token = jwtEncoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
        return new TokenResponse(token, "Bearer", tokenLifetime.toSeconds());
    }

    static String normalize(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
