package com.teamManagementSystem.tms.team;

import com.teamManagementSystem.tms.owner.Owner;
import com.teamManagementSystem.tms.owner.OwnerRepository;
import com.teamManagementSystem.tms.owner.Roles;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/teams")
@RequiredArgsConstructor
public class TeamController {

    private final TeamRepository teamRepository;
    private final OwnerRepository ownerRepository;

    @GetMapping
    public String listTeams(Model model, Authentication authentication) {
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

        model.addAttribute("teams", teams);
        model.addAttribute("currentUser", currentUser);
        model.addAttribute("mode", "list");
        return "teams/list";
    }

    @GetMapping("/create")
    @PreAuthorize("hasAnyAuthority('ROLE_admin', 'ROLE_director', 'ROLE_manager')")
    public String showCreateForm(Model model, Authentication authentication) {
        Owner currentUser = ownerRepository.findByEmail(authentication.getName()).orElseThrow();
        model.addAttribute("team", new Team());
        model.addAttribute("availableMembers", ownerRepository.findAll());
        model.addAttribute("selectedMemberIds", List.of());
        model.addAttribute("currentUser", currentUser);
        model.addAttribute("mode", "create");
        return "teams/list";
    }

    @PostMapping("/create")
    @PreAuthorize("hasAnyAuthority('ROLE_admin', 'ROLE_director', 'ROLE_manager')")
    public String createTeam(@ModelAttribute Team team,
                             @RequestParam(required = false, defaultValue = "") List<Integer> memberIds,
                             Authentication authentication,
                             RedirectAttributes redirectAttributes) {
        Owner currentUser = ownerRepository.findByEmail(authentication.getName()).orElseThrow();

        try {
            team.setTeamLead(currentUser);
            team.setCreatedAt(LocalDateTime.now());

            // Ajouter les membres sélectionnés
            for (Integer id : memberIds) {
                ownerRepository.findById(id).ifPresent(member -> team.getMembers().add(member));
            }

            // S'assurer que le leader est aussi membre
            team.getMembers().add(currentUser);

            teamRepository.save(team);
            redirectAttributes.addFlashAttribute("successMessage", "Équipe créée avec succès");
            return "redirect:/teams";
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Erreur lors de la création de l'équipe: " + e.getMessage());
            return "redirect:/teams";
        }
    }

    @GetMapping("/{id}")
    public String viewTeam(@PathVariable Integer id, Model model, Authentication authentication) {
        Team team = teamRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("ID d'équipe invalide: " + id));

        Owner currentUser = ownerRepository.findByEmail(authentication.getName()).orElseThrow();
        boolean isMember = team.getMembers().contains(currentUser);
        boolean canManage = currentUser.getRole() == Roles.admin ||
                currentUser.getRole() == Roles.director ||
                currentUser.getRole() == Roles.manager ||
                team.getTeamLead().equals(currentUser);

        model.addAttribute("team", team);
        model.addAttribute("isMember", isMember);
        model.addAttribute("canManage", canManage);
        model.addAttribute("currentUser", currentUser);
        model.addAttribute("mode", "view");
        return "teams/list";
    }

    @GetMapping("/{id}/edit")
    @PreAuthorize("hasAnyAuthority('ROLE_admin', 'ROLE_director', 'ROLE_manager')")
    public String showEditForm(@PathVariable Integer id, Model model, Authentication authentication) {
        Team team = teamRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("ID d'équipe invalide: " + id));

        Owner currentUser = ownerRepository.findByEmail(authentication.getName()).orElseThrow();
        if (!team.getTeamLead().equals(currentUser) &&
                currentUser.getRole() != Roles.admin &&
                currentUser.getRole() != Roles.director) {
            return "redirect:/teams";
        }

        model.addAttribute("team", team);
        model.addAttribute("availableMembers", ownerRepository.findAll());
        model.addAttribute("selectedMemberIds",
                team.getMembers().stream()
                        .map(Owner::getId)
                        .collect(Collectors.toList()));
        model.addAttribute("currentUser", currentUser);
        model.addAttribute("mode", "edit");
        return "teams/list";
    }

    @PostMapping("/{id}/edit")
    @PreAuthorize("hasAnyAuthority('ROLE_admin', 'ROLE_director', 'ROLE_manager')")
    public String updateTeam(@PathVariable Integer id,
                             @ModelAttribute Team updatedTeam,
                             @RequestParam(required = false, defaultValue = "") List<Integer> memberIds,
                             Authentication authentication,
                             RedirectAttributes redirectAttributes) {
        try {
            Team team = teamRepository.findById(id)
                    .orElseThrow(() -> new IllegalArgumentException("ID d'équipe invalide: " + id));

            Owner currentUser = ownerRepository.findByEmail(authentication.getName()).orElseThrow();
            if (!team.getTeamLead().equals(currentUser) &&
                    currentUser.getRole() != Roles.admin &&
                    currentUser.getRole() != Roles.director) {
                return "redirect:/teams";
            }

            team.setName(updatedTeam.getName());
            team.setDescription(updatedTeam.getDescription());

            // Mettre à jour les membres
            team.getMembers().clear();
            for (Integer memberId : memberIds) {
                ownerRepository.findById(memberId).ifPresent(member -> team.getMembers().add(member));
            }

            // S'assurer que le leader est toujours membre
            team.getMembers().add(team.getTeamLead());

            teamRepository.save(team);
            redirectAttributes.addFlashAttribute("successMessage", "Équipe mise à jour avec succès");
            return "redirect:/teams/" + id;
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Erreur lors de la mise à jour de l'équipe: " + e.getMessage());
            return "redirect:/teams/" + id + "/edit";
        }
    }

    @GetMapping("/{id}/delete")
    @PreAuthorize("hasAnyAuthority('ROLE_admin', 'ROLE_director', 'ROLE_manager')")
    public String deleteTeam(@PathVariable Integer id, Authentication authentication,
                             RedirectAttributes redirectAttributes) {
        try {
            Team team = teamRepository.findById(id)
                    .orElseThrow(() -> new IllegalArgumentException("ID d'équipe invalide: " + id));

            Owner currentUser = ownerRepository.findByEmail(authentication.getName()).orElseThrow();
            if (!team.getTeamLead().equals(currentUser) &&
                    currentUser.getRole() != Roles.admin &&
                    currentUser.getRole() != Roles.director) {
                return "redirect:/teams";
            }

            teamRepository.delete(team);
            redirectAttributes.addFlashAttribute("successMessage", "Équipe supprimée avec succès");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Erreur lors de la suppression de l'équipe: " + e.getMessage());
        }
        return "redirect:/teams";
    }

    @GetMapping("/api/teams/{id}/members")
    @ResponseBody
    public List<Owner> getTeamMembers(@PathVariable Integer id) {
        return teamRepository.findById(id)
                .map(team -> new ArrayList<>(team.getMembers()))
                .orElse(new ArrayList<>());
    }

}