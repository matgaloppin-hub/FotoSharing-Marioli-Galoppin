package local.epul4a.fotosharing.web;

import jakarta.validation.Valid;
import local.epul4a.fotosharing.domain.Visibility;
import local.epul4a.fotosharing.service.PhotoService;
import local.epul4a.fotosharing.service.PhotoService.ServedMedia;
import local.epul4a.fotosharing.service.storage.InvalidFileException;
import local.epul4a.fotosharing.web.dto.PhotoUploadDTO;
import local.epul4a.fotosharing.web.dto.PhotoViewDTO;
import org.springframework.core.io.Resource;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/photos")
public class PhotoController {

    private static final int PAGE_SIZE = 12;

    private final PhotoService photoService;

    public PhotoController(PhotoService photoService) {
        this.photoService = photoService;
    }

    @GetMapping
    public String listPhotos(
            @RequestParam(defaultValue = "0") int page,
            Authentication authentication,
            Model model) {
        int safePage = Math.max(0, page);
        Pageable pageable = PageRequest.of(safePage, PAGE_SIZE, Sort.by(Sort.Direction.DESC, "createdAt", "id"));
        Page<PhotoViewDTO> photosPage = photoService.gallery(authentication.getName(), pageable);
        model.addAttribute("photosPage", photosPage);
        return "photos";
    }

    @GetMapping("/{id}")
    public String viewPhoto(@PathVariable Long id, Authentication authentication, Model model) {
        PhotoViewDTO photo = photoService.view(id, authentication.getName());
        model.addAttribute("photo", photo);
        return "photo-detail";
    }

    @GetMapping("/{id}/image")
    @ResponseBody
    public ResponseEntity<Resource> serveImage(@PathVariable Long id, Authentication authentication) {
        ServedMedia media = photoService.serveImage(id, authentication.getName());
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(media.contentType()))
                .header("X-Content-Type-Options", "nosniff")
                .body(media.resource());
    }

    @GetMapping("/{id}/thumb")
    @ResponseBody
    public ResponseEntity<Resource> serveThumb(@PathVariable Long id, Authentication authentication) {
        ServedMedia media = photoService.serveThumb(id, authentication.getName());
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(media.contentType()))
                .header("X-Content-Type-Options", "nosniff")
                .body(media.resource());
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