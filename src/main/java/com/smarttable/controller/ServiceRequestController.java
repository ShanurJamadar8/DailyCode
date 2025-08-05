package com.smarttable.controller;

import com.smarttable.dto.ServiceRequestDto;
import com.smarttable.entity.ServiceRequest;
import com.smarttable.model.ServiceRequestStatus;
import com.smarttable.service.ServiceRequestService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/service-requests")
@CrossOrigin(origins = "*", maxAge = 3600)
public class ServiceRequestController {
    
    @Autowired
    private ServiceRequestService serviceRequestService;
    
    // Public endpoints for customers
    
    @PostMapping
    public ResponseEntity<?> createServiceRequest(@Valid @RequestBody ServiceRequestDto requestDto) {
        try {
            ServiceRequest serviceRequest = serviceRequestService.createServiceRequest(requestDto);
            return ResponseEntity.ok(Map.of(
                "success", true,
                "message", "Service request created successfully",
                "requestId", serviceRequest.getId()
            ));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of(
                "success", false,
                "message", e.getMessage()
            ));
        }
    }
    
    @GetMapping("/table/{tableId}")
    public ResponseEntity<List<ServiceRequest>> getRequestsByTable(@PathVariable Long tableId) {
        return ResponseEntity.ok(serviceRequestService.getRequestsByTable(tableId));
    }
    
    @GetMapping("/{requestId}")
    public ResponseEntity<?> getRequestById(@PathVariable Long requestId) {
        Optional<ServiceRequest> request = serviceRequestService.getRequestById(requestId);
        if (request.isPresent()) {
            return ResponseEntity.ok(request.get());
        } else {
            return ResponseEntity.notFound().build();
        }
    }
    
    // Staff endpoints - require authentication
    
    @GetMapping("/pending")
    @PreAuthorize("hasRole('ADMIN') or hasRole('WAITER') or hasRole('CLEANING_STAFF')")
    public ResponseEntity<List<ServiceRequest>> getPendingRequests() {
        return ResponseEntity.ok(serviceRequestService.getPendingRequests());
    }
    
    @GetMapping("/type/{requestType}")
    @PreAuthorize("hasRole('ADMIN') or hasRole('WAITER') or hasRole('CLEANING_STAFF')")
    public ResponseEntity<List<ServiceRequest>> getRequestsByType(@PathVariable String requestType) {
        return ResponseEntity.ok(serviceRequestService.getRequestsByType(requestType));
    }
    
    @GetMapping("/cleaning/pending")
    @PreAuthorize("hasRole('ADMIN') or hasRole('CLEANING_STAFF')")
    public ResponseEntity<List<ServiceRequest>> getPendingCleaningRequests() {
        return ResponseEntity.ok(serviceRequestService.getPendingCleaningRequests());
    }
    
    @GetMapping("/user/{userId}")
    @PreAuthorize("hasRole('ADMIN') or hasRole('WAITER') or hasRole('CLEANING_STAFF')")
    public ResponseEntity<List<ServiceRequest>> getRequestsByUser(@PathVariable Long userId) {
        return ResponseEntity.ok(serviceRequestService.getRequestsByUser(userId));
    }
    
    @GetMapping("/user/{userId}/active")
    @PreAuthorize("hasRole('ADMIN') or hasRole('WAITER') or hasRole('CLEANING_STAFF')")
    public ResponseEntity<List<ServiceRequest>> getActiveRequestsByUser(@PathVariable Long userId) {
        return ResponseEntity.ok(serviceRequestService.getActiveRequestsByUser(userId));
    }
    
    @PostMapping("/{requestId}/assign/{userId}")
    @PreAuthorize("hasRole('ADMIN') or hasRole('WAITER') or hasRole('CLEANING_STAFF')")
    public ResponseEntity<?> assignRequest(@PathVariable Long requestId, @PathVariable Long userId) {
        try {
            ServiceRequest serviceRequest = serviceRequestService.assignRequest(requestId, userId);
            return ResponseEntity.ok(Map.of(
                "success", true,
                "message", "Request assigned successfully",
                "request", serviceRequest
            ));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of(
                "success", false,
                "message", e.getMessage()
            ));
        }
    }
    
    @PutMapping("/{requestId}/status")
    @PreAuthorize("hasRole('ADMIN') or hasRole('WAITER') or hasRole('CLEANING_STAFF')")
    public ResponseEntity<?> updateRequestStatus(@PathVariable Long requestId,
                                                @RequestParam ServiceRequestStatus status) {
        try {
            ServiceRequest serviceRequest = serviceRequestService.updateRequestStatus(requestId, status);
            return ResponseEntity.ok(Map.of(
                "success", true,
                "message", "Request status updated successfully",
                "request", serviceRequest
            ));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of(
                "success", false,
                "message", e.getMessage()
            ));
        }
    }
    
    @PostMapping("/{requestId}/cancel")
    public ResponseEntity<?> cancelRequest(@PathVariable Long requestId) {
        try {
            serviceRequestService.cancelRequest(requestId);
            return ResponseEntity.ok(Map.of(
                "success", true,
                "message", "Request cancelled successfully"
            ));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of(
                "success", false,
                "message", e.getMessage()
            ));
        }
    }
    
    // Special endpoints for different request types
    
    @PostMapping("/waiter")
    public ResponseEntity<?> callWaiter(@RequestParam Long tableId,
                                       @RequestParam(required = false) String message) {
        ServiceRequestDto requestDto = new ServiceRequestDto();
        requestDto.setTableId(tableId);
        requestDto.setRequestType("WAITER");
        requestDto.setMessage(message != null ? message : "Customer needs assistance");
        requestDto.setPriority("NORMAL");
        
        try {
            ServiceRequest serviceRequest = serviceRequestService.createServiceRequest(requestDto);
            return ResponseEntity.ok(Map.of(
                "success", true,
                "message", "Waiter called successfully",
                "requestId", serviceRequest.getId(),
                "estimatedTime", "5-10 minutes"
            ));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of(
                "success", false,
                "message", e.getMessage()
            ));
        }
    }
    
    @PostMapping("/cleaning")
    @PreAuthorize("hasRole('ADMIN') or hasRole('WAITER')")
    public ResponseEntity<?> requestCleaning(@RequestParam Long tableId,
                                           @RequestParam(required = false) String message) {
        ServiceRequestDto requestDto = new ServiceRequestDto();
        requestDto.setTableId(tableId);
        requestDto.setRequestType("CLEANING");
        requestDto.setMessage(message != null ? message : "Table needs cleaning");
        requestDto.setPriority("NORMAL");
        
        try {
            ServiceRequest serviceRequest = serviceRequestService.createServiceRequest(requestDto);
            return ResponseEntity.ok(Map.of(
                "success", true,
                "message", "Cleaning request created successfully",
                "requestId", serviceRequest.getId()
            ));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of(
                "success", false,
                "message", e.getMessage()
            ));
        }
    }
    
    @PostMapping("/emergency")
    public ResponseEntity<?> createEmergencyRequest(@RequestParam Long tableId,
                                                   @RequestParam String message) {
        ServiceRequestDto requestDto = new ServiceRequestDto();
        requestDto.setTableId(tableId);
        requestDto.setRequestType("EMERGENCY");
        requestDto.setMessage(message);
        requestDto.setPriority("URGENT");
        
        try {
            ServiceRequest serviceRequest = serviceRequestService.createServiceRequest(requestDto);
            return ResponseEntity.ok(Map.of(
                "success", true,
                "message", "Emergency request created successfully",
                "requestId", serviceRequest.getId(),
                "priority", "URGENT"
            ));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of(
                "success", false,
                "message", e.getMessage()
            ));
        }
    }
}