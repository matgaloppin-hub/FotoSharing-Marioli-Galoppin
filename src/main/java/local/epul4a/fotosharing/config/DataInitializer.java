package local.epul4a.fotosharing.config;

import local.epul4a.fotosharing.domain.Role;
import local.epul4a.fotosharing.domain.Utilisateur;
import local.epul4a.fotosharing.repository.UtilisateurRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class DataInitializer implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);
    private static final String ADMIN_EMAIL = "admin@example.com";
    private static final String ADMIN_USERNAME = "admin";

    private final UtilisateurRepository utilisateurRepository;
    private final PasswordEncoder passwordEncoder;
    private final String adminPassword;

    public DataInitializer(
            UtilisateurRepository utilisateurRepository,
            PasswordEncoder passwordEncoder,
            @Value("${app.admin.password:}") String adminPassword) {
        this.utilisateurRepository = utilisateurRepository;
        this.passwordEncoder = passwordEncoder;
        this.adminPassword = adminPassword;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (adminPassword == null || adminPassword.isBlank()) {
            log.info("APP_ADMIN_PASSWORD non défini : création du compte administrateur ignorée.");
            return;
        }

        if (utilisateurRepository.existsByEmail(ADMIN_EMAIL)) {
            log.debug("Le compte administrateur ({}) existe déjà.", ADMIN_EMAIL);
            return;
        }

        Utilisateur admin = new Utilisateur(
                ADMIN_USERNAME,
                ADMIN_EMAIL,
                passwordEncoder.encode(adminPassword),
                Role.ADMIN);
        admin.setEnabled(true);

        utilisateurRepository.save(admin);
        log.info("Compte administrateur ({}) créé avec succès.", ADMIN_EMAIL);
    }
}