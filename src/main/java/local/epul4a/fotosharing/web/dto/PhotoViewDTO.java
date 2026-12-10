package local.epul4a.fotosharing.web.dto;

import java.time.LocalDateTime;
import local.epul4a.fotosharing.domain.Visibility;

public record PhotoViewDTO(
        Long id,
        String title,
        String description,
        String originalFilename,
        String contentType,
        Long sizeBytes,
        Visibility visibility,
        LocalDateTime createdAt,
        UserSummary owner
) {
}