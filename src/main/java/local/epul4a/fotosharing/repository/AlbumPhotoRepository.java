package local.epul4a.fotosharing.repository;

import local.epul4a.fotosharing.domain.AlbumPhoto;
import local.epul4a.fotosharing.domain.AlbumPhotoId;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AlbumPhotoRepository extends JpaRepository<AlbumPhoto, AlbumPhotoId> {

    // existsById(AlbumPhotoId) est déjà fourni par JpaRepository (anti-doublon, issue 16)

    @EntityGraph(attributePaths = "photo")
    List<AlbumPhoto> findByAlbumId(Long albumId);
}