package com.galatech.service;

import com.galatech.api.Contracts;
import com.galatech.model.*;
import com.galatech.repo.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import java.time.LocalDate;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RepairServiceTest {

    @Mock private ClientRepository clients;
    @Mock private EquipmentRepository equipment;
    @Mock private RepairRepository repairs;
    @Mock private HistoryRepository history;
    @Mock private UserRepository users;

    private RepairService service;
    private AppUser admin;
    private AppUser technician;
    private Client client;

    @BeforeEach
    void setUp() {
        service = new RepairService(clients, equipment, repairs, history, users);

        admin = new AppUser();
        admin.id = UUID.randomUUID();
        admin.name = "Administrador";
        admin.email = "admin@gmail.com";
        admin.role = "ADMIN";
        admin.active = true;

        technician = new AppUser();
        technician.id = UUID.randomUUID();
        technician.name = "Jose Tunqui";
        technician.email = "tecnico@galatech.pe";
        technician.role = "TECHNICIAN";
        technician.active = true;

        client = new Client();
        client.id = UUID.randomUUID();
        client.name = "Camila";
        client.lastName = "Núñez";
        client.phone = "987654321";
    }

    @Test
    void createRepair_reusesExistingEquipmentBySerialNumber() {
        Equipment existingEq = new Equipment();
        existingEq.id = UUID.randomUUID();
        existingEq.client = client;
        existingEq.kind = "Celular";
        existingEq.brand = "Samsung";
        existingEq.model = "A14";
        existingEq.serialNumber = "SN-123456";

        when(clients.findById(client.id)).thenReturn(Optional.of(client));
        when(users.findById(technician.id)).thenReturn(Optional.of(technician));
        when(equipment.findFirstByClient_IdAndSerialNumberIgnoreCase(client.id, "SN-123456"))
                .thenReturn(Optional.of(existingEq));
        when(repairs.findByTrackingCodeIgnoreCase(any())).thenReturn(Optional.empty());
        when(repairs.save(any(Repair.class))).thenAnswer(inv -> {
            Repair r = inv.getArgument(0);
            r.id = UUID.randomUUID();
            return r;
        });
        when(history.findByRepair_IdOrderByCreatedAtAsc(any())).thenReturn(List.of());

        var request = new Contracts.RepairRequest(
                client.id, technician.id, null, "Celular", "Samsung", "A14",
                "SN-123456", "Pantalla rayada", "Pantalla parpadea", null, null,
                "En revisión", LocalDate.now().plusDays(3)
        );

        var result = service.create(request, admin);

        assertNotNull(result.trackingCode());
        assertTrue(result.trackingCode().startsWith("GT-"));
        assertEquals(existingEq.id, result.equipmentId());
        assertEquals("RECEIVED", result.status());
        verify(equipment, never()).save(any(Equipment.class));
        verify(history, times(1)).save(any(RepairHistory.class));
    }

    @Test
    void updateStatus_allowsTechnicianToAdvanceDirectlyToRepaired() {
        Equipment eq = new Equipment();
        eq.id = UUID.randomUUID();
        eq.client = client;
        eq.kind = "Laptop";
        eq.brand = "Lenovo";

        Repair repair = new Repair();
        repair.id = UUID.randomUUID();
        repair.trackingCode = "GT-DEMO-0001";
        repair.client = client;
        repair.equipment = eq;
        repair.technician = technician;
        repair.status = RepairStatus.DIAGNOSING;

        when(repairs.findById(repair.id)).thenReturn(Optional.of(repair));
        when(repairs.save(any(Repair.class))).thenAnswer(inv -> inv.getArgument(0));
        when(history.findByRepair_IdOrderByCreatedAtAsc(repair.id)).thenReturn(List.of());

        var req = new Contracts.StatusRequest(
                RepairStatus.REPAIRED, "Cambio de módulo completado",
                "Tu equipo está listo para recojo", "Falla de pantalla", LocalDate.now()
        );

        var updated = service.updateStatus(repair.id, req, technician);

        assertEquals("REPAIRED", updated.status());
        assertEquals("Reparación terminada", updated.statusLabel());
        verify(history, times(1)).save(any(RepairHistory.class));
    }

    @Test
    void updateStatus_rejectsBackwardTransitionForTechnician() {
        Repair repair = new Repair();
        repair.id = UUID.randomUUID();
        repair.client = client;
        repair.technician = technician;
        repair.status = RepairStatus.IN_REPAIR;

        when(repairs.findById(repair.id)).thenReturn(Optional.of(repair));

        var req = new Contracts.StatusRequest(RepairStatus.RECEIVED, null, null, null, null);

        assertThrows(IllegalArgumentException.class, () -> service.updateStatus(repair.id, req, technician));
    }

    @Test
    void updateStatus_allowsAdminToMarkAsDelivered() {
        Equipment eq = new Equipment();
        eq.id = UUID.randomUUID();
        eq.client = client;
        eq.kind = "Laptop";
        eq.brand = "HP";

        Repair repair = new Repair();
        repair.id = UUID.randomUUID();
        repair.trackingCode = "GT-DEMO-0002";
        repair.client = client;
        repair.equipment = eq;
        repair.technician = technician;
        repair.status = RepairStatus.REPAIRED;

        when(repairs.findById(repair.id)).thenReturn(Optional.of(repair));
        when(repairs.save(any(Repair.class))).thenAnswer(inv -> inv.getArgument(0));
        when(history.findByRepair_IdOrderByCreatedAtAsc(repair.id)).thenReturn(List.of());

        var req = new Contracts.StatusRequest(RepairStatus.DELIVERED, "Entregado en recepción", null, null, null);
        var updated = service.updateStatus(repair.id, req, admin);

        assertEquals("DELIVERED", updated.status());
        assertNotNull(repair.deliveredAt);
    }

    @Test
    void equipmentLifecycle_deniesUnassignedTechnician() {
        Equipment eq = new Equipment();
        eq.id = UUID.randomUUID();
        eq.client = client;

        when(equipment.findById(eq.id)).thenReturn(Optional.of(eq));
        when(repairs.existsByEquipment_IdAndTechnician_Id(eq.id, technician.id)).thenReturn(false);

        assertThrows(AccessDeniedException.class, () -> service.equipmentLifecycle(eq.id, technician));
    }

    @Test
    void tracking_throwsNotFoundWhenCodeDoesNotExist() {
        when(repairs.findByTrackingCodeIgnoreCase("GT-INEXISTENTE")).thenReturn(Optional.empty());

        var ex = assertThrows(IllegalArgumentException.class, () -> service.tracking("GT-INEXISTENTE"));
        assertTrue(ex.getMessage().toLowerCase().contains("no se encontró"));
    }
}
