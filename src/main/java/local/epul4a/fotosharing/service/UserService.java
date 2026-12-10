package local.epul4a.fotosharing.service;

import local.epul4a.fotosharing.domain.Role;
import local.epul4a.fotosharing.domain.Utilisateur;
import local.epul4a.fotosharing.repository.UtilisateurRepository;
import local.epul4a.fotosharing.web.dto.UserRegistrationDTO;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

@Service
public class UserService {

    private final UtilisateurRepository repository;
    private final PasswordEncoder passwordEncoder;

    public UserService(UtilisateurRepository repository, PasswordEncoder passwordEncoder) {
        this.repository = repository;
        this.passwordEncoder = passwordEncoder;
    }

    public static String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    @Transactional
    public void register(UserRegistrationDTO dto) {
        String email = normalizeEmail(dto.getEmail());
        String username = dto.getUsername().trim();

        // Défense 1 : test explicite
        if (repository.existsByEmail(email)) {
            throw new DuplicateUserException("email", "Cet e-mail est déjà utilisé");
        }
        if (repository.existsByUsername(username)) {
            throw new DuplicateUserException("username", "Ce nom d'utilisateur est déjà pris");
        }

        Utilisateur user = new Utilisateur(
                username,
                email,
                passwordEncoder.encode(dto.getPassword()),
                Role.USER);                       // rôle imposé

        // Défense 2 : contrainte UNIQUE de la base (inscriptions simultanées)
        try {
            repository.saveAndFlush(user);
        } catch (DataIntegrityViolationException e) {
            throw new DuplicateUserException(null, "E-mail ou nom d'utilisateur déjà utilisé");
        }
    }
}