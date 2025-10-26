package com.teamManagementSystem.tms.auth;

import com.teamManagementSystem.tms.owner.Owner;
import com.teamManagementSystem.tms.owner.OwnerRepository;
import com.teamManagementSystem.tms.config.TokenBlacklistService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletResponse;

@Controller
@RequestMapping("/auth")
@RequiredArgsConstructor
public class AuthenticationController {

    private final AuthenticationService service;
    private final TokenBlacklistService tokenBlacklistService;
    @Autowired
    private OwnerRepository repository;

    @GetMapping("/register")
    public String showRegisterForm(Model model) {
        model.addAttribute("request", new RegisterRequest());
        return "register"; // returns register.html from templates
    }

    @PostMapping("/register")
    public String register(
            @ModelAttribute RegisterRequest request,
            Model model
    ) {
        try {
            AuthenticationResponse response = service.register(request);
            model.addAttribute("successMessage", "Registered with success!");
            // Add a fresh request object to avoid pre-filled form after success
            model.addAttribute("request", new RegisterRequest());
            return "register";
        } catch (Exception e) {
            // Keep the user input data in the form
            model.addAttribute("request", request);
            // Add error handling with specific message
            model.addAttribute("errorMessage", "Registration failed: " + e.getMessage());
            return "register";
        }
    }

    @GetMapping("/authenticate")
    public String showLoginForm(Model model) {
        model.addAttribute("request", new AuthenticationRequest());
        // Fixed the typo - change from "aut" to "login"
        return "aut";
    }

    @PostMapping("/authenticate")
    public String authenticate(
            @ModelAttribute AuthenticationRequest request,
            Model model,
            HttpServletResponse response,
            RedirectAttributes redirectAttributes
    ){
        try {
            AuthenticationResponse authResponse = service.authenticate(request);

            // Store the JWT token in a cookie
            Cookie jwtCookie = new Cookie("jwt", authResponse.getToken());
            jwtCookie.setPath("/");
            jwtCookie.setHttpOnly(true);
            jwtCookie.setMaxAge(24 * 60 * 60); // 1 day in seconds
            response.addCookie(jwtCookie);

            // Retrieve user information
            Owner user = repository.findByEmail(request.getEmail()).orElseThrow();

            // Add user information to redirect attributes
            redirectAttributes.addFlashAttribute("firstname", user.getFirstname());
            redirectAttributes.addFlashAttribute("lastname", user.getLastname());
            redirectAttributes.addFlashAttribute("role", user.getRole());

            // Redirect based on user role
            String userRole = user.getRole().toString();
            if ("ADMIN".equalsIgnoreCase(userRole) ||
                    "DIRECTOR".equalsIgnoreCase(userRole) ||
                    "MANAGER".equalsIgnoreCase(userRole)) {
                return "redirect:/";  // Will use home.html
            } else {
                return "redirect:/" +
                        "2"; // Will use home2.html
            }
        } catch (Exception e) {
            model.addAttribute("error", "Invalid credentials");
            model.addAttribute("request", request);
            return "aut";
        }
    }

    @GetMapping("/logout")
    public String logout(HttpServletRequest request, HttpServletResponse response) {
        // Get the JWT from cookies to blacklist it
        Cookie[] cookies = request.getCookies();
        if (cookies != null) {
            for (Cookie cookie : cookies) {
                if ("jwt".equals(cookie.getName()) && cookie.getValue() != null) {
                    // Add the token to blacklist
                    tokenBlacklistService.blacklistToken(cookie.getValue());
                    break;
                }
            }
        }

        // Clear the authentication from security context
        SecurityContextHolder.clearContext();

        // Invalidate session
        if (request.getSession(false) != null) {
            request.getSession().invalidate();
        }

        // Delete the JWT cookie
        Cookie jwtCookie = new Cookie("jwt", null);
        jwtCookie.setPath("/");
        jwtCookie.setHttpOnly(true);
        jwtCookie.setMaxAge(0); // Delete the cookie
        response.addCookie(jwtCookie);

        return "redirect:/auth/authenticate";
    }

    @PostMapping("/logout")
    public ResponseEntity<String> logoutPost(HttpServletRequest request) {
        String authHeader = request.getHeader("Authorization");
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            String jwt = authHeader.substring(7);
            tokenBlacklistService.blacklistToken(jwt);
            return ResponseEntity.ok("Logged out successfully");
        }
        return ResponseEntity.badRequest().body("No token provided");
    }
}