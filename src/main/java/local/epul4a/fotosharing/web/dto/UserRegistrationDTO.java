package local.epul4a.fotosharing.web.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import local.epul4a.fotosharing.web.validation.MaxBytes;

public class UserRegistrationDTO {

    @NotBlank(message = "L'e-mail est obligatoire")
    @Email(message = "E-mail invalide")
    @Size(max = 255, message = "E-mail trop long")
    private String email;

    @NotBlank(message = "Le nom d'utilisateur est obligatoire")
    @Size(min = 3, max = 50, message = "Entre 3 et 50 caractères")
    @Pattern(regexp = "^[A-Za-z0-9._-]+$",
             message = "Lettres, chiffres, point, tiret et underscore uniquement")
    private String username;

    @NotBlank(message = "Le mot de passe est obligatoire")
    @Size(min = 8, message = "Au moins 8 caractères")
    @MaxBytes(value = 72, message = "Maximum 72 octets")
    @Pattern(regexp = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d).+$",
             message = "Il faut au moins une minuscule, une majuscule et un chiffre")
    private String password;

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }

    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }
}