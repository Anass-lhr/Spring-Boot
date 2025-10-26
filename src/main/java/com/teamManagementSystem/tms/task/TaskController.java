package com.teamManagementSystem.tms.task;

import com.teamManagementSystem.tms.owner.Owner;
import com.teamManagementSystem.tms.owner.OwnerRepository;
import com.teamManagementSystem.tms.owner.Roles;
import com.teamManagementSystem.tms.team.Team;
import com.teamManagementSystem.tms.team.TeamRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Controller
@RequestMapping("/tasks")
@RequiredArgsConstructor
public class TaskController {
    private final TaskRepository taskRepository;
    private final TeamRepository teamRepository;
    private final OwnerRepository ownerRepository;

    @GetMapping
    public String listTasks(Model model, Authentication authentication) {
        Owner currentUser = ownerRepository.findByEmail(authentication.getName()).orElseThrow();
        List<Task> tasks;

        // Admin, Director et Manager peuvent voir toutes les tâches
        if (currentUser.getRole() == Roles.admin ||
                currentUser.getRole() == Roles.director ||
                currentUser.getRole() == Roles.manager) {
            tasks = taskRepository.findAll();
        } else {
            // Les autres ne voient que les tâches qui leur sont assignées
            tasks = taskRepository.findByAssignee(currentUser);
        }

        model.addAttribute("tasks", tasks);
        model.addAttribute("currentUser", currentUser);
        model.addAttribute("mode", "list");
        return "tasks/list";
    }

    @GetMapping("/team/{teamId}")
    public String listTeamTasks(@PathVariable Integer teamId, Model model, Authentication authentication) {
        Owner currentUser = ownerRepository.findByEmail(authentication.getName()).orElseThrow();
        Team team = teamRepository.findById(teamId)
                .orElseThrow(() -> new IllegalArgumentException("ID d'équipe invalide: " + teamId));

        // Vérifier si l'utilisateur est membre de l'équipe ou a des droits d'admin
        boolean isMember = team.getMembers().contains(currentUser);
        boolean isAdmin = currentUser.getRole() == Roles.admin ||
                currentUser.getRole() == Roles.director ||
                currentUser.getRole() == Roles.manager;

        if (!isMember && !isAdmin) {
            return "redirect:/teams";
        }

        List<Task> tasks = taskRepository.findByTeam(team);

        model.addAttribute("tasks", tasks);
        model.addAttribute("team", team);
        model.addAttribute("currentUser", currentUser);
        model.addAttribute("mode", "team-list");
        return "tasks/list";
    }

    @GetMapping("/create")
    @PreAuthorize("hasAnyAuthority('ROLE_admin', 'ROLE_director', 'ROLE_manager')")
    public String showCreateForm(Model model, Authentication authentication,
                                 @RequestParam(required = false) Integer teamId) {
        Owner currentUser = ownerRepository.findByEmail(authentication.getName()).orElseThrow();

        Task task = new Task();
        task.setStatus(TaskStatus.PENDING);

        // Si un ID d'équipe est fourni, pré-sélectionner cette équipe
        if (teamId != null) {
            Team selectedTeam = teamRepository.findById(teamId).orElse(null);
            if (selectedTeam != null) {
                task.setTeam(selectedTeam);
                model.addAttribute("teamMembers", selectedTeam.getMembers());
            }
        }

        List<Team> availableTeams;
        if (currentUser.getRole() == Roles.admin ||
                currentUser.getRole() == Roles.director ||
                currentUser.getRole() == Roles.manager) {
            availableTeams = teamRepository.findAll();
        } else {
            availableTeams = teamRepository.findByMembersContaining(currentUser);
        }

        model.addAttribute("task", task);
        model.addAttribute("availableTeams", availableTeams);
        model.addAttribute("availableStatuses", TaskStatus.values());
        model.addAttribute("currentUser", currentUser);
        model.addAttribute("mode", "create");
        return "tasks/list";
    }

    @PostMapping("/create")
    @PreAuthorize("hasAnyAuthority('ROLE_admin', 'ROLE_director', 'ROLE_manager')")
    public String createTask(@ModelAttribute Task task,
                             @RequestParam(name = "teamId", required = false) Integer teamId,
                             @RequestParam(name = "assigneeId", required = false) Integer assigneeId,
                             Authentication authentication,
                             RedirectAttributes redirectAttributes) {
        try {
            Owner currentUser = ownerRepository.findByEmail(authentication.getName()).orElseThrow();

            // Validate that we have a teamId
            if (teamId == null) {
                redirectAttributes.addFlashAttribute("errorMessage", "Team selection is required");
                return "redirect:/tasks/create";
            }

            // Définir l'équipe
            Team team = teamRepository.findById(teamId)
                    .orElseThrow(() -> new IllegalArgumentException("ID d'équipe invalide"));
            task.setTeam(team);

            // Définir l'assigné si spécifié
            if (assigneeId != null && assigneeId > 0) {
                Owner assignee = ownerRepository.findById(assigneeId).orElse(null);
                // Vérifier que l'assigné est bien membre de l'équipe
                if (assignee != null && team.getMembers().contains(assignee)) {
                    task.setAssignee(assignee);
                }
            }

            task.setCreatedAt(LocalDate.now());
            taskRepository.save(task);

            redirectAttributes.addFlashAttribute("successMessage", "Tâche créée avec succès");
            return "redirect:/tasks/team/" + teamId;
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Erreur lors de la création de la tâche: " + e.getMessage());
            return "redirect:/tasks/create";
        }
    }

    @GetMapping("/{id}")
    public String viewTask(@PathVariable Integer id, Model model, Authentication authentication) {
        Task task = taskRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("ID de tâche invalide: " + id));

        Owner currentUser = ownerRepository.findByEmail(authentication.getName()).orElseThrow();
        Team team = task.getTeam();

        boolean isMember = team.getMembers().contains(currentUser);
        boolean isTeamLead = team.getTeamLead().equals(currentUser);
        boolean isAssignee = task.getAssignee() != null && task.getAssignee().equals(currentUser);
        boolean isAdmin = currentUser.getRole() == Roles.admin ||
                currentUser.getRole() == Roles.director ||
                currentUser.getRole() == Roles.manager;

        // Vérifier si l'utilisateur a le droit de voir cette tâche
        if (!isMember && !isAdmin) {
            return "redirect:/tasks";
        }

        boolean canEdit = isTeamLead || isAdmin || isAssignee;

        model.addAttribute("task", task);
        model.addAttribute("team", team);
        model.addAttribute("canEdit", canEdit);
        model.addAttribute("isAssignee", isAssignee);
        model.addAttribute("currentUser", currentUser);
        model.addAttribute("mode", "view");
        return "tasks/list";
    }

    @GetMapping("/{id}/edit")
    public String showEditForm(@PathVariable Integer id, Model model, Authentication authentication) {
        Task task = taskRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("ID de tâche invalide: " + id));

        Owner currentUser = ownerRepository.findByEmail(authentication.getName()).orElseThrow();
        Team team = task.getTeam();

        boolean isTeamLead = team.getTeamLead().equals(currentUser);
        boolean isAssignee = task.getAssignee() != null && task.getAssignee().equals(currentUser);
        boolean isAdmin = currentUser.getRole() == Roles.admin ||
                currentUser.getRole() == Roles.director ||
                currentUser.getRole() == Roles.manager;

        // Vérifier si l'utilisateur a le droit de modifier cette tâche
        if (!isTeamLead && !isAdmin && !isAssignee) {
            return "redirect:/tasks";
        }

        model.addAttribute("task", task);
        model.addAttribute("team", team);
        model.addAttribute("availableStatuses", TaskStatus.values());
        model.addAttribute("teamMembers", team.getMembers());
        model.addAttribute("currentUser", currentUser);
        model.addAttribute("mode", "edit");
        return "tasks/list";
    }

    @PostMapping("/{id}/edit")
    public String updateTask(@PathVariable Integer id,
                             @ModelAttribute Task updatedTask,
                             @RequestParam(required = false) Integer assigneeId,
                             Authentication authentication,
                             RedirectAttributes redirectAttributes) {
        try {
            Task task = taskRepository.findById(id)
                    .orElseThrow(() -> new IllegalArgumentException("ID de tâche invalide: " + id));

            Owner currentUser = ownerRepository.findByEmail(authentication.getName()).orElseThrow();
            Team team = task.getTeam();

            boolean isTeamLead = team.getTeamLead().equals(currentUser);
            boolean isAssignee = task.getAssignee() != null && task.getAssignee().equals(currentUser);
            boolean isAdmin = currentUser.getRole() == Roles.admin ||
                    currentUser.getRole() == Roles.director ||
                    currentUser.getRole() == Roles.manager;

            // Vérifier si l'utilisateur a le droit de modifier cette tâche
            if (!isTeamLead && !isAdmin && !isAssignee) {
                return "redirect:/tasks";
            }

            // Mettre à jour les propriétés de la tâche
            task.setTitle(updatedTask.getTitle());
            task.setDescription(updatedTask.getDescription());
            task.setStatus(updatedTask.getStatus());
            task.setDueDate(updatedTask.getDueDate());

            // Si l'utilisateur est team lead ou admin, il peut changer l'assigné
            if (isTeamLead || isAdmin) {
                if (assigneeId != null) {
                    Optional<Owner> assignee = ownerRepository.findById(assigneeId);
                    if (assignee.isPresent() && team.getMembers().contains(assignee.get())) {
                        task.setAssignee(assignee.get());
                    } else {
                        task.setAssignee(null);
                    }
                } else {
                    task.setAssignee(null);
                }
            }

            taskRepository.save(task);

            redirectAttributes.addFlashAttribute("successMessage", "Tâche mise à jour avec succès");
            return "redirect:/tasks/" + id;
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Erreur lors de la mise à jour de la tâche: " + e.getMessage());
            return "redirect:/tasks/" + id + "/edit";
        }
    }

    @GetMapping("/{id}/delete")
    @PreAuthorize("hasAnyAuthority('ROLE_admin', 'ROLE_director', 'ROLE_manager')")
    public String deleteTask(@PathVariable Integer id,
                             Authentication authentication,
                             RedirectAttributes redirectAttributes) {
        try {
            Task task = taskRepository.findById(id)
                    .orElseThrow(() -> new IllegalArgumentException("ID de tâche invalide: " + id));

            Owner currentUser = ownerRepository.findByEmail(authentication.getName()).orElseThrow();
            Team team = task.getTeam();
            Integer teamId = team.getId();

            boolean isTeamLead = team.getTeamLead().equals(currentUser);
            boolean isAdmin = currentUser.getRole() == Roles.admin ||
                    currentUser.getRole() == Roles.director;

            // Vérifier si l'utilisateur a le droit de supprimer cette tâche
            if (!isTeamLead && !isAdmin) {
                return "redirect:/tasks";
            }

            taskRepository.delete(task);

            redirectAttributes.addFlashAttribute("successMessage", "Tâche supprimée avec succès");
            return "redirect:/tasks/team/" + teamId;
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Erreur lors de la suppression de la tâche: " + e.getMessage());
            return "redirect:/tasks";
        }
    }
}