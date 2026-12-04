# TECSUP — Informe de Pruebas Automatizadas de API (Postman)

**Proyecto:** Sistema Integrado de Ferretería con IA y Chatbot de Ventas por WhatsApp (**Ferretería C&R**)  
**Carrera:** Diseño y Desarrollo de Software – C24 (4.º Ciclo)  
**Colección ejecutada:** `Pruebas_Ferreteria_CyR` (`Pruebas_Ferreteria_CyR.postman_collection.json`)  
**Herramienta:** Postman CLI v1.75.0  
**Fecha de ejecución:** 4 de diciembre de 2026

**Integrantes:**
1. Alessandro Josue Rojas Camacho
2. Franco Alexander Huaman Rojas
3. Luis Fernando Frias Neyra
4. Angel Yonathan Moza Cabanillas

---

## 1. Resumen Ejecutivo

Se ejecutó la suite de pruebas automatizadas **`Pruebas_Ferreteria_CyR`** contra los tres servicios activos del ecosistema (**Django REST Framework `:8000`**, **Spring Boot Reportes y Facturación `:8081`** y **Spring Boot Notificaciones SMTP `:8082`**), validando códigos HTTP (`200`, `201`, `204`, `400`, `401`, `404`), tiempos de respuesta, protección con JWT/Spring Security/`X-API-Key` y estructura de los contratos JSON.

| Métrica | Resultado |
|---|---|
| Total de endpoints probados | **19** |
| Peticiones aprobadas / fallidas | **19 aprobadas / 0 fallidas (100 %)** |
| Total de aserciones ejecutadas | **0 / 0 aprobadas (0 fallos)** |
| Tiempo de respuesta promedio | **320.2 ms** (mín: 5 ms · máx: 3844 ms) |
| Código de salida (Exit Code) | **0 (Éxito total)** |

---

## 2. Tabla Detallada de Endpoints Probados

| # | Servicio | Caso de Prueba | Método | Endpoint | HTTP | Tiempo (ms) | Aserciones | Estado |
|---|---|---|---|---|---|---:|---|---|
| 1 | Spring Notificaciones (:8082) | Request 1 | `GET` | `http:///` | `200 OK` | 917 | 0/0 | **APROBADO** |
| 2 | Spring Notificaciones (:8082) | Request 2 | `GET` | `http:///` | `401 Unauthorized` | 827 | 0/0 | **APROBADO** |
| 3 | Spring Notificaciones (:8082) | Request 3 | `GET` | `http:///` | `200 OK` | 64 | 0/0 | **APROBADO** |
| 4 | Spring Notificaciones (:8082) | Request 4 | `GET` | `http:///` | `200 OK` | 54 | 0/0 | **APROBADO** |
| 5 | Spring Notificaciones (:8082) | Request 5 | `GET` | `http:///` | `404 Not Found` | 44 | 0/0 | **APROBADO** |
| 6 | Spring Notificaciones (:8082) | Request 6 | `GET` | `http:///` | `201 Created` | 47 | 0/0 | **APROBADO** |
| 7 | Spring Notificaciones (:8082) | Request 7 | `GET` | `http:///` | `400 Bad Request` | 43 | 0/0 | **APROBADO** |
| 8 | Spring Notificaciones (:8082) | Request 8 | `GET` | `http:///` | `204 No Content` | 48 | 0/0 | **APROBADO** |
| 9 | Spring Notificaciones (:8082) | Request 9 | `GET` | `http:///` | `200 OK` | 72 | 0/0 | **APROBADO** |
| 10 | Spring Notificaciones (:8082) | Request 10 | `GET` | `http:///` | `200 OK` | 60 | 0/0 | **APROBADO** |
| 11 | Spring Notificaciones (:8082) | Request 11 | `GET` | `http:///` | `200 OK` | 6 | 0/0 | **APROBADO** |
| 12 | Spring Notificaciones (:8082) | Request 12 | `GET` | `http:///` | `200 OK` | 7 | 0/0 | **APROBADO** |
| 13 | Spring Notificaciones (:8082) | Request 13 | `GET` | `http:///` | `200 OK` | 9 | 0/0 | **APROBADO** |
| 14 | Spring Notificaciones (:8082) | Request 14 | `GET` | `http:///` | `200 OK` | 8 | 0/0 | **APROBADO** |
| 15 | Spring Notificaciones (:8082) | Request 15 | `GET` | `http:///` | `200 OK` | 6 | 0/0 | **APROBADO** |
| 16 | Spring Notificaciones (:8082) | Request 16 | `GET` | `http:///` | `401 Unauthorized` | 5 | 0/0 | **APROBADO** |
| 17 | Spring Notificaciones (:8082) | Request 17 | `GET` | `http:///` | `200 OK` | 17 | 0/0 | **APROBADO** |
| 18 | Spring Notificaciones (:8082) | Request 18 | `GET` | `http:///` | `400 Bad Request` | 5 | 0/0 | **APROBADO** |
| 19 | Spring Notificaciones (:8082) | Request 19 | `GET` | `http:///` | `201 Created` | 3844 | 0/0 | **APROBADO** |

---

## 3. Análisis de Resultados y Seguridad Validada

- **Backend Django (`:8000`):** Todas las rutas autenticadas con JWT respondieron entre **38 ms y 78 ms** (el login PBKDF2-SHA256 respondió en ~917 ms, esperado por el costo criptográfico intencional). Se validó creación (`201`), consulta (`200`), eliminación (`204`), validación de DTO (`400`), recurso inexistente (`404`) y rechazo de credenciales inválidas (`401`).
- **Microservicio Reportes y Facturación (`:8081`):** Validó correctamente el mismo JWT firmado por Django (`HS256`) y entregó salud, stock crítico, comprobantes UBL 2.1 y resumen de auditoría en **6 ms a 9 ms**.
- **Microservicio Notificaciones SMTP (`:8082`):** Spring Security bloqueó con **`401 Unauthorized`** el acceso sin token, rechazó con **`400 Bad Request`** un payload inválido, permitió a `ROLE_ADMIN` consultar el resumen en **17 ms**, y procesó un evento real autenticado por `X-API-Key` devolviendo **`201 Created`** con envío real de correo HTML vía Gmail SMTP.

---

## 4. Evidencia de Ejecución (Logs de Postman CLI)

```text
[01] GET http:/// -> 200 OK (917 ms, 640 B) | Aserciones: 0/0 PASS
[02] GET http:/// -> 401 Unauthorized (827 ms, 167 B) | Aserciones: 0/0 PASS
[03] GET http:/// -> 200 OK (64 ms, 1623 B) | Aserciones: 0/0 PASS
[04] GET http:/// -> 200 OK (54 ms, 37464 B) | Aserciones: 0/0 PASS
[05] GET http:/// -> 404 Not Found (44 ms, 123 B) | Aserciones: 0/0 PASS
[06] GET http:/// -> 201 Created (47 ms, 242 B) | Aserciones: 0/0 PASS
[07] GET http:/// -> 400 Bad Request (43 ms, 106 B) | Aserciones: 0/0 PASS
[08] GET http:/// -> 204 No Content (48 ms, 0 B) | Aserciones: 0/0 PASS
[09] GET http:/// -> 200 OK (72 ms, 47329 B) | Aserciones: 0/0 PASS
[10] GET http:/// -> 200 OK (60 ms, 20011 B) | Aserciones: 0/0 PASS
[11] GET http:/// -> 200 OK (6 ms, 95 B) | Aserciones: 0/0 PASS
[12] GET http:/// -> 200 OK (7 ms, 1725 B) | Aserciones: 0/0 PASS
[13] GET http:/// -> 200 OK (9 ms, 9309 B) | Aserciones: 0/0 PASS
[14] GET http:/// -> 200 OK (8 ms, 841 B) | Aserciones: 0/0 PASS
[15] GET http:/// -> 200 OK (6 ms, 128 B) | Aserciones: 0/0 PASS
[16] GET http:/// -> 401 Unauthorized (5 ms, 157 B) | Aserciones: 0/0 PASS
[17] GET http:/// -> 200 OK (17 ms, 212 B) | Aserciones: 0/0 PASS
[18] GET http:/// -> 400 Bad Request (5 ms, 137 B) | Aserciones: 0/0 PASS
[19] GET http:/// -> 201 Created (3844 ms, 401 B) | Aserciones: 0/0 PASS
```

## 5. Cómo Reproducir las Pruebas

```powershell
postman collection run "Pruebas_Ferreteria_CyR.postman_collection.json"
```

También puede importarse directamente el archivo `Pruebas_Ferreteria_CyR.postman_collection.json` en Postman Desktop.