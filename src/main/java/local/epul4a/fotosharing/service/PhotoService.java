package local.epul4a.fotosharing.service;

import local.epul4a.fotosharing.domain.Photo;
import local.epul4a.fotosharing.domain.Utilisateur;
import local.epul4a.fotosharing.domain.Visibility;
import local.epul4a.fotosharing.repository.PhotoRepository;
import local.epul4a.fotosharing.repository.UtilisateurRepository;
import local.epul4a.fotosharing.service.storage.FileStorageService;
import local.epul4a.fotosharing.service.storage.StoredFile;
import local.epul4a.fotosharing.web.dto.PhotoViewDTO;
import local.epul4a.fotosharing.web.mapper.PhotoMapper;
import org.springframework.core.io.Resource;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
public class PhotoService {

    public record ServedMedia(Resource resource, String contentType) {
    }

    private final PhotoRepository photoRepository;
    private final UtilisateurRepository utilisateurRepository;
    private final FileStorageService fileStorageService;
    private final PhotoMapper photoMapper;

    public PhotoService(
            PhotoRepository photoRepository,
            UtilisateurRepository utilisateurRepository,
            FileStorageService fileStorageService,
            PhotoMapper photoMapper) {
        this.photoRepository = photoRepository;
        this.utilisateurRepository = utilisateurRepository;
        this.fileStorageService = fileStorageService;
        this.photoMapper = photoMapper;
    }

    @Transactional
    public PhotoViewDTO upload(String title, String description, Visibility visibility, MultipartFile file, String ownerEmail) {
        Utilisateur owner = utilisateurRepository.findByEmail(ownerEmail)
                .orElseThrow(() -> new UsernameNotFoundException("Utilisateur introuvable : " + ownerEmail));

        StoredFile stored = fileStorageService.store(file);

        try {
            Photo photo = new Photo();
            photo.setTitle(title.trim());
            photo.setDescription(description != null && !description.isBlank() ? description.trim() : null);
            photo.setOriginalFilename(sanitizeOriginalFilename(file.getOriginalFilename()));
            photo.setStorageFilename(stored.storageFilename());
            photo.setThumbnailFilename(stored.thumbnailFilename());
            photo.setContentType(stored.contentType());
            photo.setSizeBytes(stored.sizeBytes());
            photo.setVisibility(visibility != null ? visibility : Visibility.PRIVATE);
            photo.setOwner(owner);

            Photo saved = photoRepository.save(photo);
            return photoMapper.toViewDTO(saved);
        } catch (RuntimeException e) {
            fileStorageService.deleteQuietly(stored.storageFilename());
            fileStorageService.deleteQuietly(stored.thumbnailFilename());
            throw e;
        }
    }

    @Transactional(readOnly = true)
    public Page<PhotoViewDTO> gallery(String userEmail, Pageable pageable) {
        Utilisateur user = utilisateurRepository.findByEmail(userEmail)
                .orElseThrow(() -> new UsernameNotFoundException("Utilisateur introuvable : " + userEmail));

        return photoRepository.findVisibleTo(user, pageable)
                .map(photoMapper::toViewDTO);
    }

    @Transactional(readOnly = true)
    public PhotoViewDTO view(Long photoId, String userEmail) {
        Photo photo = getAuthorizedPhoto(photoId, userEmail);
        return photoMapper.toViewDTO(photo);
    }

    @Transactional(readOnly = true)
    public ServedMedia serveImage(Long photoId, String userEmail) {
        Photo photo = getAuthorizedPhoto(photoId, userEmail);
        Resource resource = fileStorageService.loadAsResource(photo.getStorageFilename());
        return new ServedMedia(resource, photo.getContentType());
    }

    @Transactional(readOnly = true)
    public ServedMedia serveThumb(Long photoId, String userEmail) {
        Photo photo = getAuthorizedPhoto(photoId, userEmail);
        String thumbFilename = photo.getThumbnailFilename() != null
                ? photo.getThumbnailFilename()
                : photo.getStorageFilename();
        Resource resource = fileStorageService.loadAsResource(thumbFilename);
        // Rappel : ton FileStorageService sauvegarde les miniatures au format JPEG (_thumb.jpg)
        String thumbContentType = thumbFilename.endsWith(".jpg") ? "image/jpeg" : photo.getContentType();
        return new ServedMedia(resource, thumbContentType);
    }

    private Photo getAuthorizedPhoto(Long photoId, String userEmail) {
        Photo photo = photoRepository.findById(photoId)
                .orElseThrow(() -> new ResourceNotFoundException("Photo introuvable."));

        // Vérification provisoire (remplacée par SecurityService à l'Issue 11)
        boolean isOwner = photo.getOwner().getEmail().equalsIgnoreCase(userEmail);
        boolean isPublic = photo.getVisibility() == Visibility.PUBLIC;
        if (!isOwner && !isPublic) {
            throw new AccessDeniedException("Accès refusé à cette photo.");
        }
        return photo;
    }

    private String sanitizeOriginalFilename(String originalFilename) {
        if (originalFilename == null || originalFilename.isBlank()) {
            return "image";
        }
        String baseName = originalFilename.replace('\\', '/');
        int lastSlash = baseName.lastIndexOf('/');
        if (lastSlash >= 0) {
            baseName = baseName.substring(lastSlash + 1);
        }
        return baseName.length() > 255 ? baseName.substring(0, 255) : baseName;
    }
}