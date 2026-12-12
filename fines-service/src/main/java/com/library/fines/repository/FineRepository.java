package com.library.fines.repository;

import com.library.fines.entity.Fine;
import com.library.fines.entity.FineStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface FineRepository extends MongoRepository<Fine, String> {

    boolean existsByLoanId(String loanId);

    Page<Fine> findByMemberId(String memberId, Pageable pageable);

    Page<Fine> findByMemberIdAndStatus(
            String memberId, FineStatus status, Pageable pageable);

    Page<Fine> findByStatus(FineStatus status, Pageable pageable);

    List<Fine> findByMemberIdAndStatus(String memberId, FineStatus status);
}
