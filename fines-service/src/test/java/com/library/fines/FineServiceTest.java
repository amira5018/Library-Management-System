package com.library.fines;

import com.library.fines.dto.FineRequest;
import com.library.fines.dto.FineResponse;
import com.library.fines.entity.Fine;
import com.library.fines.entity.FineStatus;
import com.library.fines.repository.FineRepository;
import com.library.fines.service.FineService;
import com.library.shared.error.BusinessRuleException;
import com.library.shared.error.NotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class FineServiceTest {

    private FineRepository repo;
    private FineService service;

    @BeforeEach
    void setUp() {
        repo = mock(FineRepository.class);
        service = new FineService(repo);
        when(repo.save(any(Fine.class))).thenAnswer(inv -> inv.getArgument(0));
    }

    @Test
    void createCalculatesFineCorrectly() {
        FineResponse response = service.createFine(
                new FineRequest("loan1", "member1", 5)
        );

        ArgumentCaptor<Fine> saved = ArgumentCaptor.forClass(Fine.class);
        verify(repo).save(saved.capture());

        assertThat(saved.getValue().getAmount())
                .isEqualByComparingTo("2.50");
        assertThat(saved.getValue().getStatus()).isEqualTo(FineStatus.UNPAID);
        assertThat(saved.getValue().getCreatedAt()).isNotNull();
        assertThat(response.amount()).isEqualByComparingTo("2.50");
    }

    @Test
    void createDuplicateFineFails() {
        when(repo.existsByLoanId("loan1")).thenReturn(true);

        assertThatThrownBy(() ->
                service.createFine(new FineRequest("loan1", "member1", 5)))
                .isInstanceOf(BusinessRuleException.class);

        verify(repo, never()).save(any());
    }

    @Test
    void payUnpaidFineWorks() {
        Fine fine = fine("f1", FineStatus.UNPAID);
        when(repo.findById("f1")).thenReturn(Optional.of(fine));

        FineResponse response = service.payFine("f1");

        assertThat(response.status()).isEqualTo(FineStatus.PAID);
        assertThat(response.paidAt()).isNotNull();
        verify(repo).save(fine);
    }

    @Test
    void payingAlreadyPaidFineFails() {
        when(repo.findById("f1"))
                .thenReturn(Optional.of(fine("f1", FineStatus.PAID)));

        assertThatThrownBy(() -> service.payFine("f1"))
                .isInstanceOf(BusinessRuleException.class);

        verify(repo, never()).save(any());
    }

    @Test
    void waiveUnpaidFineWorks() {
        Fine fine = fine("f1", FineStatus.UNPAID);
        when(repo.findById("f1")).thenReturn(Optional.of(fine));

        FineResponse response = service.waiveFine("f1");

        assertThat(response.status()).isEqualTo(FineStatus.WAIVED);
        verify(repo).save(fine);
    }

    @Test
    void unpaidTotalIsCalculatedCorrectly() {
        when(repo.findByMemberIdAndStatus("member1", FineStatus.UNPAID))
                .thenReturn(List.of(
                        fineWithAmount("1.50"),
                        fineWithAmount("2.00")
                ));

        var response = service.getUnpaidTotal("member1");

        assertThat(response.memberId()).isEqualTo("member1");
        assertThat(response.unpaidTotal()).isEqualByComparingTo("3.50");
    }

    @Test
    void unknownFineIsNotFound() {
        when(repo.findById("missing")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getFine("missing"))
                .isInstanceOf(NotFoundException.class);
    }

    private Fine fine(String id, FineStatus status) {
        Fine fine = fineWithAmount("2.50");
        fine.setId(id);
        fine.setStatus(status);
        return fine;
    }

    private Fine fineWithAmount(String amount) {
        Fine fine = new Fine();
        fine.setMemberId("member1");
        fine.setAmount(new BigDecimal(amount));
        fine.setStatus(FineStatus.UNPAID);
        return fine;
    }
}