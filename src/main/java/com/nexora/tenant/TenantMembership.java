package com.nexora.tenant;

import com.nexora.common.Auditable;
import com.nexora.role.Role;
import com.nexora.user.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.LocalDateTime;

@Entity
@Table(name = "tenant_memberships",
    uniqueConstraints = {
        @UniqueConstraint(name = "uk_memberships_user_tenant", columnNames = {"user_id", "tenant_id"}),
        @UniqueConstraint(name = "uk_memberships_id_tenant", columnNames = {"id", "tenant_id"})
    },
    indexes = {
        @Index(name = "idx_memberships_tenant_user", columnList = "tenant_id, user_id"),
        @Index(name = "idx_memberships_user_tenant", columnList = "user_id, tenant_id"),
        @Index(name = "idx_memberships_tenant_status", columnList = "tenant_id, status"),
        @Index(name = "idx_memberships_user_status", columnList = "user_id, status")
    })
public class TenantMembership extends Auditable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(optional = false)
    @JoinColumn(name = "tenant_id", nullable = false)
    private Tenant tenant;

    @ManyToOne(optional = false)
    @JoinColumn(name = "role_id", nullable = false)
    private Role role;

    @Column(name = "status", nullable = false, length = 20)
    private String status = "active";

    @Column(name = "joined_at", nullable = false)
    private LocalDateTime joinedAt;

    @Column(name = "last_accessed_at")
    private LocalDateTime lastAccessedAt;

    @Column(name = "invited_by_user_id")
    private Long invitedByUserId;

    @Column(name = "invitation_token", length = 255)
    private String invitationToken;

    @Column(name = "invitation_expires_at")
    private LocalDateTime invitationExpiresAt;

    // Getters and setters
    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }

    public Tenant getTenant() { return tenant; }
    public void setTenant(Tenant tenant) { this.tenant = tenant; }

    public Role getRole() { return role; }
    public void setRole(Role role) { this.role = role; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public LocalDateTime getJoinedAt() { return joinedAt; }
    public void setJoinedAt(LocalDateTime joinedAt) { this.joinedAt = joinedAt; }

    public LocalDateTime getLastAccessedAt() { return lastAccessedAt; }
    public void setLastAccessedAt(LocalDateTime lastAccessedAt) { this.lastAccessedAt = lastAccessedAt; }

    public Long getInvitedByUserId() { return invitedByUserId; }
    public void setInvitedByUserId(Long invitedByUserId) { this.invitedByUserId = invitedByUserId; }

    public String getInvitationToken() { return invitationToken; }
    public void setInvitationToken(String invitationToken) { this.invitationToken = invitationToken; }

    public LocalDateTime getInvitationExpiresAt() { return invitationExpiresAt; }
    public void setInvitationExpiresAt(LocalDateTime invitationExpiresAt) { this.invitationExpiresAt = invitationExpiresAt; }

    public boolean isActive() {
        return "active".equals(status);
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
}