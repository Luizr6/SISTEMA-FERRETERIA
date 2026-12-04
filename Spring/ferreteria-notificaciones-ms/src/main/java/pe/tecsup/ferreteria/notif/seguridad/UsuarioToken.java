package pe.tecsup.ferreteria.notif.seguridad;

public record UsuarioToken(Long id, String username, String rol, boolean servicio) {

    public static UsuarioToken servicioInterno() {
        return new UsuarioToken(null, "servicio-interno", "SERVICIO", true);
    }

    public boolean esAdmin() {
        return "ADMIN".equals(rol);
    }
}
