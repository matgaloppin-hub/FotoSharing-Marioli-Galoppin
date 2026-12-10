package local.epul4a.fotosharing.web;

import jakarta.validation.Valid;
import local.epul4a.fotosharing.domain.Visibility;
import local.epul4a.fotosharing.service.PhotoService;
import local.epul4a.fotosharing.service.storage.InvalidFileException;
import local.epul4a.fotosharing.web.dto.PhotoUploadDTO;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/photos")
public class PhotoController {

    private final PhotoService photoService;

    public PhotoController(PhotoService photoService) {
        this.photoService = photoService;
    }

    @GetMapping("/upload")
    public String showUploadForm(Model model) {
        if (!model.containsAttribute("photoUpload")) {
            model.addAttribute("photoUpload", new PhotoUploadDTO());
        }
        model.addAttribute("visibilities", Visibility.values());
        return "upload";
    }

    @PostMapping("/upload")
    public String handleUpload(
            @Valid @ModelAttribute("photoUpload") PhotoUploadDTO form,
            BindingResult bindingResult,
            Authentication authentication,
            Model model,
            RedirectAttributes redirectAttributes) {

        if (form.getFile() == null || form.getFile().isEmpty()) {
            bindingResult.rejectValue("file", "file.empty", "Veuillez sélectionner une image à envoyer.");
        }

        if (bindingResult.hasErrors()) {
            model.addAttribute("visibilities", Visibility.values());
            return "upload";
        }

        try {
            photoService.upload(
                    form.getTitle(),
                    form.getDescription(),
                    form.getVisibility(),
                    form.getFile(),
                    authentication.getName()
            );
        } catch (InvalidFileException e) {
            bindingResult.rejectValue("file", "file.invalid", e.getMessage());
            model.addAttribute("visibilities", Visibility.values());
            return "upload";
        }

        redirectAttributes.addFlashAttribute("successMessage", "Photo envoyée avec succès !");
        return "redirect:/photos";
    }
}