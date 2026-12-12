package com.library.fines.entity;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Document(collection = "fines")
@Getter
@Setter
@NoArgsConstructor
public class Fine {

    @Id
    private String id;

    @Indexed(unique = true)
    private String loanId;

    private String memberId;

    private BigDecimal amount;

    private FineStatus status;

    private LocalDateTime createdAt;

    private LocalDateTime paidAt;
}
