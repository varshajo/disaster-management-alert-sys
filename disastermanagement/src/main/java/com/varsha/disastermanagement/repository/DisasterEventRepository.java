package com.varsha.disastermanagement.repository;

import com.varsha.disastermanagement.DisasterEvent;
import com.varsha.disastermanagement.enums.DisasterType;
import com.varsha.disastermanagement.SeverityLevel;
import com.varsha.disastermanagement.Status;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface DisasterEventRepository extends JpaRepository<DisasterEvent, Long>, JpaSpecificationExecutor<DisasterEvent> {
    
    List<DisasterEvent> findByStatus(Status status);
    
    List<DisasterEvent> findByStatusOrderByCreatedAtDesc(Status status);
    
    List<DisasterEvent> findBySeverityAndStatus(SeverityLevel severity, Status status);
    
    List<DisasterEvent> findByDisasterTypeAndStatus(DisasterType disasterType, Status status);
    
    List<DisasterEvent> findByLocationNameContainingIgnoreCaseAndStatus(String locationName, Status status);
    
    @Query("SELECT d FROM DisasterEvent d WHERE d.status = :status AND d.createdAt BETWEEN :startDate AND :endDate")
    List<DisasterEvent> findByStatusAndCreatedAtBetween(@Param("status") Status status, 
                                                       @Param("startDate") LocalDateTime startDate, 
                                                       @Param("endDate") LocalDateTime endDate);
    
    @Query("SELECT d FROM DisasterEvent d WHERE d.status = 'VERIFIED' AND " +
           "(:disasterType IS NULL OR d.disasterType = :disasterType) AND " +
           "(:severity IS NULL OR d.severity = :severity) AND " +
           "(:locationName IS NULL OR LOWER(d.locationName) LIKE LOWER(CONCAT('%', :locationName, '%'))) AND " +
           "(:startDate IS NULL OR d.eventTime >= :startDate) AND " +
           "(:endDate IS NULL OR d.eventTime <= :endDate)")
    List<DisasterEvent> findVerifiedEventsWithFilters(@Param("disasterType") DisasterType disasterType,
                                                      @Param("severity") SeverityLevel severity,
                                                      @Param("locationName") String locationName,
                                                      @Param("startDate") LocalDateTime startDate,
                                                      @Param("endDate") LocalDateTime endDate);
    
    @Query("SELECT d FROM DisasterEvent d WHERE d.severity = :severity AND d.status = 'PENDING' AND d.createdAt < :cutoffTime")
    List<DisasterEvent> findCriticalPendingEventsOlderThan(@Param("severity") SeverityLevel severity,
                                                           @Param("cutoffTime") LocalDateTime cutoffTime);
    
    Optional<DisasterEvent> findBySourceAndEventTimeAndLatitudeAndLongitude(String source, 
                                                                           LocalDateTime eventTime, 
                                                                           Double latitude, 
                                                                           Double longitude);
    
    boolean existsBySourceAndEventTimeAndLatitudeAndLongitude(String source, 
                                                            LocalDateTime eventTime, 
                                                            Double latitude, 
                                                            Double longitude);
}
