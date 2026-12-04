package pe.tecsup.ferreteria.notif.web.dto;

import java.time.Instant;

import pe.tecsup.ferreteria.notif.dominio.Notificacion;

public record NotificacionResponse(
        Long id,
        Instant fecha,
        String tipo,
        String nivel,
        String canal,
        String origen,
        String modulo,
        String destinatario,
        String titulo,
        String mensaje,
        String referenciaId,
        String estado,
        String errorDetalle,
        Instant enviadoEn
) {
    public static NotificacionResponse de(Notificacion n) {
        return new NotificacionResponse(
                n.getId(), n.getFecha(), n.getTipo(), n.getNivel(), n.getCanal(),
                n.getOrigen(), n.getModulo(), n.getDestinatario(), n.getTitulo(),
                n.getMensaje(), n.getReferenciaId(), n.getEstado(), n.getErrorDetalle(),
                n.getEnviadoEn());
    }
}
