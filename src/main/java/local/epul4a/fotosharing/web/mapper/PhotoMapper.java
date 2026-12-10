package local.epul4a.fotosharing.web.mapper;

import local.epul4a.fotosharing.domain.Photo;
import local.epul4a.fotosharing.web.dto.PhotoViewDTO;
import org.springframework.stereotype.Component;

@Component
public class PhotoMapper {

    private final UserMapper userMapper;

    public PhotoMapper(UserMapper userMapper) {
        this.userMapper = userMapper;
    }

    public PhotoViewDTO toViewDTO(Photo photo) {
        if (photo == null) {
            return null;
        }
        return new PhotoViewDTO(
                photo.getId(),
                photo.getTitle(),
                photo.getDescription(),
                photo.getOriginalFilename(),
                photo.getContentType(),
                photo.getSizeBytes(),
                photo.getVisibility(),
                photo.getCreatedAt(),
                userMapper.toSummary(photo.getOwner())
        );
    }
}