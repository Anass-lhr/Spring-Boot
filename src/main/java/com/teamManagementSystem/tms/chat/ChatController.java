package com.teamManagementSystem.tms.chat;

import com.teamManagementSystem.tms.owner.Owner;
import com.teamManagementSystem.tms.owner.OwnerRepository;
import com.teamManagementSystem.tms.team.Team;
import com.teamManagementSystem.tms.team.TeamRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.messaging.handler.annotation.DestinationVariable;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.SendTo;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.time.LocalDateTime;
import java.util.List;

@Controller
@RequiredArgsConstructor
public class ChatController {

    private final MessageRepository messageRepository;
    private final OwnerRepository ownerRepository;
    private final TeamRepository teamRepository;

    @GetMapping("/chat")
    public String showDefaultChat(Authentication authentication) {
        // Redirect to global chat by default
        return "redirect:/chat/global";
    }

    @GetMapping("/chat/global")
    public String showGlobalChat(Model model, Authentication authentication) {
        Owner currentUser = ownerRepository.findByEmail(authentication.getName()).orElseThrow();
        // Using the new method with Asc ordering
        List<Message> messages = messageRepository.findByTeamIsNullOrderByTimestampAsc();
        List<Team> userTeams = teamRepository.findByMembersContaining(currentUser);

        model.addAttribute("messages", messages);
        model.addAttribute("currentUser", currentUser);
        model.addAttribute("teams", userTeams);
        model.addAttribute("activeChat", "global");
        // Add this to make it clear there's no active team
        model.addAttribute("activeTeam", null);

        return "chat";
    }

    @GetMapping("/chat/team/{teamId}")
    @Transactional
    public String showTeamChat(@PathVariable Integer teamId, Model model, Authentication authentication) {
        Owner currentUser = ownerRepository.findByEmail(authentication.getName()).orElseThrow();
        Team team = teamRepository.findById(teamId)
                .orElseThrow(() -> new IllegalArgumentException("Invalid team ID: " + teamId));

        // Check if the user is a member of the team
        if (!team.getMembers().contains(currentUser)) {
            return "redirect:/chat/global";
        }

        // Using the new method with Asc ordering
        List<Message> messages = messageRepository.findByTeamOrderByTimestampAsc(team);
        List<Team> userTeams = teamRepository.findByMembersContaining(currentUser);

        model.addAttribute("messages", messages);
        model.addAttribute("currentUser", currentUser);
        model.addAttribute("teams", userTeams);
        model.addAttribute("activeChat", "team-" + teamId);
        model.addAttribute("activeTeam", team);

        return "chat";
    }

    @MessageMapping("/chat.sendMessage")
    @SendTo("/topic/global")
    public MessageDTO sendGlobalMessage(MessageRequest messageRequest, Authentication authentication) {
        Owner sender = ownerRepository.findByEmail(authentication.getName()).orElseThrow();

        Message message = Message.builder()
                .content(messageRequest.getContent())
                .sender(sender)
                .timestamp(LocalDateTime.now())
                .team(null) // Explicitly set team to null for global messages
                .build();

        messageRepository.save(message);

        return MessageDTO.builder()
                .id(message.getId())
                .content(message.getContent())
                .timestamp(message.getTimestamp())
                .senderFirstname(sender.getFirstname())
                .senderLastname(sender.getLastname())
                .senderRole(sender.getRole().toString())
                .build();
    }

    @MessageMapping("/chat.sendTeamMessage/{teamId}")
    @SendTo("/topic/team/{teamId}")
    @Transactional
    public MessageDTO sendTeamMessage(@DestinationVariable Integer teamId,
                                      MessageRequest messageRequest,
                                      Authentication authentication) {
        Owner sender = ownerRepository.findByEmail(authentication.getName()).orElseThrow();
        Team team = teamRepository.findById(teamId).orElseThrow();

        // Check if the user is a member of the team
        if (!team.getMembers().contains(sender)) {
            throw new IllegalStateException("You are not a member of this team");
        }

        Message message = Message.builder()
                .content(messageRequest.getContent())
                .sender(sender)
                .team(team)
                .timestamp(LocalDateTime.now())
                .build();

        messageRepository.save(message);

        return MessageDTO.builder()
                .id(message.getId())
                .content(message.getContent())
                .timestamp(message.getTimestamp())
                .senderFirstname(sender.getFirstname())
                .senderLastname(sender.getLastname())
                .senderRole(sender.getRole().toString())
                .build();
    }
}