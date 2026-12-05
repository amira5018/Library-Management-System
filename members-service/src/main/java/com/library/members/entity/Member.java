package com.library.members.entity;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

@Document(collection = "members")
@Getter
@Setter
@NoArgsConstructor
public class Member {

    @Id
    private String id;

    private String fullName;

    /** C1: unique email. Stored in lower case. */
    @Indexed(unique = true)
    private String email;

    private String passwordHash;

    private String phone;

    private Role role;

    private MemberStatus status;

    private Instant createdAt;
}
