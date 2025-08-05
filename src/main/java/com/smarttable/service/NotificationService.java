package com.smarttable.service;

import com.smarttable.dto.ServiceRequestDto;
import com.smarttable.entity.RestaurantTable;
import com.smarttable.entity.ServiceRequest;
import com.smarttable.model.UserRole;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;

@Service
public class NotificationService {
    
    private static final String SERVICE_REQUEST_TOPIC = "service-requests";
    private static final String CLEANING_REQUEST_TOPIC = "cleaning-requests";
    private static final String TABLE_STATUS_TOPIC = "table-status-updates";
    
    @Autowired
    private KafkaTemplate<String, Object> kafkaTemplate;
    
    @Autowired
    private SimpMessagingTemplate messagingTemplate;
    
    public void notifyServiceRequest(ServiceRequest serviceRequest) {
        ServiceRequestDto dto = convertToDto(serviceRequest);
        
        // Send to Kafka for persistence and processing
        kafkaTemplate.send(SERVICE_REQUEST_TOPIC, dto);
        
        // Send real-time notification via WebSocket
        String destination = determineWebSocketDestination(serviceRequest.getRequestType());
        messagingTemplate.convertAndSend(destination, dto);
        
        // Send notification to specific user if assigned
        if (serviceRequest.getAssignedTo() != null) {
            messagingTemplate.convertAndSendToUser(
                serviceRequest.getAssignedTo().getUsername(),
                "/queue/requests",
                dto
            );
        }
    }
    
    public void notifyCleaningNeeded(RestaurantTable table) {
        Map<String, Object> cleaningRequest = new HashMap<>();
        cleaningRequest.put("tableId", table.getId());
        cleaningRequest.put("tableNumber", table.getTableNumber());
        cleaningRequest.put("location", table.getLocation());
        cleaningRequest.put("timestamp", System.currentTimeMillis());
        
        // Send to Kafka
        kafkaTemplate.send(CLEANING_REQUEST_TOPIC, cleaningRequest);
        
        // Send real-time notification to cleaning staff
        messagingTemplate.convertAndSend("/topic/cleaning", cleaningRequest);
    }
    
    public void notifyTableStatusUpdate(Long tableId, String tableNumber, String status) {
        Map<String, Object> statusUpdate = new HashMap<>();
        statusUpdate.put("tableId", tableId);
        statusUpdate.put("tableNumber", tableNumber);
        statusUpdate.put("status", status);
        statusUpdate.put("timestamp", System.currentTimeMillis());
        
        // Send to Kafka
        kafkaTemplate.send(TABLE_STATUS_TOPIC, statusUpdate);
        
        // Send real-time notification
        messagingTemplate.convertAndSend("/topic/table-status", statusUpdate);
    }
    
    public void notifyRequestUpdate(ServiceRequest serviceRequest) {
        ServiceRequestDto dto = convertToDto(serviceRequest);
        
        // Send to WebSocket subscribers
        messagingTemplate.convertAndSend("/topic/request-updates", dto);
        
        // Send to assigned user if exists
        if (serviceRequest.getAssignedTo() != null) {
            messagingTemplate.convertAndSendToUser(
                serviceRequest.getAssignedTo().getUsername(),
                "/queue/request-updates",
                dto
            );
        }
    }
    
    public void broadcastToRole(String message, UserRole role) {
        Map<String, Object> notification = new HashMap<>();
        notification.put("message", message);
        notification.put("timestamp", System.currentTimeMillis());
        notification.put("targetRole", role.name());
        
        String destination = "/topic/" + role.name().toLowerCase();
        messagingTemplate.convertAndSend(destination, notification);
    }
    
    private String determineWebSocketDestination(String requestType) {
        return switch (requestType.toUpperCase()) {
            case "WAITER" -> "/topic/waiter-requests";
            case "CLEANING" -> "/topic/cleaning-requests";
            case "MANAGER" -> "/topic/manager-requests";
            default -> "/topic/general-requests";
        };
    }
    
    private ServiceRequestDto convertToDto(ServiceRequest serviceRequest) {
        ServiceRequestDto dto = new ServiceRequestDto();
        dto.setId(serviceRequest.getId());
        dto.setTableId(serviceRequest.getTable().getId());
        dto.setTableNumber(serviceRequest.getTable().getTableNumber());
        dto.setRequestType(serviceRequest.getRequestType());
        dto.setMessage(serviceRequest.getMessage());
        dto.setPriority(serviceRequest.getPriority());
        dto.setStatus(serviceRequest.getStatus());
        dto.setRequestedAt(serviceRequest.getRequestedAt());
        dto.setAssignedAt(serviceRequest.getAssignedAt());
        dto.setCompletedAt(serviceRequest.getCompletedAt());
        dto.setEstimatedCompletion(serviceRequest.getEstimatedCompletion());
        
        if (serviceRequest.getAssignedTo() != null) {
            dto.setAssignedToId(serviceRequest.getAssignedTo().getId());
            dto.setAssignedToName(serviceRequest.getAssignedTo().getFirstName() + " " + 
                                 serviceRequest.getAssignedTo().getLastName());
        }
        
        return dto;
    }
}