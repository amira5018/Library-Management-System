package com.library.loans.service;

import com.library.loans.clients.BooksClient;
import com.library.loans.clients.FinesClient;
import com.library.loans.clients.MembersClient;
import com.library.loans.dto.LoanRequest;
import com.library.loans.dto.LoanResponse;
import com.library.loans.entity.Loan;
import com.library.loans.entity.LoanStatus;
import com.library.loans.repository.LoanRepository;
import com.library.shared.error.BusinessRuleException;
import com.library.shared.error.NotFoundException;
import com.library.shared.response.ApiResponse;
import com.library.shared.response.PageResponse;
import feign.FeignException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class LoanService {
    // busines rules & clients
    private static final Set<String> STAFF_ROLES = Set.of("ROLE_ADMIN", "ROLE_LIBRARIAN");

    static final int MAX_ACTIVE_LOANS = 5;
    static final int LOAN_PERIOD_DAYS = 14;
    static final int MAX_RENEWALS  = 2;
    static final int MAX_PAGE_SIZE = 100;

    private final LoanRepository loanRepository;
    private final MembersClient membersClient;
    private final BooksClient booksClient;
    private final FinesClient finesClient;


    public LoanResponse borrow(LoanRequest req) {
        String memberId = req.memberId().trim();
        String bookId   = req.bookId().trim();
        LocalDate today = LocalDate.now();

        ApiResponse<MembersClient.MemberSummary> memberRes = membersClient.getMember(memberId);
        MembersClient.MemberSummary member = memberRes == null ? null : memberRes.data();

        if (member == null || !"ACTIVE".equals(member.status()))
            throw new BusinessRuleException("Member not found or not active");

        if(loanRepository.countByMemberIdAndStatus(memberId, LoanStatus.ACTIVE) >= MAX_ACTIVE_LOANS)
            throw new BusinessRuleException("Member has reached maximum active loans of " + MAX_ACTIVE_LOANS);

        if(loanRepository.existsByMemberIdAndBookIdAndStatus(memberId, bookId, LoanStatus.ACTIVE))
            throw new BusinessRuleException("Member already has loan for this book");

        if (loanRepository.existsByMemberIdAndStatusAndDueDateBefore(memberId, LoanStatus.ACTIVE, today))
            throw new BusinessRuleException("Member has an overdue loan");

        ApiResponse<FinesClient.UnpaidTotal> unpaidRes = finesClient.getUnpaidTotal(memberId);
        FinesClient.UnpaidTotal unpaid = unpaidRes == null ? null : unpaidRes.data();
        if(unpaid != null && unpaid.unpaidTotal() != null && unpaid.unpaidTotal().compareTo(BigDecimal.ZERO) > 0)
            throw new BusinessRuleException("Member has unpaid fines");

        booksClient.checkout(bookId);

        Loan loan = new Loan();
        loan.setMemberId(memberId);
        loan.setBookId(bookId);
        loan.setLoanDate(today);
        loan.setDueDate(today.plusDays(LOAN_PERIOD_DAYS));
        loan.setReturnDate(null);
        loan.setStatus(LoanStatus.ACTIVE);
        loan.setRenewalCount(0);

        try {
            return LoanResponse.from(loanRepository.save(loan));
        } catch (RuntimeException e) {
            // lw drb error hnrg3 elktab wla kanna 3mlna 7aga
            booksClient.returnBook(bookId);
            throw e;
        }
    }

    public LoanResponse returnLoan(String id) {
        Loan loan = findLoanById(id);

        if(loan.getStatus() != LoanStatus.ACTIVE)
            throw new BusinessRuleException("Loan is not active");

        LocalDate today = LocalDate.now();
        if(today.isAfter(loan.getDueDate())) {
            long daysOverdue = ChronoUnit.DAYS.between(loan.getDueDate(), today);
            try {
                FinesClient.FineRequest fineReq = new FinesClient.FineRequest(loan.getId(), loan.getMemberId(), daysOverdue);
                finesClient.createFine(fineReq);
                // will give error if there is already a fine on the user (a conflict belbalady)
            } catch(FeignException.Conflict ignored) {}
        }

        booksClient.returnBook(loan.getBookId());
        loan.setReturnDate(today);
        loan.setStatus(LoanStatus.RETURNED);
        return LoanResponse.from(loanRepository.save(loan));
    }

    public LoanResponse renewLoan(String id, Authentication auth) {
        Loan loan = findLoanById(id);
        if(!isOwner(loan, auth) && !isStaff(auth))
            throw new AccessDeniedException("You are not authorized to renew this loan");

        if(loan.getStatus() != LoanStatus.ACTIVE)
            throw new BusinessRuleException("You can only renew active loans");

        if(loan.getRenewalCount() >= MAX_RENEWALS)
            throw new BusinessRuleException("You have reached the maximum number of renewals for this loan");

        if(loan.getDueDate().isBefore(LocalDate.now()))
            throw new BusinessRuleException("The loan is already overdue");

        loan.setDueDate(loan.getDueDate().plusDays(LOAN_PERIOD_DAYS));
        loan.setRenewalCount(loan.getRenewalCount() + 1);

        return LoanResponse.from(loanRepository.save(loan));
    }

    public LoanResponse get(String id, Authentication auth) {
        Loan loan = findLoanById(id);

        if(!isStaff(auth) && !isOwner(loan, auth))
            throw new AccessDeniedException("You are not authorized to view this loan");

        return LoanResponse.from(loan);
    }

    public PageResponse<LoanResponse> getAll(
            String memberId,
            LoanStatus status,
            Boolean isOverdue,
            int page,
            int size,
            Authentication auth
    ) {
        String effectiveMemberId = (memberId == null || memberId.isBlank()) ? null : memberId.trim();
        if(!isStaff(auth)) {
            if(effectiveMemberId != null && !effectiveMemberId.equals(auth.getName()))
                throw new AccessDeniedException("You are not authorized to view this loan");
            effectiveMemberId = auth.getName();
        }

        Pageable pageable = PageRequest.of(
                Math.max(page, 0),
                Math.clamp(size, 1, MAX_PAGE_SIZE),
                Sort.by(Sort.Direction.DESC, "dueDate")
        );

        Page<Loan> result = loanRepository.search(
                effectiveMemberId,
                status,
                isOverdue,
                LocalDate.now(),
                pageable

        );

        return new PageResponse<>(
                result.getContent().stream().map(LoanResponse::from).toList(),
                result.getNumber(),
                result.getSize(),
                result.getTotalElements()
        );
    }

    private Loan findLoanById(String id) {
        return loanRepository.findById(id).orElseThrow(() -> new NotFoundException("Loan not found"));
    }

    private boolean isStaff(Authentication auth) {
        return auth != null && auth.getAuthorities().stream().anyMatch(a -> STAFF_ROLES.contains(a.getAuthority()));
    }

    private boolean isOwner(Loan loan, Authentication auth) {
        return auth != null && auth.getName() != null && auth.getName().equals(loan.getMemberId());
    }
}
