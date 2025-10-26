    package com.teamManagementSystem.tms.team;

    import com.teamManagementSystem.tms.owner.Owner;
    import com.teamManagementSystem.tms.task.Task;
    import jakarta.persistence.*;
    import lombok.*;

    import java.time.LocalDateTime;
    import java.util.HashSet;
    import java.util.Set;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @Entity
    @Table(name = "teams")
    public class Team {

        @Id
        @GeneratedValue
        private Integer id;

        @Column(nullable = false)
        private String name;

        private String description;

        @Column(nullable = false)
        private LocalDateTime createdAt;

        // Relation avec le créateur/responsable de l'équipe
        @ManyToOne
        @JoinColumn(name = "owner_id", nullable = false)
        private Owner teamLead;

        // Relation avec les membres de l'équipe
        @ManyToMany
        @JoinTable(
                name = "team_members",
                joinColumns = @JoinColumn(name = "team_id"),
                inverseJoinColumns = @JoinColumn(name = "owner_id")
        )
        private Set<Owner> members = new HashSet<>();

        // Relation avec les tâches
        @OneToMany(mappedBy = "team", cascade = CascadeType.ALL, orphanRemoval = true)
        private Set<Task> tasks = new HashSet<>();
    }