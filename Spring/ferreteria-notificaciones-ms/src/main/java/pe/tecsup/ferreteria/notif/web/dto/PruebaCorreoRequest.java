package pe.tecsup.ferreteria.notif.web.dto;

import jakarta.validation.constraints.Size;

public record PruebaCorreoRequest(
        @Size(max = 180) String destinatario,
        @Size(max = 500) String mensaje
) {}
