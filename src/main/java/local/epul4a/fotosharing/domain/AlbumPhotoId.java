package local.epul4a.fotosharing.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import java.io.Serializable;
import java.util.Objects;

@Embeddable
public class AlbumPhotoId implements Serializable {

    @Column(name = "album_id")
    private Long albumId;

    @Column(name = "photo_id")
    private Long photoId;

    protected AlbumPhotoId() {
    }

    public AlbumPhotoId(Long albumId, Long photoId) {
        this.albumId = albumId;
        this.photoId = photoId;
    }

    public Long getAlbumId() { return albumId; }
    public Long getPhotoId() { return photoId; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof AlbumPhotoId that)) return false;
        return Objects.equals(albumId, that.albumId)
                && Objects.equals(photoId, that.photoId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(albumId, photoId);
    }
}