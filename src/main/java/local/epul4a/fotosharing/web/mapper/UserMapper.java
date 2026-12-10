package local.epul4a.fotosharing.web.mapper;

import local.epul4a.fotosharing.domain.Utilisateur;
import local.epul4a.fotosharing.web.dto.UserSummary;
import org.springframework.stereotype.Component;

@Component
public class UserMapper {

    public UserSummary toSummary(Utilisateur utilisateur) {
        if (utilisateur == null) {
            return null;
        }
        return new UserSummary(
                utilisateur.getId(),
                utilisateur.getUsername(),
                utilisateur.getEmail(),
                utilisateur.getRole(),
                utilisateur.isEnabled()
        );
    }
}