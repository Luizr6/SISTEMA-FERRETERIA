package pe.tecsup.ferreteria.notif.dominio;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Registro de cada notificación procesada por el microservicio (tabla ms_notificacion).
 */
@Entity
@Table(name = "ms_notificacion")
public class Notificacion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Instant fecha;

    @Column(nullable = false, length = 40)
    private String tipo;

    @Column(nullable = false, length = 12)
    private String nivel;

    @Column(nullable = false, length = 16)
    private String canal;

    @Column(nullable = false, length = 24)
    private String origen;

    @Column(length = 40)
    private String modulo;

    @Column(length = 180)
    private String destinatario;

    @Column(nullable = false, length = 180)
    private String titulo;

    @Column(nullable = false, columnDefinition = "text")
    private String mensaje;

    @Column(name = "referencia_id", length = 60)
    private String referenciaId;

    @Column(nullable = false, length = 14)
    private String estado;

    @Column(name = "error_detalle", length = 300)
    private String errorDetalle;

    @Column(name = "enviado_en")
    private Instant enviadoEn;

    protected Notificacion() {}

    public Notificacion(String tipo, String nivel, String canal, String origen, String modulo,
                        String destinatario, String titulo, String mensaje, String referenciaId) {
        this.fecha = Instant.now();
        this.tipo = tipo;
        this.nivel = nivel;
        this.canal = canal;
        this.origen = origen;
        this.modulo = modulo;
        this.destinatario = destinatario;
        this.titulo = titulo;
        this.mensaje = mensaje;
        this.referenciaId = referenciaId;
        this.estado = "PENDIENTE";
    }

    public void marcarEnviado() {
        this.estado = "ENVIADO";
        this.enviadoEn = Instant.now();
        this.errorDetalle = null;
    }

    public void marcarSimulado(String motivo) {
        this.estado = "SIMULADO";
        this.enviadoEn = Instant.now();
        this.errorDetalle = truncar(motivo, 300);
    }

    public void marcarError(String error) {
        this.estado = "ERROR";
        this.errorDetalle = truncar(error, 300);
    }

    private static String truncar(String s, int max) {
        if (s == null) return null;
        return s.length() <= max ? s : s.substring(0, max);
    }

    public Long getId() { return id; }
    public Instant getFecha() { return fecha; }
    public String getTipo() { return tipo; }
    public String getNivel() { return nivel; }
    public String getCanal() { return canal; }
    public String getOrigen() { return origen; }
    public String getModulo() { return modulo; }
    public String getDestinatario() { return destinatario; }
    public String getTitulo() { return titulo; }
    public String getMensaje() { return mensaje; }
    public String getReferenciaId() { return referenciaId; }
    public String getEstado() { return estado; }
    public String getErrorDetalle() { return errorDetalle; }
    public Instant getEnviadoEn() { return enviadoEn; }
}
