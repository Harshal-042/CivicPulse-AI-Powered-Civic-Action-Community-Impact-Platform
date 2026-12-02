package com.civicpulse.routing;

import jakarta.persistence.*;

@Entity
@Table(name = "sla_policies")
public class SlaPolicy {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "category_id", nullable = false)
    private Long categoryId;

    @Column(nullable = false, length = 20)
    private String priority;

    @Column(name = "acknowledge_hours", nullable = false)
    private int acknowledgeHours;

    @Column(name = "resolve_hours", nullable = false)
    private int resolveHours;

    public Long getId() { return id; }
    public Long getCategoryId() { return categoryId; }
    public void setCategoryId(Long categoryId) { this.categoryId = categoryId; }
    public String getPriority() { return priority; }
    public void setPriority(String priority) { this.priority = priority; }
    public int getAcknowledgeHours() { return acknowledgeHours; }
    public void setAcknowledgeHours(int acknowledgeHours) { this.acknowledgeHours = acknowledgeHours; }
    public int getResolveHours() { return resolveHours; }
    public void setResolveHours(int resolveHours) { this.resolveHours = resolveHours; }
}
