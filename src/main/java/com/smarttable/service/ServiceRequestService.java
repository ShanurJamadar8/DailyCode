package com.smarttable.service;

import com.smarttable.dto.ServiceRequestDto;
import com.smarttable.entity.RestaurantTable;
import com.smarttable.entity.ServiceRequest;
import com.smarttable.entity.User;
import com.smarttable.model.ServiceRequestStatus;
import com.smarttable.model.UserRole;
import com.smarttable.repository.RestaurantTableRepository;
import com.smarttable.repository.ServiceRequestRepository;
import com.smarttable.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
@Transactional
public class ServiceRequestService {
    
    @Autowired
    private ServiceRequestRepository serviceRequestRepository;
    
    @Autowired
    private RestaurantTableRepository tableRepository;
    
    @Autowired
    private UserRepository userRepository;
    
    @Autowired
    private TableCacheService cacheService;
    
    @Autowired
    private NotificationService notificationService;
    
    public ServiceRequest createServiceRequest(ServiceRequestDto requestDto) {
        // Check if table exists
        Optional<RestaurantTable> tableOpt = tableRepository.findById(requestDto.getTableId());
        if (tableOpt.isEmpty()) {
            throw new RuntimeException("Table not found");
        }
        
        RestaurantTable table = tableOpt.get();
        
        // Check cooldown period
        if (cacheService.isInCooldown(table.getId())) {
            long remainingSeconds = cacheService.getCooldownRemaining(table.getId());
            throw new RuntimeException("Please wait " + remainingSeconds + " seconds before making another request");
        }
        
        // Check for existing active requests
        List<ServiceRequestStatus> activeStatuses = List.of(
            ServiceRequestStatus.PENDING, 
            ServiceRequestStatus.ASSIGNED, 
            ServiceRequestStatus.IN_PROGRESS
        );
        
        List<ServiceRequest> activeRequests = serviceRequestRepository
            .findActiveRequestsByTable(table.getId(), activeStatuses);
        
        if (!activeRequests.isEmpty() && "WAITER".equals(requestDto.getRequestType())) {
            throw new RuntimeException("There is already an active service request for this table");
        }
        
        // Create the service request
        ServiceRequest serviceRequest = new ServiceRequest();
        serviceRequest.setTable(table);
        serviceRequest.setRequestType(requestDto.getRequestType());
        serviceRequest.setMessage(requestDto.getMessage());
        serviceRequest.setPriority(requestDto.getPriority() != null ? requestDto.getPriority() : "NORMAL");
        serviceRequest.setStatus(ServiceRequestStatus.PENDING);
        
        ServiceRequest savedRequest = serviceRequestRepository.save(serviceRequest);
        
        // Set cooldown
        cacheService.setRequestCooldown(table.getId());
        
        // Auto-assign if possible
        autoAssignRequest(savedRequest);
        
        // Send notifications
        notificationService.notifyServiceRequest(savedRequest);
        
        return savedRequest;
    }
    
    public ServiceRequest assignRequest(Long requestId, Long userId) {
        Optional<ServiceRequest> requestOpt = serviceRequestRepository.findById(requestId);
        if (requestOpt.isEmpty()) {
            throw new RuntimeException("Service request not found");
        }
        
        Optional<User> userOpt = userRepository.findById(userId);
        if (userOpt.isEmpty()) {
            throw new RuntimeException("User not found");
        }
        
        ServiceRequest serviceRequest = requestOpt.get();
        User user = userOpt.get();
        
        if (serviceRequest.getStatus() != ServiceRequestStatus.PENDING) {
            throw new RuntimeException("Request is not in pending status");
        }
        
        // Validate user role for request type
        if (!isValidAssignment(serviceRequest.getRequestType(), user.getRole())) {
            throw new RuntimeException("User role does not match request type");
        }
        
        serviceRequest.setAssignedTo(user);
        serviceRequest.setStatus(ServiceRequestStatus.ASSIGNED);
        serviceRequest.setAssignedAt(LocalDateTime.now());
        
        ServiceRequest savedRequest = serviceRequestRepository.save(serviceRequest);
        
        // Notify about assignment
        notificationService.notifyRequestUpdate(savedRequest);
        
        return savedRequest;
    }
    
    public ServiceRequest updateRequestStatus(Long requestId, ServiceRequestStatus status) {
        Optional<ServiceRequest> requestOpt = serviceRequestRepository.findById(requestId);
        if (requestOpt.isEmpty()) {
            throw new RuntimeException("Service request not found");
        }
        
        ServiceRequest serviceRequest = requestOpt.get();
        ServiceRequestStatus oldStatus = serviceRequest.getStatus();
        
        serviceRequest.setStatus(status);
        
        if (status == ServiceRequestStatus.COMPLETED) {
            serviceRequest.setCompletedAt(LocalDateTime.now());
        }
        
        ServiceRequest savedRequest = serviceRequestRepository.save(serviceRequest);
        
        // Notify about status change
        notificationService.notifyRequestUpdate(savedRequest);
        
        return savedRequest;
    }
    
    public List<ServiceRequest> getPendingRequests() {
        return serviceRequestRepository.findByStatus(ServiceRequestStatus.PENDING);
    }
    
    public List<ServiceRequest> getRequestsByTable(Long tableId) {
        return serviceRequestRepository.findByTableId(tableId);
    }
    
    public List<ServiceRequest> getRequestsByUser(Long userId) {
        Optional<User> userOpt = userRepository.findById(userId);
        if (userOpt.isEmpty()) {
            throw new RuntimeException("User not found");
        }
        
        return serviceRequestRepository.findByAssignedTo(userOpt.get());
    }
    
    public List<ServiceRequest> getActiveRequestsByUser(Long userId) {
        List<ServiceRequestStatus> activeStatuses = List.of(
            ServiceRequestStatus.ASSIGNED, 
            ServiceRequestStatus.IN_PROGRESS
        );
        
        return serviceRequestRepository.findActiveRequestsByUser(userId, activeStatuses);
    }
    
    public List<ServiceRequest> getRequestsByType(String requestType) {
        return serviceRequestRepository.findByRequestType(requestType);
    }
    
    public List<ServiceRequest> getPendingCleaningRequests() {
        return serviceRequestRepository.findByStatusAndRequestType(
            ServiceRequestStatus.PENDING, "CLEANING"
        );
    }
    
    public Optional<ServiceRequest> getRequestById(Long requestId) {
        return serviceRequestRepository.findById(requestId);
    }
    
    public void cancelRequest(Long requestId) {
        Optional<ServiceRequest> requestOpt = serviceRequestRepository.findById(requestId);
        if (requestOpt.isEmpty()) {
            throw new RuntimeException("Service request not found");
        }
        
        ServiceRequest serviceRequest = requestOpt.get();
        
        if (serviceRequest.getStatus() == ServiceRequestStatus.COMPLETED) {
            throw new RuntimeException("Cannot cancel completed request");
        }
        
        serviceRequest.setStatus(ServiceRequestStatus.CANCELLED);
        ServiceRequest savedRequest = serviceRequestRepository.save(serviceRequest);
        
        notificationService.notifyRequestUpdate(savedRequest);
    }
    
    private void autoAssignRequest(ServiceRequest serviceRequest) {
        UserRole targetRole = determineTargetRole(serviceRequest.getRequestType());
        if (targetRole == null) return;
        
        List<User> availableUsers = userRepository.findActiveUsersByRole(targetRole);
        if (availableUsers.isEmpty()) return;
        
        // Simple round-robin assignment (could be enhanced with load balancing)
        User assignedUser = availableUsers.get(0);
        
        serviceRequest.setAssignedTo(assignedUser);
        serviceRequest.setStatus(ServiceRequestStatus.ASSIGNED);
        serviceRequest.setAssignedAt(LocalDateTime.now());
        
        serviceRequestRepository.save(serviceRequest);
    }
    
    private UserRole determineTargetRole(String requestType) {
        return switch (requestType.toUpperCase()) {
            case "WAITER" -> UserRole.WAITER;
            case "CLEANING" -> UserRole.CLEANING_STAFF;
            case "MANAGER" -> UserRole.ADMIN;
            default -> null;
        };
    }
    
    private boolean isValidAssignment(String requestType, UserRole userRole) {
        UserRole targetRole = determineTargetRole(requestType);
        return targetRole == userRole || userRole == UserRole.ADMIN;
    }
}