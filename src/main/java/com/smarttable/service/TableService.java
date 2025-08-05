package com.smarttable.service;

import com.smarttable.dto.TableBookingRequest;
import com.smarttable.entity.RestaurantTable;
import com.smarttable.model.TableStatus;
import com.smarttable.repository.RestaurantTableRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
@Transactional
public class TableService {
    
    @Autowired
    private RestaurantTableRepository tableRepository;
    
    @Autowired
    private TableCacheService cacheService;
    
    @Autowired
    private NotificationService notificationService;
    
    public List<RestaurantTable> getAllTables() {
        return tableRepository.findAll();
    }
    
    public Optional<RestaurantTable> getTableById(Long id) {
        return tableRepository.findById(id);
    }
    
    public Optional<RestaurantTable> getTableByNumber(String tableNumber) {
        return tableRepository.findByTableNumber(tableNumber);
    }
    
    public Optional<RestaurantTable> getTableByQrCode(String qrCode) {
        return tableRepository.findByQrCode(qrCode);
    }
    
    public List<RestaurantTable> getAvailableTables() {
        return tableRepository.findByStatus(TableStatus.AVAILABLE);
    }
    
    public List<RestaurantTable> getAvailableTablesByCapacity(Integer minCapacity) {
        return tableRepository.findAvailableTablesByCapacity(minCapacity, TableStatus.AVAILABLE);
    }
    
    public List<RestaurantTable> getAvailableTablesByLocation(String location) {
        List<RestaurantTable> tables = tableRepository.findByLocation(location);
        return tables.stream()
                .filter(table -> table.getStatus() == TableStatus.AVAILABLE)
                .toList();
    }
    
    public List<RestaurantTable> findTablesNeedingCleaning() {
        return tableRepository.findByStatus(TableStatus.NEEDS_CLEANING);
    }
    
    public RestaurantTable bookTable(TableBookingRequest request) {
        Optional<RestaurantTable> tableOpt;
        
        if (request.getTableNumber() != null && !request.getTableNumber().isEmpty()) {
            // Book specific table
            tableOpt = tableRepository.findByTableNumber(request.getTableNumber());
            if (tableOpt.isEmpty()) {
                throw new RuntimeException("Table not found: " + request.getTableNumber());
            }
            
            RestaurantTable table = tableOpt.get();
            if (table.getStatus() != TableStatus.AVAILABLE) {
                throw new RuntimeException("Table " + request.getTableNumber() + " is not available");
            }
            
            return occupyTable(table);
        } else {
            // Find available table based on criteria
            List<RestaurantTable> availableTables;
            
            if (request.getLocation() != null && request.getCapacity() != null) {
                availableTables = tableRepository.findAvailableTablesByCapacityAndLocation(
                    request.getCapacity(), TableStatus.AVAILABLE, request.getLocation());
            } else if (request.getCapacity() != null) {
                availableTables = tableRepository.findAvailableTablesByCapacity(
                    request.getCapacity(), TableStatus.AVAILABLE);
            } else if (request.getLocation() != null) {
                availableTables = getAvailableTablesByLocation(request.getLocation());
            } else {
                availableTables = getAvailableTables();
            }
            
            if (availableTables.isEmpty()) {
                throw new RuntimeException("No available tables found matching criteria");
            }
            
            // Book the first available table
            return occupyTable(availableTables.get(0));
        }
    }
    
    public RestaurantTable occupyTable(RestaurantTable table) {
        table.setStatus(TableStatus.OCCUPIED);
        table.setLastOccupied(LocalDateTime.now());
        RestaurantTable savedTable = tableRepository.save(table);
        
        // Update cache
        cacheService.updateTableStatus(table.getId(), TableStatus.OCCUPIED);
        
        return savedTable;
    }
    
    public RestaurantTable releaseTable(Long tableId) {
        Optional<RestaurantTable> tableOpt = tableRepository.findById(tableId);
        if (tableOpt.isEmpty()) {
            throw new RuntimeException("Table not found");
        }
        
        RestaurantTable table = tableOpt.get();
        if (table.getStatus() != TableStatus.OCCUPIED) {
            throw new RuntimeException("Table is not currently occupied");
        }
        
        // Set to needs cleaning
        table.setStatus(TableStatus.NEEDS_CLEANING);
        RestaurantTable savedTable = tableRepository.save(table);
        
        // Update cache
        cacheService.updateTableStatus(table.getId(), TableStatus.NEEDS_CLEANING);
        
        // Notify cleaning staff
        notificationService.notifyCleaningNeeded(table);
        
        return savedTable;
    }
    
    public RestaurantTable markTableCleaned(Long tableId) {
        Optional<RestaurantTable> tableOpt = tableRepository.findById(tableId);
        if (tableOpt.isEmpty()) {
            throw new RuntimeException("Table not found");
        }
        
        RestaurantTable table = tableOpt.get();
        if (table.getStatus() != TableStatus.NEEDS_CLEANING) {
            throw new RuntimeException("Table is not marked for cleaning");
        }
        
        table.setStatus(TableStatus.AVAILABLE);
        table.setLastCleaned(LocalDateTime.now());
        RestaurantTable savedTable = tableRepository.save(table);
        
        // Update cache
        cacheService.updateTableStatus(table.getId(), TableStatus.AVAILABLE);
        
        return savedTable;
    }
    
    public RestaurantTable createTable(String tableNumber, Integer capacity, String location) {
        if (tableRepository.findByTableNumber(tableNumber).isPresent()) {
            throw new RuntimeException("Table with number " + tableNumber + " already exists");
        }
        
        RestaurantTable table = new RestaurantTable(tableNumber, capacity, location);
        table.setQrCode(generateQrCode(tableNumber));
        
        RestaurantTable savedTable = tableRepository.save(table);
        
        // Update cache
        cacheService.updateTableStatus(savedTable.getId(), TableStatus.AVAILABLE);
        
        return savedTable;
    }
    
    public void deleteTable(Long tableId) {
        Optional<RestaurantTable> tableOpt = tableRepository.findById(tableId);
        if (tableOpt.isEmpty()) {
            throw new RuntimeException("Table not found");
        }
        
        RestaurantTable table = tableOpt.get();
        if (table.getStatus() == TableStatus.OCCUPIED) {
            throw new RuntimeException("Cannot delete occupied table");
        }
        
        tableRepository.delete(table);
        cacheService.removeTableStatus(tableId);
    }
    
    public TableStatus getTableStatusFromCache(Long tableId) {
        TableStatus cachedStatus = cacheService.getTableStatus(tableId);
        if (cachedStatus != null) {
            return cachedStatus;
        }
        
        // Fallback to database
        Optional<RestaurantTable> tableOpt = tableRepository.findById(tableId);
        if (tableOpt.isPresent()) {
            TableStatus status = tableOpt.get().getStatus();
            cacheService.updateTableStatus(tableId, status);
            return status;
        }
        
        return null;
    }
    
    public List<String> getAllLocations() {
        return tableRepository.findAllLocations();
    }
    
    public Long getTableCountByStatus(TableStatus status) {
        return tableRepository.countByStatus(status);
    }
    
    private String generateQrCode(String tableNumber) {
        return "QR_" + tableNumber + "_" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
    }
}