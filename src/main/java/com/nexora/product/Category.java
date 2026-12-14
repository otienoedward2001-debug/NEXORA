package com.nexora.product;

import com.nexora.common.Auditable;
import com.nexora.tenant.Tenant;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(name = "categories",
    uniqueConstraints = {
        @UniqueConstraint(name = "uk_categories_id_tenant", columnNames = {"id", "tenant_id"}),
        @UniqueConstraint(name = "uk_categories_tenant_name", columnNames = {"tenant_id", "name"})
    },
    indexes = {
        @Index(name = "idx_categories_tenant", columnList = "tenant_id, id")
    })
public class Category extends Auditable {

    @Id
    @Column(name = "id")
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "tenant_id", nullable = false)
    private Tenant tenant;

    @Column(name = "name", nullable = false, length = 255)
    private String name;

    @Column(name = "description", length = 65535)
    private String description;

    @Column(name = "is_active", nullable = false)
    private Boolean isActive = true;

    // Getters and setters
    public Tenant getTenant() { return tenant; }
    public void setTenant(Tenant tenant) { this.tenant = tenant; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public Boolean getIsActive() { return isActive; }
    public void setIsActive(Boolean isActive) { this.isActive = isActive; }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
}