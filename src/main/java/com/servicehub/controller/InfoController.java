package com.servicehub.controller;

import java.util.Map;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

/** GET /api/v1/info — prova de vida da API (passo 1 da bancada). */
@RestController
@RequestMapping("/api/v1/info")
@Tag(name = "Info", description = "Status da API")
public class InfoController {

    @GetMapping
    @Operation(summary = "API no ar", description = "Devolve status OK quando a API está respondendo.")
    public Map<String, String> info() {
        return Map.of(
                "status", "OK",
                "version", "1.0.0",
                "message", "ServiceHub API no ar");
    }
}
