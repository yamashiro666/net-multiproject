package com.practice.serverapp.web;

import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import com.practice.serverapp.runtime.ServerRuntime;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

@RestController
public class AdminController {
    private final ServerRuntime runtime;
    public AdminController(ServerRuntime runtime) { this.runtime = runtime; }

    @GetMapping({"/status", "/status/", "/api/status", "/api/status/"})
    public Map<String,Object> status() {
        return runtime.status();  // {tcp:{...}, udp:{...}} を返す
    }

    // ---- TCP ----
    @PostMapping({"/api/tcp/start", "/api/tcp/start/"})
    public ResponseEntity<?> tcpStart(@RequestBody StartReq req) throws Exception {
        runtime.startTcp(req.name(), req.ip(), req.port());
        return ResponseEntity.ok(Map.of("ok", true));
    }
    @PostMapping({"/api/tcp/stop", "/api/tcp/stop/"})
    public ResponseEntity<?> tcpStop() {
        runtime.stopTcp();
        return ResponseEntity.ok(Map.of("ok", true));
    }

    // ---- UDP ----
    @PostMapping({"/api/udp/start", "/api/udp/start/"})
    public ResponseEntity<?> udpStart(@RequestBody StartReq req) throws Exception {
        runtime.startUdp(req.name(), req.ip(), req.port());
        return ResponseEntity.ok(Map.of("ok", true));
    }
    @PostMapping({"/api/udp/stop", "/api/udp/stop/"})
    public ResponseEntity<?> udpStop() {
        runtime.stopUdp();
        return ResponseEntity.ok(Map.of("ok", true));
    }

    public record StartReq(@NotBlank String name, @NotBlank String ip, @NotNull Integer port) { }
}
