package com.teamManagementSystem.tms.team;

import com.teamManagementSystem.tms.owner.Owner;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TeamRepository extends JpaRepository<Team, Integer> {
    List<Team> findByTeamLead(Owner teamLead);
    List<Team> findByMembersContaining(Owner member);
}