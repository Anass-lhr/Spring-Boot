package com.teamManagementSystem.tms.chat;

import com.teamManagementSystem.tms.team.Team;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface MessageRepository extends JpaRepository<Message, Integer> {
    // Change from Desc to Asc to get oldest messages first
    List<Message> findByTeamIsNullOrderByTimestampAsc();
    List<Message> findByTeamOrderByTimestampAsc(Team team);
}