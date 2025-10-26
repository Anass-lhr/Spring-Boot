package com.teamManagementSystem.tms.home;

import com.teamManagementSystem.tms.owner.OwnerRepository;
import com.teamManagementSystem.tms.statistics.TeamStatisticsController;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.util.List;
import java.util.Map;

@Controller
@RequiredArgsConstructor
public class HomeController {

    private final OwnerRepository repository;
    private final TeamStatisticsController teamStatisticsController;

    @GetMapping("/")
    public String home(Model model, Authentication authentication) {
        if (authentication != null && authentication.isAuthenticated()) {
            String userEmail = authentication.getName(); // Get the email (username) from authentication
            var user = repository.findByEmail(userEmail).orElse(null);
            if (user != null) {
                model.addAttribute("firstname", user.getFirstname());
                model.addAttribute("lastname", user.getLastname());
                model.addAttribute("role", user.getRole());

                // Get team performance statistics
                List<Map<String, Object>> teamStats = teamStatisticsController.getTeamPerformanceStatistics(authentication);
                model.addAttribute("teamStats", teamStats);
            }
        }
        return "home"; // Returns home.html
    }
}