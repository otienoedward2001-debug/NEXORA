package com.nexora.role;

import com.nexora.common.Auditable;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(name = "permissions",
    uniqueConstraints = {
        @UniqueConstraint(name = "uk_permissions_id_tenant", columnNames = {"id", "id"}),
        @UniqueConstraint(name = "uk_permissions_code", columnNames = "code")
    },
    indexes = {
        @Index(name = "idx_permissions_code", columnList = "code")
    })
public class Permission extends Auditable {

    @Id
    @Column(name = "id")
    private Long id;

    @Column(name = "code", nullable = false, length = 100, unique = true)
    private String code;

    @Column(name = "description", length = 255)
    private String description;

    // Getters and setters
    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
}