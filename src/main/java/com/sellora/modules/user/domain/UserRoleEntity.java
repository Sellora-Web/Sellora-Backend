package com.sellora.modules.user.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;

import java.io.Serializable;
import java.time.Instant;
import java.util.Objects;

@Entity
@Table(name = "user_roles")
@IdClass(UserRoleEntity.UserRoleId.class)
public class UserRoleEntity {

    @Id
    @Column(name = "user_id", length = 64, nullable = false)
    private String userId;

    @Id
    @Column(name = "role", length = 20, nullable = false)
    private String role;

    @Column(name = "granted_at", nullable = false)
    private Instant grantedAt;

    protected UserRoleEntity() {
    }

    public UserRoleEntity(String userId, String role, Instant grantedAt) {
        this.userId = userId;
        this.role = role;
        this.grantedAt = grantedAt;
    }

    public String getUserId() { return userId; }
    public String getRole() { return role; }
    public Instant getGrantedAt() { return grantedAt; }

    public static class UserRoleId implements Serializable {
        private String userId;
        private String role;

        public UserRoleId() {
        }

        public UserRoleId(String userId, String role) {
            this.userId = userId;
            this.role = role;
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (!(o instanceof UserRoleId that)) return false;
            return Objects.equals(userId, that.userId) && Objects.equals(role, that.role);
        }

        @Override
        public int hashCode() {
            return Objects.hash(userId, role);
        }
    }
}
