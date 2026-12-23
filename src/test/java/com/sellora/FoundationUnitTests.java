package com.sellora;

import com.sellora.common.GeoUtils;
import com.sellora.common.IdGenerator;
import com.sellora.config.JwtProperties;
import com.sellora.config.JwtService;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FoundationUnitTests {

    @Test
    void idGeneratorUsesPrefixAndUniqueValues() {
        String id1 = IdGenerator.nextId("usr");
        String id2 = IdGenerator.nextId("usr");
        assertTrue(id1.startsWith("usr-"));
        assertTrue(!id1.equals(id2));
    }

    @Test
    void geoUtilsComputesReasonableDistance() {
        // District 1 (Ben Thanh) to Tan Son Nhat Airport (~6.3 km)
        double km = GeoUtils.distanceKm(10.7725, 106.6980, 10.8185, 106.6588);
        assertTrue(km > 5.5 && km < 7.5, "Expected ~6.3 km, got " + km);
        assertEquals(0.0, GeoUtils.distanceKm(10.7725, 106.6980, 10.7725, 106.6980));
    }

    @Test
    void jwtServiceGeneratesAndParsesAccessToken() {
        var props = new JwtProperties(
                "0123456789abcdef0123456789abcdef-test-secret",
                900,
                2592000,
                "sellora-api"
        );
        var service = new JwtService(props);
        String token = service.generateAccessToken("usr-101", "user@example.com", List.of("SELLER"), true);
        var claims = service.parseClaims(token);

        assertEquals("usr-101", claims.getSubject());
        assertEquals("user@example.com", claims.get("email"));
        assertEquals(true, claims.get("emailVerified"));
        assertEquals(List.of("SELLER"), service.extractRoles(claims));
    }
}
