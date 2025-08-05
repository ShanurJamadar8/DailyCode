package com.smarttable.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

public class TableBookingRequest {
    
    private Integer capacity;
    private String location;
    private String customerName;
    private String customerPhone;
    
    @NotBlank(message = "Table number is required")
    private String tableNumber;
    
    // Constructors
    public TableBookingRequest() {}
    
    public TableBookingRequest(String tableNumber, Integer capacity, String location, String customerName, String customerPhone) {
        this.tableNumber = tableNumber;
        this.capacity = capacity;
        this.location = location;
        this.customerName = customerName;
        this.customerPhone = customerPhone;
    }
    
    // Getters and Setters
    public Integer getCapacity() {
        return capacity;
    }
    
    public void setCapacity(Integer capacity) {
        this.capacity = capacity;
    }
    
    public String getLocation() {
        return location;
    }
    
    public void setLocation(String location) {
        this.location = location;
    }
    
    public String getCustomerName() {
        return customerName;
    }
    
    public void setCustomerName(String customerName) {
        this.customerName = customerName;
    }
    
    public String getCustomerPhone() {
        return customerPhone;
    }
    
    public void setCustomerPhone(String customerPhone) {
        this.customerPhone = customerPhone;
    }
    
    public String getTableNumber() {
        return tableNumber;
    }
    
    public void setTableNumber(String tableNumber) {
        this.tableNumber = tableNumber;
    }
}