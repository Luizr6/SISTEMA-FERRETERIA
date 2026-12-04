package pe.tecsup.ferreteria.notif.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record NotificacionRequest(
        @Size(max = 40) String tipo,
        @Size(max = 12) String nivel,
        @Size(max = 16) String canal,
        @Size(max = 24) String origen,
        @Size(max = 40) String modulo,
        @Size(max = 180) String destinatario,
        @NotBlank(message = "El título es obligatorio.") @Size(max = 180) String titulo,
        @NotBlank(message = "El mensaje es obligatorio.") String mensaje,
        @Size(max = 60) String referenciaId
) {}
