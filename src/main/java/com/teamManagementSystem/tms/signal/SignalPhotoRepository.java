package com.teamManagementSystem.tms.signal;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface SignalPhotoRepository extends JpaRepository<SignalPhoto, Long> {

    List<SignalPhoto> findBySignalId(Long signalId);

    void deleteBySignalId(Long signalId);
}