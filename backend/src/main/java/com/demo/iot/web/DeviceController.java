package com.demo.iot.web;

import com.demo.iot.model.Device;
import com.demo.iot.repo.DeviceRepository;
import com.demo.iot.service.CommandService;
import com.demo.iot.service.TelemetryService;
import com.demo.iot.web.dto.CommandDto;
import com.demo.iot.web.dto.DeviceDto;
import com.demo.iot.web.dto.TelemetryEvent;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

@RestController
@RequestMapping("/api/devices")
public class DeviceController {

    private final DeviceRepository repo;
    private final TelemetryService telemetryService;
    private final CommandService commandService;

    public DeviceController(DeviceRepository repo, TelemetryService telemetryService, CommandService commandService) {
        this.repo = repo;
        this.telemetryService = telemetryService;
        this.commandService = commandService;
    }

    public record CreateDeviceRequest(
            @NotBlank String id,
            @NotBlank String name,
            @NotBlank String type,
            String location,
            String firmware) {
    }

    public record CreateCommandRequest(@NotBlank String type, String payload) {
    }

    @GetMapping
    public List<DeviceDto> list(@RequestParam(required = false) String q,
                                @RequestParam(required = false) String status) {
        String keyword = q == null ? "" : q.trim().toLowerCase(Locale.ROOT);
        String st = status == null ? "" : status.trim().toUpperCase(Locale.ROOT);

        return repo.findAll().stream()
                .map(DeviceDto::from)
                .filter(d -> keyword.isEmpty()
                        || d.name().toLowerCase(Locale.ROOT).contains(keyword)
                        || d.id().toLowerCase(Locale.ROOT).contains(keyword)
                        || (d.location() != null && d.location().toLowerCase(Locale.ROOT).contains(keyword)))
                .filter(d -> st.isEmpty() || st.equals(d.status()))
                .sorted(Comparator.comparing(DeviceDto::id))
                .toList();
    }

    @GetMapping("/{id}")
    public DeviceDto get(@PathVariable String id) {
        return repo.findById(id).map(DeviceDto::from).orElseThrow(() -> notFound(id));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public DeviceDto create(@Valid @RequestBody CreateDeviceRequest req) {
        if (repo.existsById(req.id())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "设备已存在: " + req.id());
        }
        Device d = new Device();
        d.id = req.id();
        d.name = req.name();
        d.type = req.type();
        d.location = req.location();
        d.firmware = req.firmware();
        d.createdAt = Instant.now();
        d.online = false;
        repo.save(d);
        return DeviceDto.from(d);
    }

    @GetMapping("/{id}/telemetry")
    public List<TelemetryEvent> telemetry(@PathVariable String id,
                                          @RequestParam(defaultValue = "120") int limit) {
        if (!repo.existsById(id)) {
            throw notFound(id);
        }
        return telemetryService.history(id, limit);
    }

    @GetMapping("/{id}/commands")
    public List<CommandDto> commands(@PathVariable String id) {
        if (!repo.existsById(id)) {
            throw notFound(id);
        }
        return commandService.history(id);
    }

    @PostMapping("/{id}/commands")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public CommandDto sendCommand(@PathVariable String id, @Valid @RequestBody CreateCommandRequest req) {
        return commandService.create(id, req.type(), req.payload());
    }

    private static ResponseStatusException notFound(String id) {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "设备不存在: " + id);
    }
}
