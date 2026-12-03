package com.demo.iot.web;

import com.demo.iot.service.AlarmService;
import com.demo.iot.web.dto.AlarmDto;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/alarms")
public class AlarmController {

    private final AlarmService alarmService;

    public AlarmController(AlarmService alarmService) {
        this.alarmService = alarmService;
    }

    @GetMapping
    public List<AlarmDto> list(@RequestParam(required = false) String status) {
        return alarmService.list(status);
    }

    @PostMapping("/{id}/ack")
    public AlarmDto ack(@PathVariable Long id) {
        return alarmService.ack(id);
    }
}
