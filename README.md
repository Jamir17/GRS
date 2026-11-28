# Sistema RSU — Gestión de Residuos Sólidos

Aplicación web para administrar el servicio municipal de recolección de residuos sólidos de la Municipalidad Distrital de José Leonardo Ortiz. Permite organizar vehículos, trabajadores, turnos, zonas y programaciones; registrar asistencias, cambios y mantenimientos; y exponer servicios para aplicaciones móviles de conductores y ciudadanos.

Este repositorio contiene el panel administrativo y el backend de las API móviles. Los clientes móviles se desarrollan por separado.

## Contenido

- [Funcionalidades](#funcionalidades)
- [Tecnologías](#tecnologías)
- [Requisitos](#requisitos)
- [Instalación local](#instalación-local)
- [Instalación con Laragon](#instalación-con-laragon)
- [Alternativa con SQLite](#alternativa-con-sqlite)
- [Datos de demostración y cuentas](#datos-de-demostración-y-cuentas)
- [Usuarios y permisos](#usuarios-y-permisos)
- [Flujo de uso](#flujo-de-uso)
- [API para aplicaciones móviles](#api-para-aplicaciones-móviles)
- [Estructura del proyecto](#estructura-del-proyecto)
- [Pruebas y formato](#pruebas-y-formato)
- [Actualizar el proyecto](#actualizar-el-proyecto)
- [Docker opcional](#docker-opcional)
- [Configuración para un servidor](#configuración-para-un-servidor)
- [Solución de problemas](#solución-de-problemas)
- [Licencia](#licencia)

## Funcionalidades

| Módulo | Funciones |
| --- | --- |
| Panel principal | Resumen de la operación e indicadores del servicio. |
| Usuarios | Administración de cuentas, estados, tipos de usuario y permisos individuales. |
| Vehículos | Registro de unidades, capacidad, estado, imágenes e imagen principal. |
| Catálogos de vehículos | Colores, marcas, modelos y tipos de vehículos. |
| Personal | Trabajadores, cargos, datos laborales y vinculación con cuentas de acceso. |
| Contratos | Registro y control de los contratos del personal. |
| Asistencias | Entradas, salidas y asistencia por fecha y turno; marcación pública con DNI y contraseña. |
| Vacaciones | Solicitudes, aprobación, rechazo y consulta de días disponibles. |
| Zonas | Ubicación por departamento, provincia y distrito; delimitación de polígonos en mapas. |
| Turnos y feriados | Horarios de trabajo y sincronización de feriados de Perú mediante servicios externos. |
| Grupos de personal | Cuadrillas con conductor, ayudantes, vehículo, zona, turno y días de trabajo. |
| Programaciones | Asignación del servicio, validación de disponibilidad, generación masiva y finalización. |
| Cambios de programación | Motivos, previsualización de cambios masivos e historial de modificaciones. |
| Mantenimientos | Periodos, horarios por vehículo y responsable, días generados, observaciones y evidencia fotográfica. |
| API de conductores | Acceso, consulta de asignaciones, inicio y cierre de recorridos y registro de coordenadas GPS. |
| API de ciudadanos | Registro, selección o detección de zona, consulta del servicio, seguimiento e historial de recorridos y calificaciones. |

El mantenimiento se organiza en tres niveles:

~~~text
Periodo de mantenimiento
└── Horarios por vehículo y responsable
    └── Detalles por fecha: pendiente, realizado o no realizado
~~~

Las actividades de mantenimiento pueden ser preventivas, de limpieza o de reparación. El sistema valida solapamientos y conserva la evidencia de los días registrados al modificar los periodos.

## Tecnologías

Versiones de referencia de los archivos de dependencias actuales:

| Tecnología | Versión | Uso |
| --- | --- | --- |
| PHP | 8.5 recomendado | Ejecución del backend. |
| Laravel | 13.36 | Framework principal. |
| Laravel Jetstream / Fortify | 5.5 / 1.41 | Acceso, registro, perfil, recuperación de contraseña y autenticación de dos factores. |
| Laravel Sanctum | 4.3 | Tokens de acceso para las API. |
| Livewire | 3.8 | Componentes de la interfaz de Jetstream. |
| Laravel AdminLTE | 4.0 | Panel administrativo. |
| Yajra DataTables | 13.0 | Tablas con procesamiento del lado del servidor. |
| Tailwind CSS | 3.4 | Estilos de la interfaz de Jetstream. |
| Vite | 8.3 | Desarrollo y compilación de recursos frontend. |
| MySQL | 8.4 en la configuración Docker | Base de datos del entorno de contenedores. |
| SQLite | Según la extensión de PHP | Alternativa local y base de datos de pruebas. |
| PHPUnit | 12.5 | Pruebas automatizadas. |
| Laravel Pint | 1.32 | Formato de código PHP. |

Las vistas también utilizan Bootstrap, jQuery, SweetAlert2, Leaflet y complementos de mapas y tablas. Algunos recursos se cargan desde CDN y requieren conexión a Internet.

## Requisitos

- **PHP 8.5 recomendado; mínimo 8.4.1 con el `composer.lock` actual.** Aunque `composer.json` declara `^8.3`, las dependencias bloqueadas de Symfony requieren al menos 8.4.1. PHP 8.2 no permite ejecutar esta instalación.
- **Composer 2**.
- **Node.js 22.13 o superior y npm**, para cubrir los requisitos de Vite y del ejecutor de desarrollo opcional.
- **Git**.
- **MySQL**, o SQLite si se elige la instalación alternativa.
- Extensiones PHP de la aplicación y sus herramientas: `ctype`, `curl`, `dom`, `fileinfo`, `filter`, `hash`, `mbstring`, `openssl`, `PDO`, `session`, `tokenizer`, `xml` y `xmlwriter`.
- `pdo_mysql` para MySQL; `pdo_sqlite` y `sqlite3` para SQLite y las pruebas.
- Permiso de escritura en `storage/` y `bootstrap/cache/`.

Comprueba las herramientas antes de instalar:

~~~sh
php -v
php --ini
php -m
composer --version
node --version
npm --version
git --version
~~~

PHP de la terminal y PHP del servidor web deben ser compatibles con las dependencias.

## Instalación local

Los siguientes pasos preparan una instalación nueva con MySQL. Ejecuta los comandos desde la carpeta del proyecto.

### 1. Clonar el repositorio

~~~sh
git clone https://github.com/zeta143/proyecto-topicos.git
cd proyecto-topicos
~~~

### 2. Instalar dependencias

~~~sh
composer install --no-interaction
npm ci
~~~

Se utiliza `composer install` y `npm ci` para respetar las versiones de `composer.lock` y `package-lock.json`.

### 3. Crear el archivo de entorno

En Windows PowerShell:

~~~powershell
Copy-Item .env.example .env
~~~

En Linux o macOS:

~~~bash
cp .env.example .env
~~~

Si ya tienes un archivo `.env`, conserva su configuración en lugar de reemplazarlo.

### 4. Configurar la aplicación y MySQL

Crea una base de datos vacía desde tu administrador de MySQL o con:

~~~sql
CREATE DATABASE proyecto_topicos
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;
~~~

Edita `.env`. Este ejemplo usa una instalación local de MySQL con el usuario `root` sin contraseña; ajusta las credenciales a tu equipo:

~~~dotenv
APP_NAME="Sistema RSU"
APP_ENV=local
APP_DEBUG=true
APP_URL=http://127.0.0.1:8000
APP_TIMEZONE=America/Lima
APP_LOCALE=es
APP_FALLBACK_LOCALE=en

DB_CONNECTION=mysql
DB_HOST=127.0.0.1
DB_PORT=3306
DB_DATABASE=proyecto_topicos
DB_USERNAME=root
DB_PASSWORD=

SESSION_DRIVER=database
CACHE_STORE=database
QUEUE_CONNECTION=database
FILESYSTEM_DISK=local
MAIL_MAILER=log
~~~

`APP_URL` debe coincidir con la dirección desde la que abrirás la aplicación. La zona horaria de referencia es `America/Lima`, utilizada también por los recorridos móviles.

Con `MAIL_MAILER=log`, los mensajes se escriben en `storage/logs/laravel.log`; para enviarlos a una bandeja de correo hay que configurar un servicio SMTP.

### 5. Generar la clave de la aplicación

~~~sh
php artisan key:generate --no-interaction
~~~

Este comando completa `APP_KEY` en `.env`. Genera la clave al instalar; conserva la misma clave al actualizar una instalación existente.

### 6. Crear las tablas y cargar datos iniciales

~~~sh
php artisan migrate --seed --no-interaction
~~~

Las migraciones crean las tablas de los módulos, sesiones, caché, colas y tokens. El seeder principal carga catálogos, personal de demostración, vehículos, zonas, contratos, asistencias, vacaciones y cuentas administrativas.

Para crear solamente las tablas:

~~~sh
php artisan migrate --no-interaction
~~~

En ese caso, carga al menos los tipos de usuario y permisos antes de preparar una cuenta administrativa:

~~~sh
php artisan db:seed --class=TiposUsuariosYPermisosSeeder --no-interaction
~~~

### 7. Habilitar los archivos públicos

~~~sh
php artisan storage:link --no-interaction
~~~

Este enlace permite acceder a las imágenes de vehículos, fotos y evidencias almacenadas en `storage/app/public`.

### 8. Compilar los recursos frontend

~~~sh
npm run build
~~~

### 9. Iniciar la aplicación

En una terminal:

~~~sh
php artisan serve --host=127.0.0.1 --port=8000 --no-interaction
~~~

Abre la dirección que muestra Artisan y entra en `/login`.

Para trabajar con recarga de recursos frontend, abre otra terminal:

~~~sh
npm run dev
~~~

Si utilizas trabajos en segundo plano con `QUEUE_CONNECTION=database`, abre una tercera terminal:

~~~sh
php artisan queue:work --no-interaction
~~~

También está disponible el comando que inicia conjuntamente servidor, cola y Vite:

~~~sh
composer run dev
~~~

Con los recursos compilados puedes consultar la aplicación sin mantener Vite en ejecución.

## Instalación con Laragon

1. Coloca o clona el proyecto dentro de la carpeta `www` de Laragon.
2. Selecciona una versión compatible de PHP y abre una terminal nueva.
3. Inicia el servidor web y MySQL.
4. Sigue los pasos de instalación local: dependencias, `.env`, clave, migraciones, datos y enlace de almacenamiento.
5. Configura el sitio para que su raíz pública sea la carpeta **`public/`** del proyecto.
6. Ajusta `APP_URL` al dominio del sitio. En el entorno local de referencia es `http://proyecto-topicos.test`.
7. Ejecuta `npm run build` o mantén `npm run dev` abierto.

Cuando Laragon sirve el sitio, puedes acceder mediante su dominio sin ejecutar `php artisan serve`.

Si PowerShell sigue detectando PHP 8.2 después de seleccionar otra versión en Laragon, revisa el apartado de solución de problemas.

## Alternativa con SQLite

Esta opción evita instalar un servidor MySQL para el desarrollo local.

1. Habilita `pdo_sqlite` y `sqlite3` en el PHP utilizado.
2. Crea el archivo de base de datos.

En PowerShell:

~~~powershell
if (-not (Test-Path database/database.sqlite)) {
    New-Item -ItemType File -Path database/database.sqlite
}
~~~

En Linux o macOS:

~~~bash
touch database/database.sqlite
~~~

3. Configura `.env`:

~~~dotenv
DB_CONNECTION=sqlite
~~~

Elimina o comenta `DB_DATABASE` si contiene el nombre de la base MySQL. Al no definir esa variable, la configuración utiliza `database/database.sqlite` dentro del proyecto.

4. Limpia la configuración y ejecuta las migraciones:

~~~sh
php artisan config:clear --no-interaction
php artisan migrate --seed --no-interaction
~~~

Continúa con el enlace de almacenamiento, la compilación de recursos y el inicio de la aplicación.

## Datos de demostración y cuentas

Después de ejecutar el seeder principal, se crean estas cuentas de desarrollo:

| Cuenta | Correo | Contraseña |
| --- | --- | --- |
| Administrador | `admin@sistema.com` | `12345678` |
| Administrador del Sistema | `administracion@munijlo.test` | `password` |

Estas credenciales proceden de `AdminUserSeeder` y `DatabaseSeeder`. Úsalas únicamente para desarrollo y cambia sus contraseñas si las cuentas se conservan en otro entorno.

Los seeders de demostración pueden actualizar registros existentes, incluidas contraseñas de las cuentas de ejemplo. La actualización habitual de la aplicación no requiere volver a ejecutarlos.

### Escenarios adicionales

El seeder principal no ejecuta automáticamente todos los escenarios opcionales:

| Seeder | Contenido y condición |
| --- | --- |
| `DatabaseSeeder` | Datos iniciales generales y cuentas administrativas. |
| `TiposUsuariosYPermisosSeeder` | Catálogo de tipos y permisos según `config/permisos.php`. |
| `DatosOperativosSeeder` | Cuadrillas, programaciones y asistencias de ejemplo relativas a la fecha de ejecución. |
| `ProgramacionSeeder` | Programaciones para grupos activos que ya tengan sus días de trabajo configurados. |
| `MantenimientoSeeder` | Un plan del mes actual con horarios y detalles; requiere vehículos y personal y se omite si ya existen periodos de mantenimiento. |

Para ampliar una base de desarrollo ya inicializada:

~~~sh
php artisan db:seed --class=DatosOperativosSeeder --no-interaction
php artisan db:seed --class=MantenimientoSeeder --no-interaction
~~~

## Usuarios y permisos

El sistema distingue estos tipos de usuario:

| Tipo | Acceso |
| --- | --- |
| Administrador | Acceso general cuando la cuenta está activa. |
| Operador | Acciones asignadas individualmente por el administrador. |
| Consulta | Acciones de consulta u otros permisos asignados individualmente. |

Seleccionar Operador o Consulta no concede permisos automáticamente. Las plantillas de `config/plantillas_usuario.php` son propuestas que el administrador debe aplicar y guardar en la pantalla de permisos.

El catálogo de módulos y acciones está en `config/permisos.php`. Al incorporar nuevos permisos, sincroniza el catálogo con:

~~~sh
php artisan db:seed --class=TiposUsuariosYPermisosSeeder --no-interaction
~~~

### Preparar una cuenta administrativa existente

Después de crear una cuenta y cargar el catálogo de tipos:

~~~sh
php artisan usuarios:asignar-admin correo@ejemplo.com --force --no-interaction
~~~

El comando asigna el tipo Administrador y activa la cuenta. El correo debe existir: no crea usuarios.

### Vincular trabajadores existentes con cuentas de acceso

Para personal cargado previamente que todavía no tiene usuario:

~~~sh
php artisan usuarios:sincronizar-personal --no-interaction
~~~

Este primer comando muestra una simulación. Para crear las cuentas:

~~~sh
php artisan usuarios:sincronizar-personal --aplicar --no-interaction
~~~

La sincronización reutiliza el hash de contraseña del trabajador y muestra los registros que requieren revisión por conflictos de correo, DNI o contraseña.

Con los datos de demostración, la conductora `ana.torres@munijlo.test` tiene la contraseña `password`. Su cuenta móvil estará disponible después de vincularla con este comando, siempre que el usuario y el trabajador estén activos.

La verificación por correo está desactivada en `config/fortify.php`. Las opciones de autenticación, perfil y segundo factor se administran en esa configuración y en Jetstream.

## Flujo de uso

1. Inicia sesión como administrador y revisa los catálogos de vehículos, cargos y turnos.
2. Registra el personal, sus contratos y las cuentas necesarias; asigna permisos a quienes utilizarán el panel.
3. Define las zonas y dibuja sus perímetros; revisa los feriados.
4. Forma cuadrillas con conductor, ayudantes, vehículo y días de trabajo.
5. Registra asistencias y genera programaciones individuales o masivas. Las validaciones comprueban la disponibilidad de los recursos.
6. Gestiona sustituciones desde Cambios, revisa la previsualización y consulta el historial.
7. Desde el cliente móvil del conductor, consulta la programación del día, inicia el recorrido, envía coordenadas y finaliza con una observación.
8. Desde el cliente ciudadano, selecciona una zona, consulta su servicio, sigue los recorridos y registra una calificación.
9. Programa y revisa los mantenimientos de la flota, completando los detalles y sus evidencias.

La marcación pública está en `/marcacion` y solicita DNI de ocho dígitos y contraseña del trabajador. No requiere iniciar una sesión administrativa.

## API para aplicaciones móviles

Las rutas se definen en `routes/api.php` y llevan el prefijo `/api`.

Envía estas cabeceras para peticiones JSON:

~~~http
Accept: application/json
Content-Type: application/json
~~~

Los accesos de conductor y ciudadano devuelven un campo `token`. Para las rutas protegidas utiliza el token del tipo de cuenta correspondiente:

~~~http
Authorization: Bearer <token>
~~~

### Conductores

| Método | Ruta | Acceso / función |
| --- | --- | --- |
| POST | `/api/conductor/login` | Público; obtiene un token. |
| GET | `/api/conductor/perfil` | Token; perfil del conductor. |
| POST | `/api/conductor/logout` | Token; revoca el token actual. |
| GET | `/api/conductor/programaciones` | Token; asignaciones del conductor. |
| GET | `/api/conductor/programaciones/{programacion}` | Token; detalle y asistencia de la cuadrilla. |
| POST | `/api/conductor/programaciones/{programacion}/iniciar-recorrido` | Token; inicia o reanuda el recorrido. |
| GET | `/api/conductor/recorridos` | Token; listado de recorridos. |
| GET | `/api/conductor/recorridos/{recorrido}` | Token; detalle del recorrido. |
| POST | `/api/conductor/recorridos/{recorrido}/coordenadas` | Token; registra una posición GPS. |
| POST | `/api/conductor/recorridos/{recorrido}/finalizar` | Token; finaliza con una observación. |

Ejemplo de acceso con una cuenta de demostración previamente sincronizada:

~~~http
POST /api/conductor/login
Accept: application/json
Content-Type: application/json

{
  "email": "ana.torres@munijlo.test",
  "password": "password",
  "device_name": "Cliente de pruebas"
}
~~~

El usuario debe estar vinculado a un trabajador activo cuyo cargo contenga Conductor o Chofer. Los tokens emitidos para conductores tienen una vigencia de 30 días.

Para iniciar un recorrido, la programación debe pertenecer al conductor y corresponder al día actual; el conductor y todos sus ayudantes deben tener asistencia de ingreso presente. Al finalizar, se exige `observacion` de hasta 500 caracteres.

Ejemplo de coordenadas para un recorrido en curso:

~~~json
{
  "latitud": -6.75,
  "longitud": -79.83
}
~~~

### Ciudadanos

| Método | Ruta | Acceso / función |
| --- | --- | --- |
| GET | `/api/ciudadano/zonas` | Público; zonas activas disponibles. |
| POST | `/api/ciudadano/detectar-zona` | Público; detecta una zona con latitud y longitud. |
| POST | `/api/ciudadano/registro` | Público; crea una cuenta y devuelve un token. |
| POST | `/api/ciudadano/login` | Público; obtiene un token. |
| GET | `/api/ciudadano/perfil` | Token; datos del ciudadano. |
| PUT | `/api/ciudadano/zona` | Token; actualiza `zona_id`. |
| POST | `/api/ciudadano/logout` | Token; cierra la sesión actual. |
| GET | `/api/ciudadano/programaciones` | Token; servicio programado en su zona. |
| GET | `/api/ciudadano/programaciones/{programacion}` | Token; detalle de una programación de su zona. |
| GET | `/api/ciudadano/recorridos` | Token; historial de recorridos completados. |
| GET | `/api/ciudadano/recorridos/{recorrido}` | Token; detalle de un recorrido. |
| GET | `/api/ciudadano/recorridos/{recorrido}/seguimiento` | Token; seguimiento del recorrido. |
| POST | `/api/ciudadano/recorridos/{recorrido}/calificar` | Token; calificación de 1 a 5 estrellas y comentario opcional. |

Ejemplo de registro; sustituye `zona_id` por un identificador devuelto por el listado de zonas y utiliza un DNI y un correo nuevos:

~~~http
POST /api/ciudadano/registro
Accept: application/json
Content-Type: application/json

{
  "dni": "12345678",
  "nombres": "María",
  "apellidos": "Pérez",
  "email": "maria@example.com",
  "password": "clave-de-prueba",
  "zona_id": 1,
  "device_name": "Cliente ciudadano"
}
~~~

El registro exige DNI de ocho dígitos y contraseña de al menos seis caracteres. La detección de zona utiliza `latitud` y `longitud`; si la ubicación no está dentro de un polígono, puede devolver una zona cercana junto con `dentro_de_poligono: false`.

Ejemplo de calificación:

~~~json
{
  "estrellas": 5,
  "comentario": "El servicio se realizó según lo programado."
}
~~~

También existe `GET /api/user`, protegido por Sanctum, para consultar la identidad autenticada.

### Conexión desde un dispositivo

Configura el cliente móvil con una dirección del backend accesible desde ese dispositivo. `localhost` en un teléfono apunta al propio teléfono.

Para pruebas en una red local, el servidor de desarrollo puede escuchar en todas las interfaces:

~~~sh
php artisan serve --host=0.0.0.0 --port=8000 --no-interaction
~~~

El cliente debe usar la IP del equipo servidor y el puerto configurado. Revisa también el acceso permitido por el firewall y la configuración HTTP/HTTPS del cliente.

## Estructura del proyecto

~~~text
app/
├── Actions/                 Acciones de autenticación y cuentas
├── Console/Commands/        Administración y sincronización de usuarios
├── Http/
│   ├── Controllers/admin/   Controladores del panel
│   ├── Controllers/api/     Controladores de conductores y ciudadanos
│   ├── Middleware/          Control de acceso y caché
│   └── Requests/            Validación de peticiones
├── Models/                  Entidades y relaciones
├── Providers/               Registro de servicios y permisos
└── Services/                Reglas de programación, disponibilidad y mantenimiento
config/                      Configuración de aplicación, permisos y autenticación
database/
├── factories/               Datos para pruebas
├── migrations/              Evolución del esquema
└── seeders/                 Catálogos y escenarios de demostración
public/                      Entrada web y recursos públicos
resources/
├── css/                     Estilos compilados con Vite
├── js/                      Entradas JavaScript
└── views/                   Vistas Blade
routes/                      Rutas web, API y consola
storage/                     Archivos, sesiones, vistas compiladas y registros
tests/                       Pruebas unitarias y de funcionalidad
~~~

Relaciones principales:

- Personal se relaciona con contratos, asistencias, vacaciones y una cuenta de usuario opcional.
- Una cuadrilla reúne conductor, ayudantes, vehículo, zona y turno.
- Una programación asigna esos recursos para una fecha y conserva un historial de cambios.
- Un recorrido pertenece a una programación y registra coordenadas y calificaciones.
- Un ciudadano pertenece a una zona.
- Un periodo de mantenimiento contiene horarios; cada horario genera detalles por fecha.

## Pruebas y formato

La configuración de `phpunit.xml` utiliza SQLite en memoria, caché y sesiones en memoria, y colas síncronas. Habilita las extensiones SQLite incluso si tu base de desarrollo es MySQL y evita variables externas `DB_*` que sobrescriban el entorno de pruebas.

Para ejecutar la suite:

~~~sh
composer test
~~~

Para una ejecución compacta o una prueba concreta:

~~~sh
php artisan test --compact
php artisan test --compact tests/Feature/MantenimientoControllerTest.php
~~~

También puedes invocar el ejecutor directamente:

~~~sh
php vendor/bin/phpunit
~~~

La suite cubre autenticación, permisos, datos iniciales, personal, vehículos, contratos, asistencias, vacaciones, zonas, programaciones, cambios y mantenimientos. Los archivos de prueba están en `tests/Feature` y `tests/Unit`.

Para dar formato a los archivos PHP modificados:

~~~sh
php vendor/bin/pint --dirty --format agent
~~~

Para comprobar la compilación del frontend:

~~~sh
npm run build
~~~

## Actualizar el proyecto

Con tus cambios locales guardados en un commit, actualiza con:

~~~sh
git pull --ff-only
composer install --no-interaction
npm ci
php artisan migrate --no-interaction
npm run build
~~~

Si Git avisa que el pull sobrescribiría archivos y todavía no quieres hacer un commit, guarda primero un respaldo temporal:

~~~sh
git stash push --include-untracked -m "Respaldo antes de actualizar"
git pull --ff-only
git stash apply 'stash@{0}'
~~~

Después continúa con la instalación de dependencias, migraciones y compilación. `stash apply` conserva el respaldo para revisarlo con `git stash list`. Si aparecen conflictos, resuélvelos antes de continuar.

Las migraciones actualizan el esquema existente; los seeders de demostración son un paso aparte y no forman parte de una actualización habitual.

## Docker opcional

La copia local incluye una configuración auxiliar de Docker, pero **`Dockerfile`, `docker-compose.yml`, `nginx.conf`, `docker-php.ini`, `.dockerignore` y `.env.docker*` están excluidos por el `.gitignore` actual**. Por eso no se obtienen al clonar el repositorio. Este procedimiento requiere disponer previamente de esos archivos.

Antes de preparar una imagen para Linux, revisa también la observación sobre mayúsculas de los controladores API en [Solución de problemas](#solución-de-problemas). Esta sección describe la configuración existente; no sustituye una validación de la imagen construida.

La configuración utiliza PHP 8.5-FPM, Nginx, MySQL 8.4 y una etapa Node.js 22 para compilar recursos:

| Servicio | Función |
| --- | --- |
| `db` | MySQL con volumen persistente y comprobación de disponibilidad. |
| `migrate` | Ejecuta las migraciones antes de iniciar la aplicación. |
| `app` | PHP-FPM y código Laravel. |
| `web` | Nginx, recursos públicos y acceso al servidor. |

### Preparar y construir

Copia el ejemplo de entorno, si dispones de él:

~~~powershell
Copy-Item .env.docker.example .env.docker
~~~

En Linux o macOS utiliza `cp .env.docker.example .env.docker`.

Para construir imágenes locales, configura estas variables en `.env.docker`:

~~~dotenv
DOCKERHUB_USERNAME=rsu-local
IMAGE_TAG=local
APP_PORT=8080
APP_ENV=production
APP_DEBUG=false
APP_URL=http://localhost:8080
DB_HOST=db
DB_DATABASE=proyecto_topicos
DB_USERNAME=topicos
DB_PASSWORD=elige_una_clave_privada
MYSQL_ROOT_PASSWORD=elige_otra_clave_privada
~~~

`DOCKERHUB_USERNAME` se utiliza aquí como prefijo de las etiquetas locales; estos comandos no publican imágenes.

~~~sh
docker build --target app --tag rsu-local/proyecto-topicos-app:local .
docker build --target web --tag rsu-local/proyecto-topicos-web:local .
~~~

Para obtener la clave de una instalación nueva:

~~~sh
docker run --rm --entrypoint php rsu-local/proyecto-topicos-app:local artisan key:generate --show --no-interaction
~~~

Copia la clave generada en `APP_KEY` de `.env.docker`, conservando las demás variables del archivo de ejemplo.

### Iniciar y administrar

~~~sh
docker compose --env-file .env.docker up -d
docker compose --env-file .env.docker ps -a
docker compose --env-file .env.docker logs --tail=100 app web migrate
~~~

El puerto predeterminado del servidor web es 8080 y se publica en la interfaz local del equipo. El servicio `migrate` crea las tablas, pero no carga los seeders.

Solo para cargar la demostración en una base nueva destinada a desarrollo:

~~~sh
docker compose --env-file .env.docker exec app php artisan db:seed --force --no-interaction
~~~

Para detener los servicios conservando los volúmenes:

~~~sh
docker compose --env-file .env.docker down
~~~

Los datos de MySQL se conservan en `mysql-data`; los archivos de Laravel, en `app-storage`. Eliminar estos volúmenes elimina sus datos. La configuración actual no incluye un servicio separado de colas y utiliza `QUEUE_CONNECTION=sync` en el ejemplo Docker.

## Configuración para un servidor

Al preparar una instalación fuera del entorno local:

- Utiliza una versión de PHP compatible y configura la raíz web en `public/`.
- Establece `APP_ENV=production`, `APP_DEBUG=false`, la dirección pública correcta en `APP_URL` y credenciales propias de base de datos y correo.
- Conserva `APP_KEY` y configura HTTPS.
- Instala las dependencias de producción y compila los recursos con los archivos de bloqueo.
- Ejecuta las migraciones y habilita el enlace de almacenamiento.
- Prepara una cuenta administrativa propia; los seeders de demostración contienen cuentas y datos de prueba.
- Mantén copias de seguridad de la base de datos, `storage/app` y la configuración privada.
- Si utilizas una cola asíncrona, administra su proceso de trabajo.

Comandos habituales, una vez configurado el entorno:

~~~sh
composer install --no-dev --optimize-autoloader --no-interaction
npm ci
npm run build
php artisan migrate --force --no-interaction
php artisan storage:link --no-interaction
php artisan config:cache --no-interaction
php artisan view:cache --no-interaction
~~~

Para preparar el catálogo de permisos sin los datos de demostración:

~~~sh
php artisan db:seed --class=TiposUsuariosYPermisosSeeder --force --no-interaction
~~~

Después crea una cuenta mediante el registro disponible y asígnale el tipo Administrador con `usuarios:asignar-admin`.

## Solución de problemas

| Problema | Revisión o solución |
| --- | --- |
| Composer exige una versión superior de PHP | Ejecuta `php -v`, `php --ini` y, en Windows, `where.exe php`. Selecciona PHP 8.5 o una versión compatible desde 8.4.1 y abre una terminal nueva. |
| `could not find driver` | Habilita `pdo_mysql` o las extensiones SQLite según la conexión. Las pruebas requieren SQLite. |
| `Unknown database` o conexión rechazada | Comprueba que MySQL esté iniciado, que la base exista y que host, puerto y credenciales coincidan con `.env`. |
| `No application encryption key has been specified` | En una instalación nueva ejecuta `php artisan key:generate --no-interaction`. |
| `Unable to locate file in Vite manifest` o `Vite manifest not found` | Ejecuta `npm run build` o inicia `npm run dev`. |
| La aplicación intenta usar un servidor Vite que ya no está abierto | Inicia Vite o elimina el archivo residual `public/hot` y ejecuta `npm run build`. |
| No aparecen imágenes | Revisa `php artisan storage:link --no-interaction`, los archivos en `storage/app/public` y el valor de `APP_URL`. |
| No permite crear el enlace en Windows | Habilita el modo desarrollador de Windows o usa una terminal con los permisos necesarios para enlaces simbólicos. |
| Los cambios de `.env` no se reflejan | Ejecuta `php artisan config:clear --no-interaction`. Si cambiaste vistas, utiliza `php artisan view:clear --no-interaction`. |
| Respuesta 403 en el panel | Comprueba el estado de la cuenta, su tipo y los permisos guardados por el administrador. |
| Respuesta 401 en la API | Revisa la cabecera Bearer, el token y su vigencia. |
| El conductor recibe 403 al iniciar sesión | Debe tener usuario y trabajador activos, estar vinculado al registro de Personal y tener cargo de conductor o chofer. |
| No se puede iniciar un recorrido | Comprueba la fecha de la programación, el conductor asignado y la asistencia de ingreso presente de todos los integrantes. |
| No llegan correos | Con `MAIL_MAILER=log` se escriben en el registro; configura SMTP para enviarlos. |
| El mapa o los complementos no cargan | Revisa la conexión a Internet y el acceso a los CDN y teselas de mapas. |
| Git impide el pull por cambios locales | Guarda los cambios en un commit o utiliza el procedimiento con stash descrito en Actualizar el proyecto. |

### Mayúsculas en Linux y Docker

Los archivos de los controladores móviles se encuentran actualmente en `app/Http/Controllers/api/`, mientras que sus namespaces utilizan `App\Http\Controllers\Api`.

Windows puede resolver esa diferencia de mayúsculas; en sistemas con nombres de archivo sensibles a mayúsculas puede impedir la carga PSR-4. Antes de desplegar allí, alinea el nombre de la carpeta y los namespaces, conserva el cambio de nombre en Git y regenera el autoload con `composer dump-autoload --optimize --no-interaction`.

Para consultar errores locales, revisa `storage/logs/laravel.log`. En la configuración Docker, los registros de la aplicación se envían a la salida del contenedor.

## Licencia

Los metadatos de `composer.json` declaran la licencia MIT. Las dependencias mantienen sus respectivas licencias.
