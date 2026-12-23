package com.sellora.modules.store.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;

import java.io.Serializable;
import java.time.Instant;
import java.util.Objects;

@Entity
@Table(name = "store_members")
@IdClass(StoreMemberEntity.StoreMemberId.class)
public class StoreMemberEntity {

    @Id
    @Column(name = "store_id", length = 64, nullable = false)
    private String storeId;

    @Id
    @Column(name = "user_id", length = 64, nullable = false)
    private String userId;

    @Column(name = "member_role", length = 20, nullable = false)
    private String memberRole;

    @Column(name = "status", length = 20, nullable = false)
    private String status;

    @Column(name = "joined_at", nullable = false)
    private Instant joinedAt;

    protected StoreMemberEntity() {
    }

    public StoreMemberEntity(String storeId, String userId, String memberRole, String status, Instant joinedAt) {
        this.storeId = storeId;
        this.userId = userId;
        this.memberRole = memberRole;
        this.status = status;
        this.joinedAt = joinedAt;
    }

    public String getStoreId() { return storeId; }
    public String getUserId() { return userId; }
    public String getMemberRole() { return memberRole; }
    public String getStatus() { return status; }
    public Instant getJoinedAt() { return joinedAt; }

    public void update(String memberRole, String status) {
        this.memberRole = memberRole;
        this.status = status;
    }

    public static class StoreMemberId implements Serializable {
        private String storeId;
        private String userId;

        public StoreMemberId() {
        }

        public StoreMemberId(String storeId, String userId) {
            this.storeId = storeId;
            this.userId = userId;
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (!(o instanceof StoreMemberId that)) return false;
            return Objects.equals(storeId, that.storeId) && Objects.equals(userId, that.userId);
        }

        @Override
        public int hashCode() {
            return Objects.hash(storeId, userId);
        }
    }
}
