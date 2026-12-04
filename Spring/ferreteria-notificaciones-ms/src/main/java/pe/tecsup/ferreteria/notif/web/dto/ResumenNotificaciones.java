package pe.tecsup.ferreteria.notif.web.dto;

import java.util.Map;

public record ResumenNotificaciones(
        int dias,
        long total,
        long enviadas,
        long simuladas,
        long errores,
        String modoCorreo,
        String destinatarioDefecto,
        Map<String, Long> porTipo
) {}
