package com.civicpulse.security;

public enum UserRole {
    CITIZEN,
    VOLUNTEER,
    ORGANIZATION_MEMBER,
    DEPARTMENT_OFFICER,
    SUPERVISOR,
    ADMIN;

    public boolean isSelfRegistrable() {
        return this == CITIZEN || this == VOLUNTEER || this == ORGANIZATION_MEMBER;
    }
}
