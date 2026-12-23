package com.sellora.modules.user.api;

import com.sellora.common.SecurityUtils;
import com.sellora.modules.user.dto.MediaDtos.MediaPresignRequest;
import com.sellora.modules.user.dto.MediaDtos.MediaPresignResponse;
import com.sellora.modules.user.service.MediaService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/shared/media")
public class MediaController {

    private final MediaService mediaService;

    public MediaController(MediaService mediaService) {
        this.mediaService = mediaService;
    }

    @PostMapping("/presign")
    @ResponseStatus(HttpStatus.CREATED)
    public MediaPresignResponse presignUpload(@Valid @RequestBody MediaPresignRequest request) {
        return mediaService.createPresign(SecurityUtils.currentUserId(), request);
    }
}
