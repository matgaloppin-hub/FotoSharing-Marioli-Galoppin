package local.epul4a.fotosharing.service.storage;

public record StoredFile(
        String storageFilename,
        String thumbnailFilename,
        String contentType,
        long sizeBytes
) {
}