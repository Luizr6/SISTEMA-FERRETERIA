package pe.tecsup.ferreteria.notif.web;

import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
import pe.tecsup.ferreteria.notif.seguridad.UsuarioToken;
import pe.tecsup.ferreteria.notif.servicio.NotificacionService;
import pe.tecsup.ferreteria.notif.web.dto.NotificacionRequest;
import pe.tecsup.ferreteria.notif.web.dto.NotificacionResponse;
import pe.tecsup.ferreteria.notif.web.dto.PruebaCorreoRequest;
import pe.tecsup.ferreteria.notif.web.dto.ResumenNotificaciones;

@RestController
@RequestMapping("/api/notificaciones")
public class NotificacionController {

    private final NotificacionService service;

    public NotificacionController(NotificacionService service) {
        this.service = service;
    }

    @PostMapping("/eventos")
    @PreAuthorize("hasAnyRole('SERVICIO','ADMIN')")
    public ResponseEntity<NotificacionResponse> registrar(@Valid @RequestBody NotificacionRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.procesar(req));
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public Map<String, Object> listar(
            @RequestParam(defaultValue = "") String estado,
            @RequestParam(defaultValue = "") String tipo,
            @RequestParam(defaultValue = "") String nivel,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        Page<NotificacionResponse> pagina = service.listar(estado, tipo, nivel, page, size);
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("items", pagina.getContent());
        res.put("pagina", pagina.getNumber());
        res.put("total_paginas", pagina.getTotalPages());
        res.put("total_elementos", pagina.getTotalElements());
        return res;
    }

    @GetMapping("/resumen")
    @PreAuthorize("hasRole('ADMIN')")
    public ResumenNotificaciones resumen(@RequestParam(defaultValue = "7") int dias) {
        return service.resumen(dias);
    }

    @PostMapping("/probar")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<NotificacionResponse> probar(
            @Valid @RequestBody(required = false) PruebaCorreoRequest req,
            @AuthenticationPrincipal UsuarioToken usuario) {
        String destino = req != null ? req.destinatario() : null;
        String texto = (req != null && req.mensaje() != null && !req.mensaje().isBlank())
                ? req.mensaje()
                : "Prueba de envío desde el panel administrativo (solicitada por "
                        + (usuario != null ? usuario.username() : "admin") + ").";
        var creada = service.procesar(new NotificacionRequest(
                "PRUEBA", "INFO", "EMAIL", "PANEL_WEB", "notificaciones",
                destino, "Prueba de notificación - Ferretería C&R", texto, null));
        return ResponseEntity.status(HttpStatus.CREATED).body(creada);
    }
}
