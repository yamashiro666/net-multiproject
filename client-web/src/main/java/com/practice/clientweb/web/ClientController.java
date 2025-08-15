package com.practice.clientweb.web;

import java.io.IOException;
import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.practice.clientweb.runtime.ClientRuntime;

import jakarta.validation.constraints.NotBlank;

@RestController
@RequestMapping("/api/clients")
public class ClientController {

    private final ClientRuntime runtime;
    public ClientController(ClientRuntime runtime) { this.runtime = runtime; }

    @GetMapping public List<ClientRuntime.ClientStatus> list() {
        return runtime.list();
    }
    
    @GetMapping({"/client", "/client/"})
    public String clientRoot() {
        // static 配下の /client/index.html へフォワード
        return "forward:/client/index.html";
    }

    @PostMapping("/connect") public ResponseEntity<?> connect(@RequestBody ConnectRequest req) throws IOException {
        runtime.connect(req.name());
        return ResponseEntity.ok().build();
    }

    @PostMapping("/disconnect") public ResponseEntity<?> disconnect(@RequestBody ConnectRequest req) throws IOException {
        runtime.disconnect(req.name());
        return ResponseEntity.ok().build();
    }

    @PostMapping("/send") public ResponseEntity<?> send(@RequestBody SendRequest req) throws IOException {
        runtime.send(req.name(), req.payload());
        return ResponseEntity.ok().build();
    }

    public record ConnectRequest(@NotBlank String name) {}
    public record SendRequest(@NotBlank String name, String payload) {}
}
