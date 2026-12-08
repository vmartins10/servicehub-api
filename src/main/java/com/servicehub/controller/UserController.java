package com.servicehub.controller;

import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.servicehub.model.dto.Requests.ActiveChangeRequest;
import com.servicehub.model.dto.Requests.RoleChangeRequest;
import com.servicehub.model.dto.Requests.UserUpdateRequest;
import com.servicehub.model.dto.Responses.PageResponse;
import com.servicehub.model.dto.Responses.UserResponse;
import com.servicehub.service.UserService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

/** Usuários (Mapa §6.2). */
@RestController
@RequestMapping("/api/v1/users")
@Tag(name = "Usuários", description = "Gestão de usuários")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping
    @Operation(summary = "Listar usuários", description = "Somente ADMIN. Lista paginada.")
    public ResponseEntity<PageResponse<UserResponse>> list(@PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(userService.list(pageable));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Ver usuário", description = "O próprio usuário ou ADMIN.")
    public ResponseEntity<UserResponse> get(@PathVariable Long id) {
        return ResponseEntity.ok(userService.get(id));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Editar perfil", description = "O próprio usuário ou ADMIN. Altera só nome, telefone, bio e avatar.")
    public ResponseEntity<UserResponse> update(@PathVariable Long id,
            @Valid @RequestBody UserUpdateRequest request) {
        return ResponseEntity.ok(userService.update(id, request));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Excluir usuário", description = "Somente ADMIN. Exclusão lógica; 409 com ordens ativas, própria conta ou último ADMIN.")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        userService.delete(id);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{id}/role")
    @Operation(summary = "Alterar papel", description = "Somente ADMIN.")
    public ResponseEntity<UserResponse> changeRole(@PathVariable Long id,
            @Valid @RequestBody RoleChangeRequest request) {
        return ResponseEntity.ok(userService.changeRole(id, request));
    }

    @PatchMapping("/{id}/active")
    @Operation(summary = "Ativar ou desativar usuário", description = "Somente ADMIN. Desativar segue as regras do DELETE.")
    public ResponseEntity<UserResponse> changeActive(@PathVariable Long id,
            @Valid @RequestBody ActiveChangeRequest request) {
        return ResponseEntity.ok(userService.changeActive(id, request));
    }
}
