package com.sellora.modules.user;

import com.sellora.common.ApiException;
import com.sellora.modules.user.domain.MediaAssetEntity;
import com.sellora.modules.user.dto.MediaDtos.MediaPresignRequest;
import com.sellora.modules.user.repository.MediaAssetRepository;
import com.sellora.modules.user.service.MediaService;
import com.sellora.modules.user.service.MockStoragePresignAdapter;
import com.sellora.modules.user.service.StoreMembershipReader;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MediaServiceTests {

    @Mock MediaAssetRepository mediaAssetRepository;
    @Mock StoreMembershipReader storeMembershipReader;

    private MediaService mediaService;

    @BeforeEach
    void setUp() {
        mediaService = new MediaService(mediaAssetRepository, storeMembershipReader, new MockStoragePresignAdapter());
    }

    @Test
    void avatarPresignDoesNotRequireStoreId() {
        var res = mediaService.createPresign("usr-1", new MediaPresignRequest("avatar", null, "image/webp", 102400L));
        assertTrue(res.objectKey().startsWith("avatars/usr-1/"));
        verify(mediaAssetRepository).save(any(MediaAssetEntity.class));
    }

    @Test
    void storeImageRequiresStoreIdAndActiveMembership() {
        var missing = assertThrows(ApiException.class, () ->
                mediaService.createPresign("usr-1", new MediaPresignRequest("product_image", null, "image/png", 1000L)));
        assertEquals(HttpStatus.UNPROCESSABLE_ENTITY, missing.getStatus());

        when(storeMembershipReader.hasActiveStoreAccess("usr-1", "str-9")).thenReturn(false);
        var forbidden = assertThrows(ApiException.class, () ->
                mediaService.createPresign("usr-1", new MediaPresignRequest("product_image", "str-9", "image/png", 1000L)));
        assertEquals(HttpStatus.NOT_FOUND, forbidden.getStatus());
    }
}
