# GALATECH

Sistema de seguimiento y gestión de reparaciones con Angular 21, Spring Boot 3.5 y Supabase PostgreSQL. Angular solo consume la API REST; las credenciales de PostgreSQL y la lógica de acceso viven en Spring Boot.

## Estructura

- `src/`: sitio público, seguimiento, inicio de sesión y paneles Angular.
- `backend/`: API REST, JPA, JWT, BCrypt y control de acceso por rol.
- `database/galatech_schema.sql`: esquema idempotente documentado y ampliaciones aplicadas.

## Requisitos

- Node.js compatible con Angular CLI 21 y npm.
- JDK 21 y Maven 3.9 o superior.
- Proyecto Supabase activo con acceso PostgreSQL. Las tablas se migraron sin eliminar filas ni relaciones a `usuarios`, `clientes`, `equipos`, `reparaciones` e `historial_reparaciones`.

## Configurar PostgreSQL y administrador

1. Copia `backend/.env.example` a `backend/.env`.
2. En Supabase abre **Database > Connect** y copia host, puerto, usuario y contraseña. Usa SSL (`sslmode=require`) en `DB_URL`.
3. Reemplaza `DB_PASSWORD` con la contraseña de base de datos. No es la contraseña de Supabase Auth.
4. Define `JWT_SECRET` como una cadena aleatoria de 32 bytes o más.
5. Define `ADMIN_EMAIL` y `ADMIN_PASSWORD` (mínimo 12 caracteres). Spring crea ese administrador solo si el correo aún no existe. Las credenciales no se incluyen en el repositorio.
6. `backend/.env` está ignorado por Git.

La instancia Supabase MCP inspeccionada fue `pquntjfnuatlltrwukzx` (PostgreSQL 17.12). Las columnas agregadas se aplicaron en remoto mediante MCP. El script SQL permite reproducir/verificar la estructura, y usa `IF NOT EXISTS` para conservar filas existentes.

El entorno remoto contiene registros de demostración: cinco reparaciones cubren los estados desde recepción hasta entrega, con clientes, equipos, técnicos y quince eventos de historial. Códigos públicos de prueba: `GT-DEMO-0001` a `GT-DEMO-0005`. Las cuentas de demostración se entregaron fuera del repositorio.

## Ejecutar

Terminal 1, API:

```powershell
cd backend
Copy-Item .env.example .env  # solo la primera vez
mvn spring-boot:run
```

Terminal 2, Angular:

```powershell
npm install
npm start
```

Abre `http://localhost:4200`. La API queda en `http://localhost:8080/api`. La URL se configura en `src/app/core.ts` (`API_URL`) para despliegues.


