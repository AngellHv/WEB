package com.galatech.repo;
import com.galatech.model.Equipment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.*;
public interface EquipmentRepository extends JpaRepository<Equipment,UUID> {
    List<Equipment> findByClient_Id(UUID clientId);
    List<Equipment> findByClient_IdOrderByCreatedAtDesc(UUID clientId);
    Optional<Equipment> findFirstByClient_IdAndSerialNumberIgnoreCase(UUID clientId, String serialNumber);
    @Query("SELECT e FROM Equipment e WHERE e.client.id = :clientId ORDER BY e.createdAt DESC")
    List<Equipment> findClientCatalog(@Param("clientId") UUID clientId);
}
