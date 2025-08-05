package com.smarttable.repository;

import com.smarttable.entity.ServiceRequest;
import com.smarttable.entity.User;
import com.smarttable.model.ServiceRequestStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface ServiceRequestRepository extends JpaRepository<ServiceRequest, Long> {
    
    List<ServiceRequest> findByStatus(ServiceRequestStatus status);
    
    List<ServiceRequest> findByTableId(Long tableId);
    
    List<ServiceRequest> findByAssignedTo(User assignedTo);
    
    List<ServiceRequest> findByRequestType(String requestType);
    
    @Query("SELECT sr FROM ServiceRequest sr WHERE sr.status = :status AND sr.requestType = :requestType")
    List<ServiceRequest> findByStatusAndRequestType(@Param("status") ServiceRequestStatus status, 
                                                    @Param("requestType") String requestType);
    
    @Query("SELECT sr FROM ServiceRequest sr WHERE sr.table.id = :tableId AND sr.status IN :statuses")
    List<ServiceRequest> findActiveRequestsByTable(@Param("tableId") Long tableId, 
                                                   @Param("statuses") List<ServiceRequestStatus> statuses);
    
    @Query("SELECT sr FROM ServiceRequest sr WHERE sr.requestedAt >= :since AND sr.table.id = :tableId")
    List<ServiceRequest> findRecentRequestsByTable(@Param("tableId") Long tableId, 
                                                   @Param("since") LocalDateTime since);
    
    @Query("SELECT COUNT(sr) FROM ServiceRequest sr WHERE sr.status = :status")
    Long countByStatus(@Param("status") ServiceRequestStatus status);
    
    @Query("SELECT sr FROM ServiceRequest sr WHERE sr.assignedTo.id = :userId AND sr.status IN :statuses ORDER BY sr.requestedAt ASC")
    List<ServiceRequest> findActiveRequestsByUser(@Param("userId") Long userId, 
                                                 @Param("statuses") List<ServiceRequestStatus> statuses);
}