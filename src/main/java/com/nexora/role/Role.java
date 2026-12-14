package com.nexora.role;

import com.nexora.common.Auditable;
import com.nexora.tenant.Tenant;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.util.List;

@Entity
@Table(name = "roles",
    uniqueConstraints = {
        @UniqueConstraint(name = "uk_roles_id_tenant", columnNames = {"id", "tenant_id"}),
        @UniqueConstraint(name = "uk_roles_tenant_name", columnNames = {"tenant_id", "name"})
    },
    indexes = {
        @Index(name = "idx_roles_tenant", columnList = "tenant_id, id")
    })
public class Role extends Auditable {

    @Id
    @Column(name = "id")
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "tenant_id", nullable = false)
    private Tenant tenant;

    @Column(name = "name", nullable = false, length = 100)
    private String name;

    @OneToMany(mappedBy = "role", fetch = FetchType.LAZY)
    private List<RolePermission> permissions;

    // Getters and setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Tenant getTenant() { return tenant; }
    public void setTenant(Tenant tenant) { this.tenant = tenant; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public List<RolePermission> getPermissions() { return permissions; }
    public void setPermissions(List<RolePermission> permissions) { this.permissions = permissions; }
}