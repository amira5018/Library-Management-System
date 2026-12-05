package com.library.members;

import com.library.members.dto.LoginRequest;
import com.library.members.dto.MemberResponse;
import com.library.members.dto.RegisterRequest;
import com.library.members.dto.TokenResponse;
import com.library.members.entity.Member;
import com.library.members.entity.MemberStatus;
import com.library.members.entity.Role;
import com.library.members.repository.MemberRepository;
import com.library.members.service.AuthService;
import com.library.shared.error.BusinessRuleException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AuthServiceTest {

    private MemberRepository repo;
    private JwtEncoder jwtEncoder;
    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder(4); // low cost: fast tests
    private AuthService service;

    @BeforeEach
    void setUp() {
        repo = mock(MemberRepository.class);
        jwtEncoder = mock(JwtEncoder.class);
        service = new AuthService(repo, passwordEncoder, jwtEncoder, 60);
        when(repo.save(any(Member.class))).thenAnswer(inv -> {
            Member m = inv.getArgument(0);
            m.setId("m1");
            return m;
        });
    }

    @Test
    void registerMakesActiveMemberAndStoresBcryptHash() {
        MemberResponse res = service.register(
                new RegisterRequest("Sara Ali", "  Sara@Mail.com ", "password123", "+201001234567"));

        ArgumentCaptor<Member> saved = ArgumentCaptor.forClass(Member.class);
        verify(repo).save(saved.capture());
        Member m = saved.getValue();
        assertThat(m.getEmail()).isEqualTo("sara@mail.com");
        assertThat(m.getRole()).isEqualTo(Role.ROLE_MEMBER);
        assertThat(m.getStatus()).isEqualTo(MemberStatus.ACTIVE);
        assertThat(m.getPasswordHash()).isNotEqualTo("password123").startsWith("$2");
        assertThat(passwordEncoder.matches("password123", m.getPasswordHash())).isTrue();
        assertThat(res.id()).isEqualTo("m1");
    }

    /** C1: the same email two times gives 409. */
    @Test
    void registerWithTakenEmailFails() {
        when(repo.existsByEmail("sara@mail.com")).thenReturn(true);

        assertThatThrownBy(() -> service.register(
                new RegisterRequest("Sara", "sara@mail.com", "password123", null)))
                .isInstanceOf(BusinessRuleException.class);
        verify(repo, never()).save(any());
    }

    @Test
    void loginWithWrongPasswordFails() {
        when(repo.findByEmail("sara@mail.com")).thenReturn(Optional.of(member(MemberStatus.ACTIVE)));

        assertThatThrownBy(() -> service.login(new LoginRequest("sara@mail.com", "wrong-pass")))
                .isInstanceOf(BadCredentialsException.class)
                .hasMessage("Invalid email or password");
    }

    @Test
    void loginWithUnknownEmailGivesSameMessage() {
        when(repo.findByEmail("nobody@mail.com")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.login(new LoginRequest("nobody@mail.com", "password123")))
                .isInstanceOf(BadCredentialsException.class)
                .hasMessage("Invalid email or password");
    }

    @Test
    void suspendedMemberCannotLogIn() {
        when(repo.findByEmail("sara@mail.com")).thenReturn(Optional.of(member(MemberStatus.SUSPENDED)));

        assertThatThrownBy(() -> service.login(new LoginRequest("sara@mail.com", "password123")))
                .isInstanceOf(DisabledException.class);
    }

    @Test
    void loginIssuesTokenWithSubEmailAndRoles() {
        when(repo.findByEmail("sara@mail.com")).thenReturn(Optional.of(member(MemberStatus.ACTIVE)));
        when(jwtEncoder.encode(any())).thenReturn(
                Jwt.withTokenValue("token-value").header("alg", "HS256").claim("sub", "m1").build());

        TokenResponse res = service.login(new LoginRequest("Sara@mail.com", "password123"));

        ArgumentCaptor<JwtEncoderParameters> params = ArgumentCaptor.forClass(JwtEncoderParameters.class);
        verify(jwtEncoder).encode(params.capture());
        var claims = params.getValue().getClaims();
        assertThat(claims.getSubject()).isEqualTo("m1");
        assertThat((String) claims.getClaim("email")).isEqualTo("sara@mail.com");
        assertThat((List<String>) claims.getClaim("roles")).containsExactly("ROLE_MEMBER");
        assertThat(res.accessToken()).isEqualTo("token-value");
        assertThat(res.tokenType()).isEqualTo("Bearer");
        assertThat(res.expiresIn()).isEqualTo(3600);
    }

    private Member member(MemberStatus status) {
        Member m = new Member();
        m.setId("m1");
        m.setEmail("sara@mail.com");
        m.setPasswordHash(passwordEncoder.encode("password123"));
        m.setRole(Role.ROLE_MEMBER);
        m.setStatus(status);
        return m;
    }
}
