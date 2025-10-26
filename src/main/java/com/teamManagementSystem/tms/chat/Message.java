package com.teamManagementSystem.tms.chat;

import com.teamManagementSystem.tms.owner.Owner;
import com.teamManagementSystem.tms.team.Team;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "messages")
public class Message {

    @Id
    @GeneratedValue
    private Integer id;

    @Column(nullable = false, length = 1000)
    private String content;

    @Column(nullable = false)
    private LocalDateTime timestamp;

    @ManyToOne
    @JoinColumn(name = "sender_id", nullable = false)
    private Owner sender;

    // Si teamId est null, c'est un message global
    @ManyToOne
    @JoinColumn(name = "team_id")
    private Team team;
}