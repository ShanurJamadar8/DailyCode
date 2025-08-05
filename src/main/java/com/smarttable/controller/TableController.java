package com.smarttable.controller;

import com.smarttable.dto.TableBookingRequest;
import com.smarttable.entity.RestaurantTable;
import com.smarttable.model.TableStatus;
import com.smarttable.service.TableService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/tables")
@CrossOrigin(origins = "*", maxAge = 3600)
public class TableController {
    
    @Autowired
    private TableService tableService;
    
    // Public endpoints for customers
    
    @GetMapping("/available")
    public ResponseEntity<List<RestaurantTable>> getAvailableTables(
            @RequestParam(required = false) Integer capacity,
            @RequestParam(required = false) String location) {
        
        List<RestaurantTable> tables;
        
        if (capacity != null && location != null) {
            tables = tableService.getAvailableTablesByCapacity(capacity)
                    .stream()
                    .filter(table -> location.equals(table.getLocation()))
                    .toList();
        } else if (capacity != null) {
            tables = tableService.getAvailableTablesByCapacity(capacity);
        } else if (location != null) {
            tables = tableService.getAvailableTablesByLocation(location);
        } else {
            tables = tableService.getAvailableTables();
        }
        
        return ResponseEntity.ok(tables);
    }
    
    @GetMapping("/locations")
    public ResponseEntity<List<String>> getAllLocations() {
        return ResponseEntity.ok(tableService.getAllLocations());
    }
    
    @PostMapping("/book")
    public ResponseEntity<?> bookTable(@Valid @RequestBody TableBookingRequest request) {
        try {
            RestaurantTable bookedTable = tableService.bookTable(request);
            return ResponseEntity.ok(Map.of(
                "success", true,
                "message", "Table booked successfully",
                "table", bookedTable
            ));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of(
                "success", false,
                "message", e.getMessage()
            ));
        }
    }
    
    @GetMapping("/qr/{qrCode}")
    public ResponseEntity<?> getTableByQrCode(@PathVariable String qrCode) {
        Optional<RestaurantTable> table = tableService.getTableByQrCode(qrCode);
        if (table.isPresent()) {
            return ResponseEntity.ok(table.get());
        } else {
            return ResponseEntity.notFound().build();
        }
    }
    
    @PostMapping("/qr/{qrCode}/book")
    public ResponseEntity<?> bookTableByQrCode(@PathVariable String qrCode,
                                              @RequestBody(required = false) Map<String, String> customerInfo) {
        try {
            Optional<RestaurantTable> tableOpt = tableService.getTableByQrCode(qrCode);
            if (tableOpt.isEmpty()) {
                return ResponseEntity.notFound().build();
            }
            
            RestaurantTable table = tableOpt.get();
            if (table.getStatus() != TableStatus.AVAILABLE) {
                return ResponseEntity.badRequest().body(Map.of(
                    "success", false,
                    "message", "Table is not available"
                ));
            }
            
            RestaurantTable bookedTable = tableService.occupyTable(table);
            return ResponseEntity.ok(Map.of(
                "success", true,
                "message", "Table booked successfully via QR code",
                "table", bookedTable
            ));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of(
                "success", false,
                "message", e.getMessage()
            ));
        }
    }
    
    // Staff endpoints - require authentication
    
    @GetMapping("/manage/all")
    @PreAuthorize("hasRole('ADMIN') or hasRole('WAITER')")
    public ResponseEntity<List<RestaurantTable>> getAllTables() {
        return ResponseEntity.ok(tableService.getAllTables());
    }
    
    @GetMapping("/manage/{id}")
    @PreAuthorize("hasRole('ADMIN') or hasRole('WAITER')")
    public ResponseEntity<?> getTableById(@PathVariable Long id) {
        Optional<RestaurantTable> table = tableService.getTableById(id);
        if (table.isPresent()) {
            return ResponseEntity.ok(table.get());
        } else {
            return ResponseEntity.notFound().build();
        }
    }
    
    @PostMapping("/manage/{id}/release")
    @PreAuthorize("hasRole('ADMIN') or hasRole('WAITER')")
    public ResponseEntity<?> releaseTable(@PathVariable Long id) {
        try {
            RestaurantTable table = tableService.releaseTable(id);
            return ResponseEntity.ok(Map.of(
                "success", true,
                "message", "Table released successfully",
                "table", table
            ));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of(
                "success", false,
                "message", e.getMessage()
            ));
        }
    }
    
    @PostMapping("/manage/{id}/clean")
    @PreAuthorize("hasRole('ADMIN') or hasRole('CLEANING_STAFF')")
    public ResponseEntity<?> markTableCleaned(@PathVariable Long id) {
        try {
            RestaurantTable table = tableService.markTableCleaned(id);
            return ResponseEntity.ok(Map.of(
                "success", true,
                "message", "Table marked as cleaned",
                "table", table
            ));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of(
                "success", false,
                "message", e.getMessage()
            ));
        }
    }
    
    @GetMapping("/manage/status/needs-cleaning")
    @PreAuthorize("hasRole('ADMIN') or hasRole('CLEANING_STAFF')")
    public ResponseEntity<List<RestaurantTable>> getTablesNeedingCleaning() {
        return ResponseEntity.ok(tableService.findTablesNeedingCleaning());
    }
    
    @GetMapping("/manage/status/{tableId}")
    @PreAuthorize("hasRole('ADMIN') or hasRole('WAITER')")
    public ResponseEntity<Map<String, Object>> getTableStatus(@PathVariable Long tableId) {
        TableStatus status = tableService.getTableStatusFromCache(tableId);
        if (status != null) {
            return ResponseEntity.ok(Map.of(
                "tableId", tableId,
                "status", status.name()
            ));
        } else {
            return ResponseEntity.notFound().build();
        }
    }
    
    @GetMapping("/manage/stats")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Map<String, Object>> getTableStats() {
        Map<String, Object> stats = Map.of(
            "totalTables", tableService.getAllTables().size(),
            "availableTables", tableService.getTableCountByStatus(TableStatus.AVAILABLE),
            "occupiedTables", tableService.getTableCountByStatus(TableStatus.OCCUPIED),
            "needsCleaningTables", tableService.getTableCountByStatus(TableStatus.NEEDS_CLEANING),
            "outOfOrderTables", tableService.getTableCountByStatus(TableStatus.OUT_OF_ORDER)
        );
        return ResponseEntity.ok(stats);
    }
    
    // Admin endpoints
    
    @PostMapping("/manage/create")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> createTable(@RequestParam String tableNumber,
                                        @RequestParam Integer capacity,
                                        @RequestParam(required = false) String location) {
        try {
            RestaurantTable table = tableService.createTable(tableNumber, capacity, location);
            return ResponseEntity.ok(Map.of(
                "success", true,
                "message", "Table created successfully",
                "table", table
            ));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of(
                "success", false,
                "message", e.getMessage()
            ));
        }
    }
    
    @DeleteMapping("/manage/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> deleteTable(@PathVariable Long id) {
        try {
            tableService.deleteTable(id);
            return ResponseEntity.ok(Map.of(
                "success", true,
                "message", "Table deleted successfully"
            ));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of(
                "success", false,
                "message", e.getMessage()
            ));
        }
    }
}