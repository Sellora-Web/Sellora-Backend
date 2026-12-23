package com.sellora.modules.user.service;

import com.sellora.modules.user.dto.UserDtos.StoreMembershipDto;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Reads store memberships without coupling user module directly to store module JPA entities.
 */
@Component
public class StoreMembershipReader {
    private final JdbcTemplate jdbcTemplate;

    public StoreMembershipReader(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public List<StoreMembershipDto> findByUserId(String userId) {
        String sql = """
                SELECT sm.store_id, s.name AS store_name, sm.member_role, sm.status
                FROM store_members sm
                JOIN stores s ON s.id = sm.store_id
                WHERE sm.user_id = ?
                ORDER BY sm.joined_at ASC
                """;
        return jdbcTemplate.query(sql, (rs, rowNum) -> new StoreMembershipDto(
                rs.getString("store_id"),
                rs.getString("store_name"),
                rs.getString("member_role"),
                rs.getString("status")
        ), userId);
    }

    public boolean hasActiveStoreAccess(String userId, String storeId) {
        String sql = """
                SELECT COUNT(*)
                FROM store_members
                WHERE user_id = ? AND store_id = ? AND status = 'active'
                """;
        Integer count = jdbcTemplate.queryForObject(sql, Integer.class, userId, storeId);
        return count != null && count > 0;
    }
}
