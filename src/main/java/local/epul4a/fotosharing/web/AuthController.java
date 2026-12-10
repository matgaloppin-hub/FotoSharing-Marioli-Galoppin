package local.epul4a.fotosharing.web;

import jakarta.validation.Valid;
import local.epul4a.fotosharing.service.DuplicateUserException;
import local.epul4a.fotosharing.service.UserService;
import local.epul4a.fotosharing.web.dto.UserRegistrationDTO;
import org.springframework.stereotype.Controller;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;

@Controller
public class AuthController {

    private final UserService userService;

    public AuthController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/login")
    public String login() {
        return "login";
    }

    @GetMapping("/register")
    public String registerForm(@ModelAttribute("user") UserRegistrationDTO user) {
        return "register";
    }

    @PostMapping("/register")
    public String register(@Valid @ModelAttribute("user") UserRegistrationDTO dto,
                           BindingResult result) {
        if (result.hasErrors()) {
            return "register";
        }
        try {
            userService.register(dto);
        } catch (DuplicateUserException e) {
            if (e.getField() != null) {
                result.rejectValue(e.getField(), "duplicate", e.getMessage());
            } else {
                result.reject("duplicate", e.getMessage());
            }
            return "register";
        }
        return "redirect:/login?registered";
    }
}