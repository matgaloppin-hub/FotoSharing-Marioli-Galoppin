package local.epul4a.fotosharing.service.storage;

import jakarta.annotation.PostConstruct;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.BufferedInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.MalformedURLException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Iterator;
import java.util.UUID;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
public class FileStorageService {

    private static final int MAX_DIMENSION_PX = 8000;
    private static final int THUMBNAIL_WIDTH_PX = 300;

    private final Path rootLocation;

    public FileStorageService(@Value("${storage.location:uploads}") String storageLocation) {
        this.rootLocation = Paths.get(storageLocation).toAbsolutePath().normalize();
    }

    @PostConstruct
    public void init() {
        try {
            Files.createDirectories(rootLocation);
        } catch (IOException e) {
            throw new IllegalStateException("Impossible d'initialiser le dossier de stockage : " + rootLocation, e);
        }
    }

    public StoredFile store(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new InvalidFileException("Le fichier envoyé est vide.");
        }

        String detectedMime;
        try (InputStream is = new BufferedInputStream(file.getInputStream())) {
            detectedMime = detectMimeByMagicBytes(is);
        } catch (IOException e) {
            throw new InvalidFileException("Impossible de lire le contenu du fichier.", e);
        }

        if (detectedMime == null) {
            throw new InvalidFileException("Format de fichier non autorisé. Seuls JPEG, PNG, GIF et WebP sont acceptés.");
        }

        String extension = extensionForMime(detectedMime);
        String storageFilename = UUID.randomUUID() + extension;
        String thumbnailFilename = UUID.randomUUID() + "_thumb.jpg";

        Path targetFile = resolveInside(storageFilename);
        Path targetThumb = resolveInside(thumbnailFilename);

        try {
            // 1. Écriture du fichier original
            try (InputStream in = file.getInputStream()) {
                Files.copy(in, targetFile, StandardCopyOption.REPLACE_EXISTING);
            }

            // 2. Vérification des dimensions dans l'en-tête AVANT chargement complet en mémoire
            validateDimensions(targetFile, detectedMime);

            // 3. Génération de la miniature (300 px de large)
            buildThumbnail(targetFile, targetThumb);

            return new StoredFile(storageFilename, thumbnailFilename, detectedMime, file.getSize());
        } catch (RuntimeException e) {
            deleteQuietly(storageFilename);
            deleteQuietly(thumbnailFilename);
            throw e;
        } catch (IOException e) {
            deleteQuietly(storageFilename);
            deleteQuietly(thumbnailFilename);
            throw new InvalidFileException("Erreur lors de l'enregistrement de l'image sur le disque.", e);
        }
    }

    public Resource loadAsResource(String filename) {
        try {
            Path file = resolveInside(filename);
            Resource resource = new UrlResource(file.toUri());
            if (resource.exists() && resource.isReadable()) {
                return resource;
            }
            throw new InvalidFileException("Fichier introuvable ou illisible : " + filename);
        } catch (MalformedURLException e) {
            throw new InvalidFileException("Chemin de fichier invalide : " + filename, e);
        }
    }

    public void deleteQuietly(String filename) {
        if (filename == null || filename.isBlank()) {
            return;
        }
        try {
            Path file = resolveInside(filename);
            Files.deleteIfExists(file);
        } catch (Exception ignored) {
            // Ignoré volontairement lors du nettoyage
        }
    }

    /**
     * Garantit que le chemin résolu reste strictement à l'intérieur du dossier de stockage (anti Path Traversal ../).
     */
    public Path resolveInside(String filename) {
        if (filename == null || filename.isBlank()) {
            throw new InvalidFileException("Nom de fichier invalide.");
        }
        Path resolved = rootLocation.resolve(filename).normalize();
        if (!resolved.startsWith(rootLocation) || resolved.equals(rootLocation)) {
            throw new InvalidFileException("Tentative d'accès en dehors du répertoire de stockage.");
        }
        return resolved;
    }

    private String detectMimeByMagicBytes(InputStream is) throws IOException {
        is.mark(16);
        byte[] header = is.readNBytes(12);
        is.reset();

        if (header.length < 4) {
            return null;
        }

        // JPEG : FF D8 FF
        if ((header[0] & 0xFF) == 0xFF && (header[1] & 0xFF) == 0xD8 && (header[2] & 0xFF) == 0xFF) {
            return "image/jpeg";
        }

        // PNG : 89 50 4E 47 0D 0A 1A 0A
        if (header.length >= 8
                && (header[0] & 0xFF) == 0x89
                && header[1] == 0x50 && header[2] == 0x4E && header[3] == 0x47
                && header[4] == 0x0D && header[5] == 0x0A && header[6] == 0x1A && header[7] == 0x0A) {
            return "image/png";
        }

        // GIF : "GIF87a" ou "GIF89a"
        if (header.length >= 6
                && header[0] == 'G' && header[1] == 'I' && header[2] == 'F'
                && header[3] == '8' && (header[4] == '7' || header[4] == '9') && header[5] == 'a') {
            return "image/gif";
        }

        // WebP : "RIFF" .... "WEBP"
        if (header.length >= 12
                && header[0] == 'R' && header[1] == 'I' && header[2] == 'F' && header[3] == 'F'
                && header[8] == 'W' && header[9] == 'E' && header[10] == 'B' && header[11] == 'P') {
            return "image/webp";
        }

        return null;
    }

    private String extensionForMime(String mime) {
        return switch (mime) {
            case "image/jpeg" -> ".jpg";
            case "image/png" -> ".png";
            case "image/gif" -> ".gif";
            case "image/webp" -> ".webp";
            default -> throw new InvalidFileException("Type MIME non supporté : " + mime);
        };
    }

    private void validateDimensions(Path filePath, String mime) throws IOException {
        if ("image/webp".equals(mime)) {
            validateWebpDimensions(filePath);
            return;
        }

        try (ImageInputStream iis = ImageIO.createImageInputStream(filePath.toFile())) {
            if (iis == null) {
                throw new InvalidFileException("Flux image corrompu ou illisible.");
            }
            Iterator<ImageReader> readers = ImageIO.getImageReaders(iis);
            if (!readers.hasNext()) {
                throw new InvalidFileException("Aucun lecteur image compatible trouvé.");
            }
            ImageReader reader = readers.next();
            try {
                reader.setInput(iis, true, true);
                int width = reader.getWidth(0);
                int height = reader.getHeight(0);
                if (width <= 0 || height <= 0 || width > MAX_DIMENSION_PX || height > MAX_DIMENSION_PX) {
                    throw new InvalidFileException(
                            "Dimensions de l'image invalides ou excessives (max " + MAX_DIMENSION_PX + "x" + MAX_DIMENSION_PX + " px).");
                }
            } finally {
                reader.dispose();
            }
        }
    }

    private void validateWebpDimensions(Path filePath) throws IOException {
        byte[] bytes = Files.readAllBytes(filePath);
        if (bytes.length < 30) {
            throw new InvalidFileException("Fichier WebP corrompu.");
        }
        int width = 0;
        int height = 0;
        // Chunk VP8 (lossy)
        if (bytes[12] == 'V' && bytes[13] == 'P' && bytes[14] == '8' && bytes[15] == ' ') {
            width = ((bytes[26] & 0xFF) | ((bytes[27] & 0xFF) << 8)) & 0x3FFF;
            height = ((bytes[28] & 0xFF) | ((bytes[29] & 0xFF) << 8)) & 0x3FFF;
        } else if (bytes[12] == 'V' && bytes[13] == 'P' && bytes[14] == '8' && bytes[15] == 'L') {
            int bits = (bytes[21] & 0xFF) | ((bytes[22] & 0xFF) << 8)
                    | ((bytes[23] & 0xFF) << 16) | ((bytes[24] & 0xFF) << 24);
            width = (bits & 0x3FFF) + 1;
            height = ((bits >> 14) & 0x3FFF) + 1;
        } else if (bytes[12] == 'V' && bytes[13] == 'P' && bytes[14] == '8' && bytes[15] == 'X') {
            width = 1 + ((bytes[24] & 0xFF) | ((bytes[25] & 0xFF) << 8) | ((bytes[26] & 0xFF) << 16));
            height = 1 + ((bytes[27] & 0xFF) | ((bytes[28] & 0xFF) << 8) | ((bytes[29] & 0xFF) << 16));
        }
        if (width <= 0 || height <= 0 || width > MAX_DIMENSION_PX || height > MAX_DIMENSION_PX) {
            throw new InvalidFileException("Dimensions WebP invalides ou excessives.");
        }
    }

    private void buildThumbnail(Path sourcePath, Path targetThumbPath) throws IOException {
        BufferedImage original = ImageIO.read(sourcePath.toFile());
        if (original == null) {
            // Fallback pour WebP si aucun plugin ImageIO WebP n'est présent : on copie l'original
            Files.copy(sourcePath, targetThumbPath, StandardCopyOption.REPLACE_EXISTING);
            return;
        }

        int origWidth = original.getWidth();
        int origHeight = original.getHeight();
        int targetWidth = Math.min(THUMBNAIL_WIDTH_PX, origWidth);
        int targetHeight = Math.max(1, (int) Math.round((double) origHeight * targetWidth / origWidth));

        BufferedImage resized = new BufferedImage(targetWidth, targetHeight, BufferedImage.TYPE_INT_RGB);
        Graphics2D g2d = resized.createGraphics();
        try {
            g2d.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g2d.drawImage(original, 0, 0, targetWidth, targetHeight, null);
        } finally {
            g2d.dispose();
        }

        ImageIO.write(resized, "jpg", targetThumbPath.toFile());
    }
}