package com.galatech.repo;
import com.galatech.model.Repair;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.*;
public interface RepairRepository extends JpaRepository<Repair,UUID> {
    Optional<Repair> findByTrackingCodeIgnoreCase(String code);
    List<Repair> findAllByOrderByCreatedAtDesc();
    List<Repair> findByTechnician_IdOrderByCreatedAtDesc(UUID id);
    List<Repair> findByEquipment_IdOrderByCreatedAtDesc(UUID equipmentId);
    List<Repair> findByClient_IdOrderByCreatedAtDesc(UUID clientId);
    boolean existsByEquipment_IdAndTechnician_Id(UUID equipmentId,UUID technicianId);
    boolean existsByClient_Id(UUID clientId);
    boolean existsByTechnician_Id(UUID technicianId);
    long countByStatus(String status);
    @Query("SELECT r FROM Repair r JOIN FETCH r.client JOIN FETCH r.equipment LEFT JOIN FETCH r.technician WHERE r.equipment.id = :equipmentId ORDER BY r.createdAt DESC")
    List<Repair> findLifecycleByEquipmentId(@Param("equipmentId") UUID equipmentId);
    @Query("SELECT r.status, COUNT(r) FROM Repair r GROUP BY r.status")
    List<Object[]> countGroupedByStatus();
}
