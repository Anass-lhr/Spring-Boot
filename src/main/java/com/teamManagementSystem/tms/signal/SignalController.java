package com.teamManagementSystem.tms.signal;

import com.teamManagementSystem.tms.owner.Owner;
import com.teamManagementSystem.tms.owner.OwnerRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Controller
@RequestMapping("/signals")
@RequiredArgsConstructor
public class SignalController {

    private final SignalRepository signalRepository;
    private final SignalPhotoRepository signalPhotoRepository;
    private final OwnerRepository ownerRepository;

    /**
     * Shows signal submission form for staff and supervisors
     */
    @GetMapping("/send")
    public String showSignalForm(Model model) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        String currentUserEmail = authentication.getName();
        Owner currentUser = ownerRepository.findByEmail(currentUserEmail)
                .orElseThrow(() -> new RuntimeException("User not found"));

        model.addAttribute("user", currentUser);
        return "staff-dashboard";
    }

    /**
     * Processes signal submission from staff and supervisors
     */
    @PostMapping("/send")
    public String sendSignal(
            @RequestParam("title") String title,
            @RequestParam("description") String description,
            @RequestParam("urgencyLevel") UrgencyLevel urgencyLevel,
            @RequestParam("recipientRole") String recipientRole,
            @RequestParam(value = "photos", required = false) MultipartFile[] photos,
            RedirectAttributes redirectAttributes) {

        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        String currentUserEmail = authentication.getName();
        Owner currentUser = ownerRepository.findByEmail(currentUserEmail)
                .orElseThrow(() -> new RuntimeException("User not found"));

        // Create and save the signal
        Signal signal = Signal.builder()
                .title(title)
                .description(description)
                .urgencyLevel(urgencyLevel)
                .recipientRole(recipientRole)
                .status(SignalStatus.OPEN)
                .sender(currentUser)
                .photos(new ArrayList<>())
                .build();

        Signal savedSignal = signalRepository.save(signal);

        // Handle photo uploads if any
        if (photos != null && photos.length > 0) {
            for (MultipartFile photo : photos) {
                if (!photo.isEmpty()) {
                    try {
                        SignalPhoto signalPhoto = SignalPhoto.builder()
                                .fileName(photo.getOriginalFilename())
                                .contentType(photo.getContentType())
                                .data(photo.getBytes())
                                .signal(savedSignal)
                                .build();
                        signalPhotoRepository.save(signalPhoto);
                    } catch (IOException e) {
                        // Log error and continue
                        System.err.println("Error saving photo: " + e.getMessage());
                    }
                }
            }
        }

        redirectAttributes.addFlashAttribute("successMessage", "Signal sent successfully!");
        return "redirect:/2"; // Redirect to staff home page
    }

    /**
     * Shows dashboard for management to view and manage signals
     */
    @GetMapping({"/list", "/dashboard"})
    public String listSignals(
            @RequestParam(value = "status", required = false) String statusFilter,
            @RequestParam(value = "urgency", required = false) String urgencyFilter,
            Model model) {

        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        String currentUserEmail = authentication.getName();
        Owner currentUser = ownerRepository.findByEmail(currentUserEmail)
                .orElseThrow(() -> new RuntimeException("User not found"));

        List<Signal> signals;
        String userRole = currentUser.getRole().name();

        // Determine which signals to show based on user role and filters
        if (userRole.equals("admin") || userRole.equals("director") || userRole.equals("manager")) {
            // Apply filters if they exist
            if (statusFilter != null && !statusFilter.isEmpty() && urgencyFilter != null && !urgencyFilter.isEmpty()) {
                signals = signalRepository.findByRecipientRoleAndStatusAndUrgencyLevel(
                        userRole,
                        SignalStatus.valueOf(statusFilter),
                        UrgencyLevel.valueOf(urgencyFilter));
            } else if (statusFilter != null && !statusFilter.isEmpty()) {
                signals = signalRepository.findByRecipientRoleAndStatus(userRole, SignalStatus.valueOf(statusFilter));
            } else if (urgencyFilter != null && !urgencyFilter.isEmpty()) {
                signals = signalRepository.findByRecipientRoleAndUrgencyLevel(userRole, UrgencyLevel.valueOf(urgencyFilter));
            } else {
                // No filters, get all signals for this role
                signals = signalRepository.findByRecipientRole(userRole);
            }
        } else {
            // Staff and supervisors should not access this page, but handle gracefully
            signals = new ArrayList<>();
        }

        model.addAttribute("signals", signals);
        model.addAttribute("user", currentUser);
        // Pass the current filters to maintain state
        model.addAttribute("statusFilter", statusFilter);
        model.addAttribute("urgencyFilter", urgencyFilter);

        return "management-dashboard";
    }

    /**
     * API endpoint to update signal status
     */
    @PostMapping("/{id}/status")
    public ResponseEntity<String> updateSignalStatus(
            @PathVariable Long id,
            @RequestParam("status") SignalStatus newStatus) {

        Optional<Signal> optionalSignal = signalRepository.findById(id);

        if (optionalSignal.isPresent()) {
            Signal signal = optionalSignal.get();
            signal.setStatus(newStatus);

            // If the signal is resolved, set the resolved date
            if (newStatus == SignalStatus.RESOLVED) {
                signal.setResolvedAt(LocalDateTime.now());
            } else if (newStatus != SignalStatus.RESOLVED) {
                // If changing from RESOLVED to another status, clear the resolved date
                signal.setResolvedAt(null);
            }

            signalRepository.save(signal);
            return ResponseEntity.ok("Signal status updated successfully");
        } else {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body("Signal not found");
        }
    }

    /**
     * API endpoint to resolve a signal (Kept for backward compatibility)
     */
    @PostMapping("/{id}/resolve")
    public ResponseEntity<String> resolveSignal(@PathVariable Long id) {
        Optional<Signal> optionalSignal = signalRepository.findById(id);

        if (optionalSignal.isPresent()) {
            Signal signal = optionalSignal.get();
            signal.setStatus(SignalStatus.RESOLVED);
            signal.setResolvedAt(LocalDateTime.now());
            signalRepository.save(signal);
            return ResponseEntity.ok("Signal resolved successfully");
        } else {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body("Signal not found");
        }
    }

    /**
     * Returns thumbnail image for a signal
     */
    @GetMapping("/photos/{id}/thumbnail")
    @ResponseBody
    public ResponseEntity<byte[]> getSignalThumbnail(@PathVariable Long id) {
        List<SignalPhoto> photos = signalPhotoRepository.findBySignalId(id);

        if (!photos.isEmpty()) {
            SignalPhoto photo = photos.get(0); // Get first photo as thumbnail
            return ResponseEntity.ok()
                    .contentType(MediaType.parseMediaType(photo.getContentType()))
                    .body(photo.getData());
        } else {
            return ResponseEntity.notFound().build();
        }
    }

    /**
     * Returns a specific photo for a signal
     */
    @GetMapping("/photos/{photoId}")
    @ResponseBody
    public ResponseEntity<byte[]> getPhoto(@PathVariable Long photoId) {
        Optional<SignalPhoto> photoOptional = signalPhotoRepository.findById(photoId);

        if (photoOptional.isPresent()) {
            SignalPhoto photo = photoOptional.get();
            return ResponseEntity.ok()
                    .contentType(MediaType.parseMediaType(photo.getContentType()))
                    .body(photo.getData());
        } else {
            return ResponseEntity.notFound().build();
        }
    }

    /**
     * API endpoint to get signal details
     */
    @GetMapping("/{id}/details")
    @ResponseBody
    public ResponseEntity<SignalDetailsDTO> getSignalDetails(@PathVariable Long id) {
        Optional<Signal> optionalSignal = signalRepository.findById(id);

        if (optionalSignal.isPresent()) {
            Signal signal = optionalSignal.get();
            List<SignalPhoto> photos = signalPhotoRepository.findBySignalId(id);

            SignalDetailsDTO details = new SignalDetailsDTO();
            details.setId(signal.getId());
            details.setTitle(signal.getTitle());
            details.setDescription(signal.getDescription());
            details.setSenderName(signal.getSenderName());
            details.setUrgencyLevel(signal.getUrgencyLevel().toString());
            details.setStatus(signal.getStatus().toString());
            details.setCreatedAt(signal.getCreatedAt());
            details.setResolvedAt(signal.getResolvedAt());
            details.setPhotoIds(photos.stream().map(SignalPhoto::getId).toList());

            return ResponseEntity.ok(details);
        } else {
            return ResponseEntity.notFound().build();
        }
    }
}