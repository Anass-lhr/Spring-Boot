package com.teamManagementSystem.tms.signal;

import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

@Data
@NoArgsConstructor
public class SignalDetailsDTO {
    private Long id;
    private String title;
    private String description;
    private String senderName;
    private String urgencyLevel;
    private String status;
    private LocalDateTime createdAt;
    private LocalDateTime resolvedAt;
    private List<Long> photoIds;
}