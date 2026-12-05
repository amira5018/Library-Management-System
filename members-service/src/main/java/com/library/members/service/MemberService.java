package com.library.members.service;

import com.library.members.dto.MemberResponse;
import com.library.members.dto.UpdateMemberRequest;
import com.library.members.entity.Member;
import com.library.members.entity.MemberStatus;
import com.library.members.entity.Role;
import com.library.members.repository.MemberRepository;
import com.library.shared.error.NotFoundException;
import com.library.shared.response.PageResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

@Service
public class MemberService {

    static final int MAX_PAGE_SIZE = 100;

    private final MemberRepository members;

    public MemberService(MemberRepository members) {
        this.members = members;
    }

    public PageResponse<MemberResponse> list(int page, int size) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.clamp(size, 1, MAX_PAGE_SIZE);
        Page<Member> result = members.findAll(PageRequest.of(safePage, safeSize, Sort.by("createdAt")));
        return new PageResponse<>(
                result.getContent().stream().map(MemberResponse::from).toList(),
                result.getNumber(), result.getSize(), result.getTotalElements());
    }

    public MemberResponse get(String id) {
        return MemberResponse.from(find(id));
    }

    public MemberResponse update(String id, UpdateMemberRequest request) {
        Member m = find(id);
        m.setFullName(request.fullName().trim());
        m.setPhone(request.phone());
        return MemberResponse.from(members.save(m));
    }

    /** No delete for members: suspend instead. A suspension has an effect at the next login. */
    public MemberResponse updateStatus(String id, MemberStatus status) {
        Member m = find(id);
        m.setStatus(status);
        return MemberResponse.from(members.save(m));
    }

    /** An admin makes a librarian with this. A role change has an effect at the next login. */
    public MemberResponse updateRole(String id, Role role) {
        Member m = find(id);
        m.setRole(role);
        return MemberResponse.from(members.save(m));
    }

    private Member find(String id) {
        return members.findById(id).orElseThrow(() -> new NotFoundException("Member not found"));
    }
}
