package com.library.members;

import com.library.members.controller.AuthController;
import com.library.members.controller.MemberController;
import com.library.members.dto.LoginRequest;
import com.library.members.dto.MemberResponse;
import com.library.members.dto.RegisterRequest;
import com.library.members.dto.TokenResponse;
import com.library.members.dto.UpdateMemberRequest;
import com.library.members.entity.MemberStatus;
import com.library.members.entity.Role;
import com.library.members.service.AuthService;
import com.library.members.service.MemberService;
import com.library.shared.error.GlobalExceptionHandler;
import com.library.shared.response.ApiResponseAdvice;
import com.library.shared.response.PageResponse;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.Instant;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class MemberControllerTest {

    private final AuthService authService = mock(AuthService.class);
    private final MemberService memberService = mock(MemberService.class);

    private final MockMvc mvc = MockMvcBuilders.standaloneSetup(
                    new AuthController(authService),
                    new MemberController(memberService))
            .setControllerAdvice(new ApiResponseAdvice(), new GlobalExceptionHandler())
            .build();

    @Test
    void registerWithValidBodyReturns201() throws Exception {
        when(authService.register(any(RegisterRequest.class))).thenReturn(memberResponse());

        String json = """
                {"fullName":"Sara Ali","email":"sara@mail.com","password":"password123","phone":"+201001234567"}
                """;

        mvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.statusCode").value(201))
                .andExpect(jsonPath("$.message").value("Created"))
                .andExpect(jsonPath("$.data.id").value("m1"))
                .andExpect(jsonPath("$.error").isMap())
                .andExpect(jsonPath("$.error").isEmpty());
    }

    @Test
    void registerWithInvalidBodyReturns400AndDoesNotCallService() throws Exception {
        String bad = """
                {"fullName":"","email":"not-an-email","password":"short","phone":""}
                """;

        mvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bad))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.statusCode").value(400));

        verify(authService, never()).register(any(RegisterRequest.class));
    }

    @Test
    void loginWithValidBodyReturns200() throws Exception {
        when(authService.login(any(LoginRequest.class)))
                .thenReturn(new TokenResponse("tok", "Bearer", 3600));

        String json = """
                {"email":"sara@mail.com","password":"password123"}
                """;

        mvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statusCode").value(200))
                .andExpect(jsonPath("$.message").value("OK"))
                .andExpect(jsonPath("$.data.accessToken").value("tok"));
    }

    @Test
    void listMembersUsesDefaultPageAndSize20() throws Exception {
        when(memberService.list(0, 20))
                .thenReturn(new PageResponse<>(List.of(memberResponse()), 0, 20, 1));

        mvc.perform(get("/api/members"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statusCode").value(200))
                .andExpect(jsonPath("$.message").value("OK"))
                .andExpect(jsonPath("$.data.size").value(20))
                .andExpect(jsonPath("$.data.totalElements").value(1))
                .andExpect(jsonPath("$.data.content[0].id").value("m1"));
    }

    @Test
    void getMemberReturns200InsideApiResponse() throws Exception {
        when(memberService.get("m1")).thenReturn(memberResponse());

        mvc.perform(get("/api/members/m1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statusCode").value(200))
                .andExpect(jsonPath("$.message").value("OK"))
                .andExpect(jsonPath("$.data.id").value("m1"));
    }

    @Test
    void updateMemberReturns200InsideApiResponse() throws Exception {
        when(memberService.update(eq("m1"), any(UpdateMemberRequest.class))).thenReturn(memberResponse());

        String json = """
                {"fullName":"Sara Updated","phone":"+201001234567"}
                """;

        mvc.perform(put("/api/members/m1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statusCode").value(200))
                .andExpect(jsonPath("$.message").value("OK"))
                .andExpect(jsonPath("$.data.id").value("m1"));
    }

    @Test
    void updateStatusReturns200InsideApiResponse() throws Exception {
        MemberResponse suspended = new MemberResponse(
                "m1", "Sara Ali", "sara@mail.com", "+201001234567",
                Role.ROLE_MEMBER, MemberStatus.SUSPENDED, Instant.parse("2026-01-01T00:00:00Z"));
        when(memberService.updateStatus("m1", MemberStatus.SUSPENDED)).thenReturn(suspended);

        mvc.perform(patch("/api/members/m1/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"SUSPENDED\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statusCode").value(200))
                .andExpect(jsonPath("$.message").value("OK"))
                .andExpect(jsonPath("$.data.status").value("SUSPENDED"));
    }

    @Test
    void updateStatusWithNullStatusReturns400AndDoesNotCallService() throws Exception {
        mvc.perform(patch("/api/members/m1/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.statusCode").value(400));

        verify(memberService, never()).updateStatus(any(), any());
    }

    @Test
    void updateRoleReturns200InsideApiResponse() throws Exception {
        MemberResponse librarian = new MemberResponse(
                "m1", "Sara Ali", "sara@mail.com", "+201001234567",
                Role.ROLE_LIBRARIAN, MemberStatus.ACTIVE, Instant.parse("2026-01-01T00:00:00Z"));
        when(memberService.updateRole("m1", Role.ROLE_LIBRARIAN)).thenReturn(librarian);

        mvc.perform(patch("/api/members/m1/role")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"role\":\"ROLE_LIBRARIAN\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statusCode").value(200))
                .andExpect(jsonPath("$.message").value("OK"))
                .andExpect(jsonPath("$.data.role").value("ROLE_LIBRARIAN"));
    }

    private MemberResponse memberResponse() {
        return new MemberResponse(
                "m1", "Sara Ali", "sara@mail.com", "+201001234567",
                Role.ROLE_MEMBER, MemberStatus.ACTIVE, Instant.parse("2026-01-01T00:00:00Z"));
    }
}
