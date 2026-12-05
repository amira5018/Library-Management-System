package com.library.members;

import com.library.members.dto.MemberResponse;
import com.library.members.dto.UpdateMemberRequest;
import com.library.members.entity.Member;
import com.library.members.entity.MemberStatus;
import com.library.members.entity.Role;
import com.library.members.repository.MemberRepository;
import com.library.members.service.MemberService;
import com.library.shared.error.NotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class MemberServiceTest {

    private MemberRepository repo;
    private MemberService service;

    @BeforeEach
    void setUp() {
        repo = mock(MemberRepository.class);
        service = new MemberService(repo);
        when(repo.save(any(Member.class))).thenAnswer(inv -> inv.getArgument(0));
    }

    @Test
    void unknownIdGivesNotFound() {
        when(repo.findById("x")).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.get("x")).isInstanceOf(NotFoundException.class);
    }

    @Test
    void responseNeverContainsPasswordHash() {
        when(repo.findById("m1")).thenReturn(Optional.of(member()));
        MemberResponse res = service.get("m1");
        assertThat(res.toString()).doesNotContain("$2a$hash");
    }

    @Test
    void updateChangesNameAndPhoneOnly() {
        when(repo.findById("m1")).thenReturn(Optional.of(member()));
        MemberResponse res = service.update("m1", new UpdateMemberRequest("New Name", "+201000000000"));
        assertThat(res.fullName()).isEqualTo("New Name");
        assertThat(res.phone()).isEqualTo("+201000000000");
        assertThat(res.email()).isEqualTo("sara@mail.com");
        assertThat(res.role()).isEqualTo(Role.ROLE_MEMBER);
    }

    @Test
    void suspendSetsStatus() {
        when(repo.findById("m1")).thenReturn(Optional.of(member()));
        assertThat(service.updateStatus("m1", MemberStatus.SUSPENDED).status()).isEqualTo(MemberStatus.SUSPENDED);
    }

    @Test
    void adminCanMakeLibrarian() {
        when(repo.findById("m1")).thenReturn(Optional.of(member()));
        assertThat(service.updateRole("m1", Role.ROLE_LIBRARIAN).role()).isEqualTo(Role.ROLE_LIBRARIAN);
    }

    @Test
    void listClampsPageSize() {
        when(repo.findAll(any(Pageable.class))).thenAnswer(inv -> {
            Pageable p = inv.getArgument(0);
            assertThat(p.getPageSize()).isEqualTo(100);
            return new PageImpl<>(List.of(member()), PageRequest.of(0, 100), 1);
        });
        var page = service.list(-3, 5000);
        assertThat(page.page()).isZero();
        assertThat(page.totalElements()).isEqualTo(1);
        assertThat(page.content()).hasSize(1);
    }

    private Member member() {
        Member m = new Member();
        m.setId("m1");
        m.setFullName("Sara");
        m.setEmail("sara@mail.com");
        m.setPasswordHash("$2a$hash");
        m.setRole(Role.ROLE_MEMBER);
        m.setStatus(MemberStatus.ACTIVE);
        return m;
    }
}
