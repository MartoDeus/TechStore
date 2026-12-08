# TechStore — Desarrollo Web Integrado

Aplicación académica Java web para inventario tecnológico, asignaciones, clientes, personal, proveedores, ventas, devoluciones y compras. Reutiliza la estructura original del proyecto Don Licor. Esta publicación es una importación independiente con historial nuevo; los créditos de origen se conservan al final de este archivo. La base de datos mantiene el nombre `don_licor_db`.

## Requisitos

- JDK 21 y Maven 3.9 o compatible.
- Payara Server 6 compatible con Jakarta EE 10; el despliegue anterior se realizó en 6.2025.11.
- MySQL 8.0 con soporte de CHECK y `utf8mb4_0900_ai_ci` (8.0.16 o posterior).
- NetBeans con soporte Maven/Jakarta EE, si se utiliza IDE.

La aplicación utiliza Jakarta Faces, PrimeFaces, Servlets/JSP, Jakarta REST y JDBC. Maven incorpora MySQL Connector/J 8.4.0 y Bootstrap 5.3.8.

## Obtener el proyecto

```bash
git clone https://github.com/MartoDeus/TechStore.git
cd TechStore
```

Todos los comandos siguientes parten de la raíz del proyecto. No se requieren rutas de una computadora específica.

## Preparar una base nueva

La aplicación no crea la base de datos ni aplica migraciones al iniciar. En una instancia de instalación vacía, con un usuario MySQL autorizado, ejecutar:

```bash
mysql -u USUARIO_MYSQL -p < BD/schema_mysql8.sql
mysql -u USUARIO_MYSQL -p don_licor_db < BD/migraciones/roles_usuarios.sql
mysql -u USUARIO_MYSQL -p don_licor_db < BD/migraciones/proveedores_fechas_auditoria.sql
mysql -u USUARIO_MYSQL -p don_licor_db < BD/migraciones/gestion_estados_clientes_usuarios.sql
mysql -u USUARIO_MYSQL -p don_licor_db < BD/migraciones/compras_registro.sql
mysql -u USUARIO_MYSQL -p don_licor_db < BD/migraciones/compras_historial_anulacion.sql
```

`schema_mysql8.sql` es el esquema base de 17 tablas; las migraciones anteriores incorporan los cambios posteriores utilizados por el código actual, incluidas las tablas de compras. Este orden se ejecutó correctamente en una instancia MySQL 8.0.46 aislada durante la preparación de la publicación: se crearon 19 tablas y 3 roles, sin modificar la base activa. Esta comprobación valida la instalación del esquema; no sustituye las pruebas funcionales de la aplicación.

No aplicar todas las migraciones indiscriminadamente. `proveedores_gestion.sql` corresponde a una estructura antigua: sus campos ya están en el esquema base. `compatibilidad_horarios_turnos.sql` también corresponde a una estructura anterior; el esquema base ya contiene esas columnas. Para actualizar una instalación existente, comparar primero sus columnas y las migraciones ya aplicadas. Estas migraciones no son todas idempotentes.

El esquema no carga cuentas, clientes ni productos reales. El catálogo de roles se carga con `roles_usuarios.sql`; los demás catálogos se gestionan desde la aplicación cuando exista una cuenta administradora.

## Configuración JDBC privada

Crear el archivo `.config/donlicor/database.properties` dentro del directorio personal del usuario que ejecuta Payara. En macOS/Linux equivale a `~/.config/donlicor/database.properties`; en Windows, al subdirectorio correspondiente dentro de `%USERPROFILE%`. El código obtiene ese directorio con `System.getProperty("user.home")`.

```properties
url=jdbc:mysql://localhost:3306/don_licor_db?useSSL=false&serverTimezone=UTC&allowPublicKeyRetrieval=true
user=USUARIO_MYSQL_LOCAL
password=CLAVE_MYSQL_LOCAL
```

Los valores anteriores son marcadores de posición. Sustituirlos localmente y no subir el archivo a Git. La URL mostrada está destinada a una instalación local. En macOS/Linux, restringir sus permisos:

```bash
chmod 600 ~/.config/donlicor/database.properties
```

Si Payara corre como servicio con otro usuario, crear la configuración en el directorio personal de ese usuario. Si falta el archivo, la aplicación informa que la conexión no está configurada.

## Compilar y desplegar

Comprobar que Maven usa JDK 21 con `mvn -version`. Después:

```bash
mvn -DskipTests package
asadmin start-domain domain1
asadmin deploy --contextroot TechStore target/TechStore.war
```

`asadmin` debe estar en el PATH o ejecutarse desde el directorio `bin` de Payara. Ajustar `domain1` si se usa otro dominio. Si la aplicación ya existe, utilizar `asadmin redeploy target/TechStore.war` en lugar de `deploy`.

Acceso local predeterminado: [http://localhost:8080/TechStore/](http://localhost:8080/TechStore/). El puerto puede variar según el dominio de Payara.

En NetBeans: abrir el proyecto Maven, seleccionar JDK 21, registrar Payara 6 y ejecutar el proyecto con el contexto `/TechStore`.

## Primera cuenta administradora

No se distribuye una contraseña predeterminada ni un acceso de emergencia. En una base nueva, el responsable de la instalación debe crear una cuenta local en `usuarios`, asociada al rol `Administrador`, antes del primer inicio de sesión.

La columna `clave` debe contener un hash generado mediante `seguridad.PasswordUtil.hash(...)`. Después de compilar, se puede generar localmente con JShell, sin escribir la contraseña como literal en el código:

```bash
jshell --class-path target/classes
```

```java
import seguridad.PasswordUtil;
String hash = PasswordUtil.hash(new java.util.Scanner(System.in).nextLine());
```

Introducir la contraseña local en la siguiente línea de entrada. Usar el hash resultante para crear la cuenta mediante el administrador local de MySQL, completando `nombre`, `email`, `clave`, `id_rol` y `estado='ACTIVO'`. No guardar esa contraseña ni el hash en el repositorio. La cuenta permitirá gestionar los siguientes usuarios desde la interfaz.

## API REST

La API de activos utiliza sesión HTTP de TechStore (`JSESSIONID`) y JSON. Base local: `http://localhost:8080/TechStore/api/activos`.

| Método | Ruta | Función |
|---|---|---|
| GET | `/api/activos` | Listar activos |
| GET | `/api/activos/{id}` | Consultar un activo |
| POST | `/api/activos` | Registrar un activo |
| PUT | `/api/activos/{id}` | Actualizar un activo |

El inicio de sesión se realiza desde la aplicación. Las solicitudes a la API deben incluir la cookie de esa sesión. Las operaciones POST y PUT escriben en la base configurada.

## Estructura publicada

- `src/`: código Java, vistas y recursos de la aplicación.
- `BD/schema_mysql8.sql`: esquema base sin datos privados.
- `BD/migraciones/`: migraciones SQL; aplicar solo las indicadas para cada instalación.
- `pom.xml`: configuración Maven y dependencias.
- `.gitignore`: exclusiones de datos privados, compilaciones y archivos temporales.

No se incluyen respaldos, credenciales, compilaciones ni documentación académica interna. Los recursos necesarios de la aplicación permanecen en `src/`.

## Créditos y procedencia

TechStore adapta el proyecto [Don_Licor](https://github.com/neydercaballero0315-alt/Don_Licor). Se reconoce la procedencia del código original y las contribuciones de su equipo. La adaptación y publicación de TechStore en esta cuenta corresponden a [MartoDeus](https://github.com/MartoDeus), quien confirmó su autoría y autorización de republicación.

Esta importación no incluye commits ni metadatos personales del historial anterior. No se ha añadido una licencia de terceros inexistente ni cambiado las licencias de las dependencias declaradas en Maven.
