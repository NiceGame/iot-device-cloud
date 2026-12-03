package com.demo.iot.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * 极简 SSE 推送中心。
 * 选 SSE 不选 WebSocket 的原因：单向推送、走 HTTP、浏览器自动重连、运维简单。
 * 生产规模下应换成 Redis Pub/Sub 或 Kafka，多实例广播。
 */
@Service
public class SseHub {

    private final List<SseEmitter> emitters = new CopyOnWriteArrayList<>();
    private final ObjectMapper mapper;

    public SseHub(ObjectMapper mapper) {
        this.mapper = mapper;
    }

    public SseEmitter subscribe() {
        SseEmitter emitter = new SseEmitter(0L);
        emitters.add(emitter);
        emitter.onCompletion(() -> emitters.remove(emitter));
        emitter.onTimeout(() -> emitters.remove(emitter));
        emitter.onError(t -> emitters.remove(emitter));

        try {
            emitter.send(SseEmitter.event().name("hello").data("{\"connected\":true}"));
        } catch (IOException ignored) {
            emitters.remove(emitter);
        }
        return emitter;
    }

    public void publish(String event, Object data) {
        if (emitters.isEmpty()) {
            return;
        }
        final String json;
        try {
            json = mapper.writeValueAsString(data);
        } catch (JsonProcessingException e) {
            return;
        }
        for (SseEmitter emitter : emitters) {
            try {
                emitter.send(SseEmitter.event().name(event).data(json));
            } catch (Exception ex) {
                emitters.remove(emitter);
            }
        }
    }

    public int connections() {
        return emitters.size();
    }
}
