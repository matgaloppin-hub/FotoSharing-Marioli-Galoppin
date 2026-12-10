package local.epul4a.fotosharing.repository;

import local.epul4a.fotosharing.domain.Photo;
import local.epul4a.fotosharing.domain.Utilisateur;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PhotoRepository extends JpaRepository<Photo, Long> {

    @EntityGraph(attributePaths = {"owner"})
    @Query("SELECT p FROM Photo p WHERE p.owner = :user OR p.visibility = local.epul4a.fotosharing.domain.Visibility.PUBLIC")
    Page<Photo> findVisibleTo(@Param("user") Utilisateur user, Pageable pageable);
}