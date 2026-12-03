package com.demo.iot.web;

import com.demo.iot.service.SseHub;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@RestController
public class StreamController {

    private final SseHub hub;

    public StreamController(SseHub hub) {
        this.hub = hub;
    }

    /** 前端用 EventSource('/api/stream') 订阅 telemetry / alarm / command 三类事件 */
    @GetMapping("/api/stream")
    public SseEmitter stream() {
        return hub.subscribe();
    }
}
