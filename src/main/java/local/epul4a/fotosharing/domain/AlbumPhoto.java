package local.epul4a.fotosharing.domain;

import jakarta.persistence.*;

@Entity
@Table(name = "album_photo")
public class AlbumPhoto {

    @EmbeddedId
    private AlbumPhotoId id;

    @ManyToOne(fetch = FetchType.LAZY)
    @MapsId("albumId")
    @JoinColumn(name = "album_id")
    private Album album;

    @ManyToOne(fetch = FetchType.LAZY)
    @MapsId("photoId")
    @JoinColumn(name = "photo_id")
    private Photo photo;

    protected AlbumPhoto() {
    }

    public AlbumPhoto(Album album, Photo photo) {
        this.album = album;
        this.photo = photo;
        this.id = new AlbumPhotoId(album.getId(), photo.getId());
    }

    public AlbumPhotoId getId() { return id; }
    public Album getAlbum() { return album; }
    public Photo getPhoto() { return photo; }
}