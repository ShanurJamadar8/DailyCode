package com.smarttable.repository;

import com.smarttable.entity.RestaurantTable;
import com.smarttable.model.TableStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface RestaurantTableRepository extends JpaRepository<RestaurantTable, Long> {
    
    Optional<RestaurantTable> findByTableNumber(String tableNumber);
    
    List<RestaurantTable> findByStatus(TableStatus status);
    
    List<RestaurantTable> findByLocation(String location);
    
    @Query("SELECT t FROM RestaurantTable t WHERE t.capacity >= :minCapacity AND t.status = :status")
    List<RestaurantTable> findAvailableTablesByCapacity(@Param("minCapacity") Integer minCapacity, 
                                                        @Param("status") TableStatus status);
    
    @Query("SELECT t FROM RestaurantTable t WHERE t.capacity >= :minCapacity AND t.status = :status AND t.location = :location")
    List<RestaurantTable> findAvailableTablesByCapacityAndLocation(@Param("minCapacity") Integer minCapacity, 
                                                                   @Param("status") TableStatus status,
                                                                   @Param("location") String location);
    
    @Query("SELECT COUNT(t) FROM RestaurantTable t WHERE t.status = :status")
    Long countByStatus(@Param("status") TableStatus status);
    
    @Query("SELECT t FROM RestaurantTable t WHERE t.qrCode = :qrCode")
    Optional<RestaurantTable> findByQrCode(@Param("qrCode") String qrCode);
    
    @Query("SELECT DISTINCT t.location FROM RestaurantTable t WHERE t.location IS NOT NULL")
    List<String> findAllLocations();
}