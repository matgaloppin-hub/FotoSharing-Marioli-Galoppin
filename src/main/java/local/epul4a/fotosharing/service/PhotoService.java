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
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
public class PhotoService {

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