package com.teamManagementSystem.tms.signal;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface SignalRepository extends JpaRepository<Signal, Long> {

    List<Signal> findByRecipientRole(String recipientRole);

    List<Signal> findBySenderId(Integer senderId);

    List<Signal> findByStatus(SignalStatus status);

    List<Signal> findByUrgencyLevel(UrgencyLevel urgencyLevel);

    List<Signal> findByRecipientRoleAndStatus(String recipientRole, SignalStatus status);

    List<Signal> findByRecipientRoleAndUrgencyLevel(String recipientRole, UrgencyLevel urgencyLevel);

    List<Signal> findByRecipientRoleAndStatusAndUrgencyLevel(String recipientRole, SignalStatus status, UrgencyLevel urgencyLevel);
}