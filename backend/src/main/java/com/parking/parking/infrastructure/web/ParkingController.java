package com.parking.parking.infrastructure.web;

import com.parking.parking.application.command.CancelSessionUseCase;
import com.parking.parking.application.command.CheckInCommand;
import com.parking.parking.application.command.CheckInVehicleUseCase;
import com.parking.parking.application.command.CheckOutVehicleUseCase;
import com.parking.parking.application.dto.ParkingSessionView;
import com.parking.parking.application.query.ParkingQueries;
import com.parking.parking.domain.model.VehicleType;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/parking")
public class ParkingController {

    public record VehicleTypeResponse(String value, String label) {}

    private final CheckInVehicleUseCase checkIn;
    private final CheckOutVehicleUseCase checkOut;
    private final CancelSessionUseCase cancel;
    private final ParkingQueries queries;

    public ParkingController(CheckInVehicleUseCase checkIn, CheckOutVehicleUseCase checkOut,
                             CancelSessionUseCase cancel, ParkingQueries queries) {
        this.checkIn = checkIn;
        this.checkOut = checkOut;
        this.cancel = cancel;
        this.queries = queries;
    }

    @PostMapping("/sessions")
    public ResponseEntity<ParkingSessionView> checkIn(@Valid @RequestBody CheckInRequest request) {
        ParkingSessionView view = checkIn.execute(
            new CheckInCommand(request.plate(), request.vehicleType(), request.foreignPlate()));
        return ResponseEntity.created(URI.create("/api/parking/sessions/" + view.id())).body(view);
    }

    @GetMapping("/sessions/active")
    public List<ParkingSessionView> active() {
        return queries.listActive();
    }

    @GetMapping("/sessions/{id}")
    public ParkingSessionView get(@PathVariable UUID id) {
        return queries.getById(id);
    }

    @PostMapping("/sessions/{id}/check-out")
    public ParkingSessionView checkOut(@PathVariable UUID id) {
        return checkOut.execute(id);
    }

    @PostMapping("/sessions/{id}/cancel")
    public ParkingSessionView cancel(@PathVariable UUID id) {
        return cancel.execute(id);
    }

    @GetMapping("/vehicle-types")
    public List<VehicleTypeResponse> vehicleTypes() {
        return Arrays.stream(VehicleType.values())
            .map(t -> new VehicleTypeResponse(t.name(), t.label()))
            .toList();
    }
}
