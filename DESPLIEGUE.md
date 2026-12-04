# Guía de Despliegue — Sistema Integrado de Ferretería C&R

Este documento explica cómo desplegar el sistema completo (PostgreSQL 16, Backend Django, Microservicio de Reportes Spring Boot, Microservicio de Notificaciones Spring Boot, Panel Web React y App Móvil Android) tanto en un **servidor en la nube (Render)** como en un **entorno local**.

---

## 1. Despliegue en la Nube con Render (Blueprint automático)

El repositorio incluye en la raíz el archivo [`render.yaml`](render.yaml) y los `Dockerfile` de ambos microservicios Spring Boot para desplegar toda la arquitectura en un solo paso.

### Pasos para desplegar en Render:
1. Subir todos los cambios del repositorio a **GitHub** (`git add .`, `git commit`, `git push`).
2. Ingresar a [https://dashboard.render.com](https://dashboard.render.com) → **New +** → **Blueprint**.
3. Conectar el repositorio de GitHub. Render detectará automáticamente `render.yaml` en la raíz y creará:
   - `ferreteria-db` (PostgreSQL 16).
   - `ferreteria-django` (Backend Django REST con Gunicorn).
   - `ferreteria-reportes-ms` (Microservicio Spring Boot en Docker).
   - `ferreteria-notificaciones-ms` (Microservicio Spring Boot + Spring Security en Docker).
   - `ferreteria-admin` (Panel Web React como Static Site).
4. Cuando Render solicite las variables marcadas con `sync: false`, ingresar:
   - En `ferreteria-django`: `GROQ_API_KEY` (opcional; sin ella el bot usa el motor por reglas).
   - En `ferreteria-notificaciones-ms`: `MAIL_USERNAME`, `MAIL_PASSWORD` (contraseña de aplicación de Gmail), `MAIL_FROM` y `NOTIF_ADMIN_EMAIL`.
5. **Verificar URLs generadas:** si Render agrega algún sufijo aleatorio a los subdominios `.onrender.com`, actualizar `CORS_ALLOWED_ORIGINS` / `CORS_ORIGENES`, `MS_*_URL` y `VITE_*_URL` en el panel de Render y relanzar el build de `ferreteria-admin`.
6. **Crear usuario administrador inicial:** abrir la consola (*Shell*) de `ferreteria-django` en Render y ejecutar:
   ```bash
   python manage.py createsuperuser
   ```

---

## 2. Despliegue Local (Windows / Linux / macOS)

### Requisitos previos
- **PostgreSQL 16** (puerto `5432`, base de datos `ferreteria`).
- **Python 3.12+**
- **Java 17 (JDK)** y **Maven 3.9+**
- **Node.js 20+** y **npm**
- **Android Studio** (solo para compilar la app móvil)

### Orden de inicio de servicios

#### 1. Base de datos PostgreSQL
Crear la base de datos `ferreteria` en PostgreSQL (puerto `5432`).

#### 2. Backend Django (`http://localhost:8000`)
```bash
cd django/SISTEMA-FERRETERIA
python -m venv venv
# Windows PowerShell:
.\venv\Scripts\Activate.ps1
pip install -r requirements.txt
copy .env.example .env   # completar credenciales locales
python manage.py migrate
python manage.py runserver 0.0.0.0:8000
```
- Swagger UI: `http://localhost:8000/api/docs/`

#### 3. Microservicio de Reportes y Facturación (`http://localhost:8081`)
```bash
cd Spring/ferreteria-reportes-ms
mvn spring-boot:run
```
- Swagger UI: `http://localhost:8081/swagger-ui.html`

#### 4. Microservicio de Notificaciones (`http://localhost:8082`)
```bash
cd Spring/ferreteria-notificaciones-ms
copy .env.example .env   # completar MAIL_USERNAME, MAIL_PASSWORD, NOTIF_ADMIN_EMAIL
mvn spring-boot:run
```
- Swagger UI: `http://localhost:8082/swagger-ui.html`

#### 5. Panel Web React (`http://localhost:5173`)
```bash
cd ferreteria-admin
copy .env.example .env
npm install
npm run dev
```

#### 6. Aplicación Móvil Android (`FerreteriaCR_app`)
1. Abrir la carpeta `FerreteriaCR_app` en Android Studio.
2. Configurar la URL del backend Django (`http://10.0.2.2:8000/api/` en emulador o la URL HTTPS de Render / IP local en dispositivo físico).
3. Ejecutar en emulador o teléfono Android (API 26+).
