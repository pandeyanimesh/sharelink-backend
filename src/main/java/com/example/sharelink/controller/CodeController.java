package com.example.sharelink.controller;


import com.example.sharelink.service.CodeService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;


import java.util.Map;


@RestController
@RequestMapping("/api/v1")
public class CodeController {


    private final CodeService codeService;


    public CodeController(CodeService codeService) {
        this.codeService = codeService;
    }


    @PostMapping("/send")
    public ResponseEntity<Map<String, String>> send(@RequestBody Map<String, String> body) {
        String data = body.get("data");
        if (data == null || data.isEmpty()) {
            return ResponseEntity.badRequest().build();
        }
        String code = codeService.generateAndStore(data);
        return ResponseEntity.ok(Map.of("code", code));
    }


    @GetMapping("/receive/{code}")
    public ResponseEntity<Map<String, String>> receive(@PathVariable String code) {
        return codeService.consume(code)
                .map(data -> ResponseEntity.ok(Map.of("data", data)))
                .orElseGet(() -> ResponseEntity.status(404).body(Map.of("error", "Code expired or invalid")));
    }
}