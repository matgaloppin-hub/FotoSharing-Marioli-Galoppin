package local.epul4a.fotosharing.domain;

import jakarta.persistence.*;

@Entity
@Table(name = "partage")
public class Partage {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "photo_id", nullable = false)
    private Photo photo;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private Utilisateur user;

    @Enumerated(EnumType.STRING)
    @Column(name = "permission_level", nullable = false)
    private PermissionLevel permissionLevel;

    protected Partage() {
    }

    public Partage(Photo photo, Utilisateur user, PermissionLevel permissionLevel) {
        this.photo = photo;
        this.user = user;
        this.permissionLevel = permissionLevel;
    }

    public Long getId() { return id; }
    public Photo getPhoto() { return photo; }
    public Utilisateur getUser() { return user; }

    public PermissionLevel getPermissionLevel() { return permissionLevel; }
    public void setPermissionLevel(PermissionLevel permissionLevel) { this.permissionLevel = permissionLevel; }
}