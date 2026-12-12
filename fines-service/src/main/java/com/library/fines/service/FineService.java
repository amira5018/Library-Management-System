package com.library.fines.service;

import com.library.fines.dto.FineRequest;
import com.library.fines.dto.FineResponse;
import com.library.fines.dto.UnpaidTotalResponse;
import com.library.fines.entity.Fine;
import com.library.fines.entity.FineStatus;
import com.library.fines.repository.FineRepository;
import com.library.shared.error.BusinessRuleException;
import com.library.shared.error.NotFoundException;
import com.library.shared.response.PageResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class FineService {

    private static final BigDecimal FINE_RATE = new BigDecimal("0.50");

    private final FineRepository fineRepository;

    public FineResponse createFine(FineRequest request) {
        if (fineRepository.existsByLoanId(request.loanId())) {
            throw new BusinessRuleException("A fine already exists for this loan");
        }

        Fine fine = new Fine();
        fine.setLoanId(request.loanId());
        fine.setMemberId(request.memberId());
        fine.setAmount(FINE_RATE.multiply(BigDecimal.valueOf(request.daysOverdue())));
        fine.setStatus(FineStatus.UNPAID);
        fine.setCreatedAt(LocalDateTime.now());

        return FineResponse.from(fineRepository.save(fine));
    }

    public PageResponse<FineResponse> getFines(
            String memberId, FineStatus status, int page, int size) {

        PageRequest pageable = PageRequest.of(
                page,
                size,
                Sort.by(Sort.Direction.DESC, "createdAt")
        );

        Page<Fine> fines;

        if (memberId != null && status != null) {
            fines = fineRepository.findByMemberIdAndStatus(memberId, status, pageable);
        } else if (memberId != null) {
            fines = fineRepository.findByMemberId(memberId, pageable);
        } else if (status != null) {
            fines = fineRepository.findByStatus(status, pageable);
        } else {
            fines = fineRepository.findAll(pageable);
        }

        return new PageResponse<>(
                fines.getContent().stream().map(FineResponse::from).toList(),
                fines.getNumber(),
                fines.getSize(),
                fines.getTotalElements()
        );
    }

    public FineResponse getFine(String id) {
        return FineResponse.from(findFine(id));
    }

    public UnpaidTotalResponse getUnpaidTotal(String memberId) {
        BigDecimal total = fineRepository
                .findByMemberIdAndStatus(memberId, FineStatus.UNPAID)
                .stream()
                .map(Fine::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        return new UnpaidTotalResponse(memberId, total);
    }

    public FineResponse payFine(String id) {
        Fine fine = findFine(id);
        ensureUnpaid(fine);

        fine.setStatus(FineStatus.PAID);
        fine.setPaidAt(LocalDateTime.now());

        return FineResponse.from(fineRepository.save(fine));
    }

    public FineResponse waiveFine(String id) {
        Fine fine = findFine(id);
        ensureUnpaid(fine);

        fine.setStatus(FineStatus.WAIVED);

        return FineResponse.from(fineRepository.save(fine));
    }

    private Fine findFine(String id) {
        return fineRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Fine not found: " + id));
    }

    private void ensureUnpaid(Fine fine) {
        if (fine.getStatus() != FineStatus.UNPAID) {
            throw new BusinessRuleException("Only unpaid fines can be paid or waived");
        }
    }
}
