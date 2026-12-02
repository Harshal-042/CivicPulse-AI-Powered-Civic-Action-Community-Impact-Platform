package com.civicpulse.routing;

import com.civicpulse.complaint.Complaint;
import com.civicpulse.complaint.ComplaintRepository;
import com.civicpulse.complaint.ComplaintStatus;
import com.civicpulse.notification.NotificationService;
import com.civicpulse.security.UserRole;
import com.civicpulse.user.User;
import com.civicpulse.user.UserRepository;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Service
public class SlaMonitorService {

    private static final List<ComplaintStatus> TERMINAL = List.of(
            ComplaintStatus.RESOLVED, ComplaintStatus.CLOSED, ComplaintStatus.REJECTED
    );

    private final ComplaintRepository complaintRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;

    public SlaMonitorService(
            ComplaintRepository complaintRepository,
            UserRepository userRepository,
            NotificationService notificationService
    ) {
        this.complaintRepository = complaintRepository;
        this.userRepository = userRepository;
        this.notificationService = notificationService;
    }

    @Scheduled(fixedDelay = 60000)
    @Transactional
    public int checkAndMarkOverdueComplaints() {
        List<Complaint> expired = complaintRepository.findByOverdueFalseAndSlaDeadlineBeforeAndStatusNotIn(
                Instant.now(), TERMINAL
        );
        for (Complaint c : expired) {
            c.setOverdue(true);
            complaintRepository.save(c);
            if (c.getAssignedOfficerId() != null) {
                notificationService.notify(
                        c.getAssignedOfficerId(),
                        "SLA Overdue: " + c.getTrackingId(),
                        "Complaint \"" + c.getTitle() + "\" has exceeded its SLA resolution deadline.",
                        "SLA",
                        "complaint",
                        c.getId()
                );
            }
            if (c.getDepartmentId() != null) {
                List<User> supervisors = userRepository.findByDepartmentIdAndRoleInAndActiveTrue(
                        c.getDepartmentId(), List.of(UserRole.SUPERVISOR)
                );
                for (User sup : supervisors) {
                    notificationService.notify(
                            sup.getId(),
                            "SLA Breach Alert: " + c.getTrackingId(),
                            "Department complaint \"" + c.getTitle() + "\" is now overdue and requires escalation review.",
                            "SLA",
                            "complaint",
                            c.getId()
                    );
                }
            }
        }
        return expired.size();
    }
}
