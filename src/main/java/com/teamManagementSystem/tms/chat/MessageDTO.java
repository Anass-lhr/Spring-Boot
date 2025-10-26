package com.teamManagementSystem.tms.chat;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
class MessageDTO {
    private Integer id;
    private String content;
    private LocalDateTime timestamp;
    private String senderFirstname;
    private String senderLastname;
    private String senderRole;
}