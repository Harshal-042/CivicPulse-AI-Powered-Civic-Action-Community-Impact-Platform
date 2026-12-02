package com.civicpulse.complaint;

import jakarta.validation.constraints.*;

import java.util.List;

public final class ComplaintDtos {
    private ComplaintDtos() {}

    public record AttachmentInput(
            @NotBlank String fileName,
            String originalName,
            String mimeType,
            Long sizeBytes
    ) {}

    public record CreateComplaintRequest(
            @NotNull Long categoryId,
            @NotBlank @Size(max = 200) String title,
            @NotBlank @Size(max = 2500) String description,
            @NotBlank @Size(max = 260) String addressText,
            @NotNull @DecimalMin("-90.0") @DecimalMax("90.0") Double latitude,
            @NotNull @DecimalMin("-180.0") @DecimalMax("180.0") Double longitude,
            PriorityLevel priority,
            List<AttachmentInput> attachmentFiles
    ) {}

    public record DuplicateCheckRequest(
            @NotBlank String title,
            String description,
            @NotNull Long categoryId,
            @NotNull Double latitude,
            @NotNull Double longitude
    ) {}

    public record UpdateStatusRequest(
            @NotNull ComplaintStatus status,
            String note,
            String resolutionNotes,
            AttachmentInput evidenceFile
    ) {}

    public record AssignOfficerRequest(
            @NotNull Long officerId,
            String note
    ) {}

    public record ReassignDepartmentRequest(
            @NotNull Long departmentId,
            String reason
    ) {}

    public record FeedbackRequest(
            @Min(1) @Max(5) int rating,
            @Size(max = 1000) String comment
    ) {}
}
