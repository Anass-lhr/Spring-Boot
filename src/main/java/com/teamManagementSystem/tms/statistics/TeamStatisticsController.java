package com.teamManagementSystem.tms.statistics;

import com.teamManagementSystem.tms.owner.Owner;
import com.teamManagementSystem.tms.owner.OwnerRepository;
import com.teamManagementSystem.tms.owner.Roles;
import com.teamManagementSystem.tms.task.Task;
import com.teamManagementSystem.tms.task.TaskRepository;
import com.teamManagementSystem.tms.task.TaskStatus;
import com.teamManagementSystem.tms.team.Team;
import com.teamManagementSystem.tms.team.TeamRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/statistics")
@RequiredArgsConstructor
public class TeamStatisticsController {

    private final TeamRepository teamRepository;
    private final TaskRepository taskRepository;
    private final OwnerRepository ownerRepository;

    @GetMapping("/teams/performance")
    public List<Map<String, Object>> getTeamPerformanceStatistics(Authentication authentication) {
        Owner currentUser = ownerRepository.findByEmail(authentication.getName()).orElseThrow();
        List<Team> teams;

        // Admin, Director et Manager peuvent voir toutes les équipes
        if (currentUser.getRole() == Roles.admin ||
                currentUser.getRole() == Roles.director ||
                currentUser.getRole() == Roles.manager) {
            teams = teamRepository.findAll();
        } else {
            // Les autres ne voient que les équipes dont ils font partie
            teams = teamRepository.findByMembersContaining(currentUser);
        }

        List<Map<String, Object>> result = new ArrayList<>();

        for (Team team : teams) {
            Map<String, Object> teamStats = new HashMap<>();
            teamStats.put("name", team.getName());

            // Get all tasks for this team
            List<Task> tasks = taskRepository.findByTeam(team);

            // Count tasks by status
            int totalTasks = tasks.size();
            long completedTasks = tasks.stream()
                    .filter(task -> task.getStatus() == TaskStatus.COMPLETED)
                    .count();
            long inProgressTasks = tasks.stream()
                    .filter(task -> task.getStatus() == TaskStatus.IN_PROGRESS)
                    .count();
            long pendingTasks = tasks.stream()
                    .filter(task -> task.getStatus() == TaskStatus.PENDING)
                    .count();
            long cancelledTasks = tasks.stream()
                    .filter(task -> task.getStatus() == TaskStatus.CANCELLED)
                    .count();

            // Calculate completion rate (as a percentage)
            double completionRate = totalTasks > 0 ? (completedTasks * 100.0 / totalTasks) : 0;

            // Add stats to the result
            teamStats.put("totalTasks", totalTasks);
            teamStats.put("completedTasks", completedTasks);
            teamStats.put("inProgressTasks", inProgressTasks);
            teamStats.put("pendingTasks", pendingTasks);
            teamStats.put("cancelledTasks", cancelledTasks);
            teamStats.put("completionRate", Math.round(completionRate * 100) / 100.0); // Round to 2 decimal places

            result.add(teamStats);
        }

        return result;
    }
}