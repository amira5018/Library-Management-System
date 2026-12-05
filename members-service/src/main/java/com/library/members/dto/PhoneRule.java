package com.library.members.dto;

/** One phone rule for RegisterRequest and UpdateMemberRequest. */
final class PhoneRule {
    static final String REGEX = "^\\+?[0-9]{7,15}$";
    static final String MESSAGE = "must have 7 to 15 digits, with an optional leading +";

    private PhoneRule() {
    }
}
