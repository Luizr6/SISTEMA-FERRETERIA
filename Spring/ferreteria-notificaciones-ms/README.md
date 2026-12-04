# ferreteria-notificaciones-ms: microservicio de notificaciones y seguridad (Spring Boot)

Segundo microservicio del **SISTEMA-FERRETERIA** (puerto `8082`). Centraliza el despacho proactivo de alertas por **correo electrónico (SMTP real o modo simulado)** y guarda el historial en su tabla propia `ms_notificacion`.

## Responsabilidades
1. **Seguridad con Spring Security + JWT:** valida los mismos tokens `access` HS256 que emite Django, y protege el registro interno servidor-a-servidor mediante `X-API-Key` (`MS_API_KEY`).
2. **Despacho por correo SMTP real:** soporta Gmail (`smtp.gmail.com:587` STARTTLS con contraseña de aplicación) o cualquier servidor SMTP. Si no se configuran credenciales, opera en modo `SIMULADO` registrando las notificaciones en `ms_notificacion` sin fallar.
3. **Historial y trazabilidad:** expone endpoints paginados y resumen para que el panel React muestre cada alerta (`ENVIADO`, `SIMULADO`, `ERROR`).

## Cómo levantarlo
```powershell
cd Spring\ferreteria-notificaciones-ms
# Opcional para correo real con Gmail (contraseña de aplicación):
# $env:MAIL_USERNAME="tucorreo@gmail.com"
# $env:MAIL_PASSWORD="tu-clave-de-aplicacion"
# $env:NOTIF_ADMIN_EMAIL="admin@tuferreteria.com"
mvn spring-boot:run
```
Swagger: http://localhost:8082/swagger-ui.html
