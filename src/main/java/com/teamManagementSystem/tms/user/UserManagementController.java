package com.teamManagementSystem.tms.user;

import com.teamManagementSystem.tms.owner.Owner;
import com.teamManagementSystem.tms.owner.OwnerRepository;
import com.teamManagementSystem.tms.owner.Roles;
import com.teamManagementSystem.tms.task.Task;
import com.teamManagementSystem.tms.task.TaskRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/users")
@RequiredArgsConstructor
@PreAuthorize("hasAnyAuthority('ROLE_admin', 'ROLE_director', 'ROLE_manager')")
public class UserManagementController {

    private final OwnerRepository ownerRepository;
    private final TaskRepository taskRepository;

    @GetMapping
    public String listUsers(Model model) {
        // Get all users except admins and directors
        List<Owner> users = ownerRepository.findAll().stream()
                .filter(owner -> owner.getRole() != Roles.admin && owner.getRole() != Roles.director)
                .collect(Collectors.toList());

        model.addAttribute("users", users);
        return "users";
    }

    @GetMapping("/edit/{id}")
    public String showEditForm(@PathVariable Integer id, Model model) {
        Owner user = ownerRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Invalid user ID: " + id));

        model.addAttribute("user", user);
        model.addAttribute("roles", Arrays.asList(Roles.director,Roles.manager, Roles.supervisor, Roles.staff));
        return "edit-user";
    }

    @PostMapping("/update/{id}")
    public String updateUser(@PathVariable Integer id, @ModelAttribute Owner updatedUser,
                             RedirectAttributes redirectAttributes) {
        Owner user = ownerRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Invalid user ID: " + id));

        // Only update fields that should be editable
        user.setFirstname(updatedUser.getFirstname());
        user.setLastname(updatedUser.getLastname());
        user.setEmail(updatedUser.getEmail());
        user.setAddress(updatedUser.getAddress());

        // Only allow changing to non-admin and non-director roles
        if (!updatedUser.getRole().equals(Roles.admin) && !updatedUser.getRole().equals(Roles.director)) {
            user.setRole(updatedUser.getRole());
        }

        ownerRepository.save(user);
        redirectAttributes.addFlashAttribute("successMessage", "User updated successfully");
        return "redirect:/users";
    }

    @GetMapping("/delete/{id}")
    public String deleteUser(@PathVariable Integer id, RedirectAttributes redirectAttributes) {
        Owner user = ownerRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Invalid user ID: " + id));

        // Prevent deletion of admin and director users
        if (user.getRole() == Roles.admin || user.getRole() == Roles.director) {
            redirectAttributes.addFlashAttribute("errorMessage",
                    "Cannot delete users with admin or director roles");
            return "redirect:/users";
        }

        // Check if the user has any assigned tasks
        List<Task> userTasks = taskRepository.findByAssignee(user);
        if (!userTasks.isEmpty()) {
            redirectAttributes.addFlashAttribute("errorMessage",
                    "Cannot delete user. User still has " + userTasks.size() + " tasks to complete.");
            return "redirect:/users";
        }

        ownerRepository.delete(user);
        redirectAttributes.addFlashAttribute("successMessage", "User deleted successfully");
        return "redirect:/users";
    }
}