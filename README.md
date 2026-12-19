# ParkDesk

ParkDesk es una aplicación para gestionar un estacionamiento: registra el ingreso y la salida de cada vehículo, calcula el importe a cobrar, imprime los comprobantes y ofrece reportes y gráficos de la actividad.

Se instala con Docker, por lo que no necesitas instalar Java, Node ni una base de datos.

## Características

- Registro de ingresos y salidas de motos, autos, camionetas, utilitarios y camiones.
- Cobro automático con tolerancia, redondeo por fracciones y tope diario, todo configurable.
- Panel con gráficos de ocupación, ganancia por día, ganancia por tipo de vehículo y horas pico.
- Reportes con filtros por fecha, tipo de vehículo y patente.
- Comprobantes de ingreso y de pago listos para imprimir.
- Tema claro y oscuro basado en la paleta Gruvbox.
- Ayuda integrada, disponible desde el botón con el signo de pregunta en la barra superior.

## Capturas de pantalla

![screenshot](https://blogger.googleusercontent.com/img/b/R29vZ2xl/AVvXsEhywCtlfJAlf7ZOXruwioNgaU6auj-4-dMV6nurFSluKBwD91-rJYXtagbAT5eIQv3nk8njVaWze_0WwFh9pJUybZQQ1dIV44HO8udQWofpn2FwxVlDCvtcNpnhxC8VUt5cxH72ETUYbPHG1YZXeIfoYst58_z0L9romwgZOIOo0DyaOJ3vYQHcq5dMs_k/s1920/1.png)

![screenshot](https://blogger.googleusercontent.com/img/b/R29vZ2xl/AVvXsEgvoiRNc8mJnVa4F9vmlOzvvEKFO4nRn1mnB58x_SIaHki3f_Z3ZrFh-9kahwsfC8xuMLWwUM2FfDix65E88eNR5PeBn3OIpu0q4VACJBTXiCGu2c4WP5gjickAgNYJUSZnqRQhFFzEarAZZBQ4UJqf923ezB0P4C_aMOcrN-t8F_NZLJyfwlhE5OougXU/s1920/2.png)

![screenshot](https://blogger.googleusercontent.com/img/b/R29vZ2xl/AVvXsEifd9cqdyquhLDXhIbk4D0qJe5kC96pmScjQ05Gvy5BmNJJQaXUb-GCcaBI5mdbGHcc1YMm3IoGctGX2KGTe5YPdlFs7WKR6EJKNjpiFEz1pI09Jt6ChiMb8Zzv6ITGzvsHuK0HCUhVSfyAqL7hS4sxxVvsI-KPHVvULA4etPnalvHB3v9YNHaYxzuveKA/s1920/3.png)

![screenshot](https://blogger.googleusercontent.com/img/b/R29vZ2xl/AVvXsEidrR7eKYKoekpnaD1z07k05f8_xMlVxApH6g9Gj1wwNjjXh0KPD3IyD1Od2rHfj9RVxLET3xpUungxZzAnpIKnYe5-oJDJKrnF0jlOgSoXpn3gvSBt066Bf9ObYK4fyt9pUaDEULJiaHeyHuHdLrL0ROYPIl1bx6HUlMccRVRPtruDnt2ogB46NYacqZM/s1298/4.png)

![screenshot](https://blogger.googleusercontent.com/img/b/R29vZ2xl/AVvXsEhz_i_MZTYAV4oTIdlBae9j736Ecii5yn_cGMWmII-rCnvs6iHyt7dccLWRFo5JeUBtAR418M3P4TO0tHlfYSYdqRgNH4agwtJNCZPzkOzCuQ4Bay6-zwO4g7yYP5T8ww1yZW73GIBllGtxNtGteJKMYky_DCbU5T2M8nWd74ZkHQ7_Vj5DZKR6mJD6weA/s2710/5.png)

![screenshot](https://blogger.googleusercontent.com/img/b/R29vZ2xl/AVvXsEgy42sAsDD06miZU-GIgQjvK_Unn7-gms3sHzihhpS8t2B0hH3kvqMC-vU61Rv7f7KVXyHb7MkFSPJo0MGzNvS1Ac4sz5oSxIgastkpMp9L0j0MoifgFEEzXoxCY63jlYC5jLZXU16LSpqRcxqLi8QcH91YLyIoNHxYU91c-azK-bvdIATy1KgcOlWL5lA/s1920/6.png)

![screenshot](https://blogger.googleusercontent.com/img/b/R29vZ2xl/AVvXsEhTA1tvZswe_NryYtOopSj_KTGaAbE_1Tdfj1rsk_c6rDVKHKfmupIHhtiJTxcgIoL2DWDTAYo2ywijjCyB5ONmTjNMyamBOO6O1QNz2-VVtg-U7YfErklbyUifHslEW7Vuq-pBodkWUPNNdt1EChiBAOQPRnGxTKUjsSEtYyOg4-NeLG_DLKKrsrVQuf8/s1920/7.png)

![screenshot](https://blogger.googleusercontent.com/img/b/R29vZ2xl/AVvXsEjlkvHvWyfYTlymPQ-7Pbtbs3F5FnnHmxc22cNUrYfGNxP2UzWxUPCWUkl-BQplrkKzqhl1VwC5l9VZaoRH4SNx9B39WYi5nJj0VkENTSf0hWAiVb9YZjeMp1pTqLjYbsWHCVsUoqsOCMbVyUVn8zz2AcIgS_IdtZpPnNHgFHBf7eeRFTcCeRoE0_LCKRM/s1920/8.png)

## Requisitos

Únicamente **Docker con Compose v2**:

- **Linux:** Docker Engine y el plugin de Compose.
- **macOS:** Docker Desktop.
- **Windows:** Docker Desktop con WSL 2. Consulta la sección [Notas para Windows](#notas-para-windows).

Para verificar la instalación:

```
docker --version
docker compose version
```

## Instalación

**1. Obtener el proyecto**

```
git clone https://github.com/IsmaelHeredia/parkdesk-springboot-angular.git
cd parkdesk-springboot-angular
```

**2. Crear la configuración**

Linux, macOS o WSL:

```
cp .env.example .env
sed -i "s|^JWT_SECRET=.*|JWT_SECRET=$(openssl rand -base64 48)|" .env
```

Windows (PowerShell):

```
Copy-Item .env.example .env
$bytes = New-Object byte[] 48
[Security.Cryptography.RandomNumberGenerator]::Create().GetBytes($bytes)
(Get-Content .env) -replace '^JWT_SECRET=.*', "JWT_SECRET=$([Convert]::ToBase64String($bytes))" | Set-Content .env
```

Luego edita el archivo `.env` y establece tus propias claves en estas variables:

- `POSTGRES_PASSWORD`: contraseña de la base de datos.
- `ADMIN_PASSWORD`: contraseña inicial del administrador.

**3. Iniciar la aplicación**

```
docker compose --profile app up -d
```

El primer inicio puede demorar varios minutos, ya que se descargan imágenes y dependencias. Para seguir el progreso:

```
docker compose logs -f backend
```

**4. Abrir la aplicación**

```
http://localhost:4200
```

**5. Primer ingreso**

Ingresa con el usuario `admin` (o el definido en `ADMIN_USERNAME`) y la contraseña establecida en `ADMIN_PASSWORD`. Por seguridad, el sistema te pedirá elegir una contraseña nueva antes de continuar.

## Uso diario

```
docker compose --profile app up -d       # iniciar
docker compose --profile app down        # detener (los datos se conservan)
docker compose logs -f backend           # ver los registros del servidor
docker compose ps                        # consultar el estado de los servicios
```

Ten en cuenta que:

- Los datos se conservan al detener la aplicación, ya que se almacenan en un volumen de Docker.
- Para eliminar **todos** los datos, incluida la base de datos, ejecuta `docker compose --profile app down -v`. Esta acción no se puede deshacer.
- Para iniciar solo la base de datos: `docker compose up -d db`.

## Guía de uso

Esta guía también está disponible dentro de la aplicación, en el botón **Ayuda**.

**Registrar un ingreso.** En *Estacionamiento*, ingresa la patente, selecciona el tipo de vehículo y presiona *Registrar ingreso*. La fecha y la hora las asigna el sistema. Si la patente corresponde a otro país, marca *Patente extranjera u otro formato*.

**Cobrar una salida.** En la lista de vehículos, presiona *Cobrar* y confirma. El sistema muestra el total y te permite imprimir el comprobante.

**Anular un ingreso.** Si un ingreso se cargó por error, *Anular* lo deja sin efecto, sin generar cobro ni comprobante.

**Configurar tarifas.** En *Tarifas* defines la tolerancia, la fracción de cobro, el tope diario y el precio por hora de cada tipo de vehículo. Los valores iniciales son:

| Parámetro | Valor |
|---|---|
| Tolerancia | 10 minutos |
| Fracción de cobro | 30 minutos, siempre redondeando hacia arriba |
| Tope diario | 8 horas de tarifa por cada 24 horas |
| Moto, auto, camioneta, utilitario y camión | $1.500, $2.500, $3.000, $3.500 y $5.000 por hora |

**Datos del local.** En *Mi local* cargas el nombre, la dirección, el CUIT y el teléfono que se imprimen en los comprobantes. Los comprobantes no son facturas y así lo indican.

**Perfil.** En *Perfil* puedes modificar tu usuario, tu contraseña y tu foto.

### Cuenta bloqueada

Tras cinco intentos fallidos de ingreso, la cuenta se bloquea durante 15 minutos como medida de seguridad. Para liberarla de inmediato:

```
docker compose exec db psql -U parking_user -d parking -c "UPDATE app_user SET failed_attempts = 0, locked_until = NULL;"
```

## Datos de demostración

Para ver la aplicación con actividad realista, por ejemplo para obtener capturas de pantalla, puedes cargar datos de ejemplo: 45 días de movimientos con horas pico, distintos tipos de vehículos y algunos vehículos dentro del estacionamiento.

```
bash tools/demo.sh load            # carga 45 días de actividad
bash tools/demo.sh load 60 20      # 60 días y 20 vehículos dentro
bash tools/demo.sh status          # indica cuántos datos de ejemplo hay
bash tools/demo.sh clear           # elimina únicamente los datos de ejemplo
```

Los datos de demostración quedan identificados y `clear` solo elimina esos registros; la información que hayas cargado tú no se modifica. Los datos se generan a partir del momento en que ejecutas el comando, por lo que siempre resultan actuales. En Windows, ejecuta estos comandos desde WSL o Git Bash.

## Notas para Windows

1. Usa Docker Desktop con WSL 2.
2. Antes de clonar el repositorio, configura Git para evitar problemas con los saltos de línea en los scripts:
   ```
   git config --global core.autocrlf input
   ```
3. Te recomiendo clonar el proyecto dentro del sistema de archivos de WSL (por ejemplo, `\\wsl$\Ubuntu\home\usuario\`) y no en `C:\Users\...`, ya que el rendimiento es considerablemente mejor.
4. Si el firewall de Windows consulta por Docker, puedes denegar el acceso a redes: no es necesario.
5. Los comandos `docker compose` funcionan en PowerShell. Los scripts `.sh` requieren WSL o Git Bash.

## Documentación técnica

### Arquitectura

El servidor está desarrollado en **Java 21 con Spring Boot**, siguiendo **DDD y arquitectura hexagonal**, y se divide en contextos independientes:

| Contexto | Responsabilidad |
|---|---|
| `parking` | Ingresos, salidas y anulaciones |
| `tariff` | Reglas de tarifas y cálculo del cobro |
| `identity` | Usuario, inicio de sesión, perfil y avatar |
| `ticketing` | Numeración de comprobantes y datos del local |
| `reporting` | Consultas para reportes y panel |
| `shared` | Componentes comunes (dinero, eventos, errores) |

La interfaz está desarrollada en **Angular 20** con **Chart.js**. La persistencia usa **PostgreSQL 17**, con el esquema gestionado por Flyway. Para escritura se emplea JPA con Hibernate, y para las consultas de reportes, SQL directo.

```
sistema-estacionamiento-springboot-angular/
├── backend/        # Servidor (Spring Boot)
├── frontend/       # Interfaz (Angular)
├── e2e/            # Pruebas de extremo a extremo (Playwright)
├── tools/          # Datos de demostración
├── docs/           # Documentación y capturas
├── docker-compose.yml
└── .env.example
```

### Pruebas

Para ejecutar las pruebas del servidor y las de extremo a extremo en Windows, usa WSL 2.

| Alcance | Comando | Requisitos |
|---|---|---|
| Interfaz | `docker compose exec frontend npm test` | Docker |
| Servidor: unitarias, integración con PostgreSQL real, reglas de arquitectura y cobertura | `docker compose --profile app stop backend` y luego `cd backend && mvn clean verify` | Java 21, Maven y Docker |
| Extremo a extremo | `bash e2e/run.sh` | bash, Java 21, Maven, openssl y Docker |

Las pruebas de extremo a extremo se ejecutan contra la versión de producción, con una base de datos en memoria, por lo que no afectan tus datos reales. Ante un fallo, el reporte con capturas y trazas se visualiza con:

```
docker compose -f e2e/docker-compose.yml --profile report up report
```

y se abre en `http://127.0.0.1:9323`.

### Atajos con make (opcional)

En Linux, macOS o WSL se incluye un `Makefile` con atajos equivalentes (`make up`, `make down`, `make test-all`, entre otros). No es necesario para utilizar la aplicación.

### Seguridad

- Las contraseñas se almacenan con BCrypt. El acceso utiliza un token JWT con vencimiento a las 8 horas, que se invalida al cambiar la contraseña.
- Tras 5 intentos fallidos, la cuenta se bloquea durante 15 minutos, sin revelar si el usuario existe.
- La foto de perfil se valida por su contenido real (PNG, JPEG o WebP, hasta 512 KB). SVG se excluye deliberadamente.
