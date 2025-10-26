    package com.teamManagementSystem.tms.task;

    import com.teamManagementSystem.tms.owner.Owner;
    import com.teamManagementSystem.tms.team.Team;
    import org.springframework.data.jpa.repository.JpaRepository;

    import java.util.List;

    public interface TaskRepository extends JpaRepository<Task, Integer> {
        List<Task> findByTeam(Team team);
        List<Task> findByAssignee(Owner assignee);
        List<Task> findByTeamAndAssignee(Team team, Owner assignee);
    }