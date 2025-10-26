package com.teamManagementSystem.tms.home;

import com.teamManagementSystem.tms.owner.Owner;
import com.teamManagementSystem.tms.owner.OwnerRepository;
import com.teamManagementSystem.tms.task.Task;
import com.teamManagementSystem.tms.task.TaskRepository;
import com.teamManagementSystem.tms.team.Team;
import com.teamManagementSystem.tms.team.TeamRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Controller
@RequiredArgsConstructor
public class HomeController2 {

    private final OwnerRepository ownerRepository;
    private final TeamRepository teamRepository;
    private final TaskRepository taskRepository;

    @GetMapping("/2")
    public String home(Model model, Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            return "redirect:/auth/authenticate";
        }

        // Get the current user
        Owner currentUser = ownerRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new IllegalStateException("User not found"));

        // Get teams the user is a member of
        List<Team> userTeams = teamRepository.findByMembersContaining(currentUser);

        // Get tasks assigned to the user, grouped by team
        Map<Integer, List<Task>> userTasksByTeam = new HashMap<>();

        for (Team team : userTeams) {
            List<Task> teamTasks = taskRepository.findByTeamAndAssignee(team, currentUser);
            userTasksByTeam.put(team.getId(), teamTasks);
        }

        // Add attributes to the model
        model.addAttribute("firstname", currentUser.getFirstname());
        model.addAttribute("lastname", currentUser.getLastname());
        model.addAttribute("role", currentUser.getRole().toString());
        model.addAttribute("userTeams", userTeams);
        model.addAttribute("userTasksByTeam", userTasksByTeam);

        return "home2";
    }
}