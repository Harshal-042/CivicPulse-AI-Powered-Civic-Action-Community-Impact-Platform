package com.civicpulse.complaint;

import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

public enum ComplaintStatus {
    SUBMITTED,
    UNDER_REVIEW,
    ACKNOWLEDGED,
    ASSIGNED,
    IN_PROGRESS,
    ON_HOLD,
    RESOLVED,
    CLOSED,
    REJECTED,
    REOPENED;

    private static final Map<ComplaintStatus, Set<ComplaintStatus>> ALLOWED = Map.of(
            SUBMITTED, EnumSet.of(UNDER_REVIEW, ACKNOWLEDGED, ASSIGNED, REJECTED),
            UNDER_REVIEW, EnumSet.of(ACKNOWLEDGED, ASSIGNED, REJECTED),
            ACKNOWLEDGED, EnumSet.of(ASSIGNED, IN_PROGRESS, ON_HOLD, REJECTED),
            ASSIGNED, EnumSet.of(IN_PROGRESS, ON_HOLD, RESOLVED, REJECTED),
            IN_PROGRESS, EnumSet.of(ON_HOLD, RESOLVED, REJECTED),
            ON_HOLD, EnumSet.of(IN_PROGRESS, ASSIGNED, RESOLVED, REJECTED),
            RESOLVED, EnumSet.of(CLOSED, IN_PROGRESS, REOPENED),
            CLOSED, EnumSet.of(REOPENED),
            REJECTED, EnumSet.of(REOPENED),
            REOPENED, EnumSet.of(UNDER_REVIEW, ACKNOWLEDGED, ASSIGNED, IN_PROGRESS)
    );

    public boolean canTransitionTo(ComplaintStatus target) {
        if (target == null || target == this) return false;
        return ALLOWED.getOrDefault(this, Set.of()).contains(target);
    }
}
