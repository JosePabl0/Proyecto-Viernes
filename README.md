# InkSticker

Aplicación web transaccional desarrollada con **Java** y **Spring Boot** para la gestión y comercialización de productos personalizados (tatuajes y stickers), con vistas dinámicas, control de acceso por roles, carrito de compras, internacionalización y persistencia en **MySQL**.

- **Sitio desplegado en Render:** https://proyecto-viernes-8i6k.onrender.com
- **Repositorio:** https://github.com/JosePabl0/Proyecto-Viernes.git

---

## Tecnologías y temas integrados

- **Backend y persistencia:** Java, Spring Boot, Maven, arquitectura MVC (controladores, servicios y repositorios), Hibernate/JPA y relaciones en MySQL (8+ tablas incluyendo tabla transaccional y scripts en `SQL/`).
- **Frontend e interfaz:** HTML5, CSS3, Thymeleaf y Bootstrap (integrado en el módulo de administración).
- **Funcionalidades del sistema:** autenticación y autorización por roles (administrador y cliente), carrito de compras e internacionalización (`Español` / `English`).
- **Despliegue y herramientas:** Apache NetBeans (`nbactions.xml`), Docker (`Dockerfile` con Maven) y despliegue en Render.

> Nota sobre el alcance del curso: no se utiliza Firebase Storage por indicación del docente, y la verificación de cuentas por correo / Spring Mail no está habilitada en el flujo actual. Si el equipo incluye consultas JPQL personalizadas, servicios web o patrones de diseño adicionales en el código, se pueden documentar aquí tal como queden implementados.

---

## Módulos principales

- **Sitio principal y catálogo:** presentación de marca, galería/catálogo de productos y diseños personalizados, proceso de agendado, preguntas frecuentes, ubicación con mapa y sección de contacto.
- **Carrito y flujo transaccional:** gestión de productos en el carrito y registro de transacciones en la base de datos.
- **Administración:** administración de registros/catálogo y vistas o acciones restringidas según el rol.
- **Seguridad e idioma:** acceso diferenciado por rol y cambio de idioma en la interfaz.

---

## Requisitos previos

- **JDK** compatible con la versión configurada en `pom.xml`.
- **Apache NetBeans** (o un IDE compatible con Maven).
- **MySQL Server** instalado y en ejecución (MySQL Workbench es opcional como cliente visual).
- *(Opcional)* **Docker**, si se desea probar la imagen a partir del `Dockerfile` incluido en el repositorio.

> Importante: MySQL Workbench por sí solo no reemplaza a MySQL Server; el servicio de base de datos debe estar activo antes de iniciar la aplicación.

---

## Configuración de base de datos (MySQL)

1. Iniciar **MySQL Server** y abrir tu conexión.
2. Revisar la carpeta `SQL/` y ejecutar el script de creación de la base de datos (`inksticker_bd`) junto con el script inicial (`init`) para poblar categorías, productos, usuarios/roles y datos base (o ejecutar el script unificado si aplica).
3. Abrir `src/main/resources/application.properties` y configurar los datos de conexión de tu entorno local:

spring.datasource.url=jdbc:mysql://localhost:3306/NOMBRE_BASE_DATOS
spring.datasource.username=USUARIO_MYSQL
spring.datasource.password=CONTRASENA_MYSQL

Cada integrante debe usar sus propias credenciales locales y **nunca** subir contraseñas reales, tokens o claves privadas al repositorio.

---

## Cómo obtener y ejecutar el proyecto

### 1. Acceso en línea (Render)

La aplicación ya se encuentra desplegada en:

https://proyecto-viernes-8i6k.onrender.com

*(Si el servicio estuvo inactivo, la primera carga puede tardar unos segundos mientras despierta; también se incluyen los pasos completos para obtener y correr el proyecto en local).*

### 2. Clonar o descargar el repositorio

Clonar desde terminal:

git clone https://github.com/JosePabl0/Proyecto-Viernes.git
cd Proyecto-Viernes

O descargar el archivo comprimido desde GitHub en **Code > Download ZIP** y extraerlo en tu equipo.

### 3. Ejecutar en Apache NetBeans

1. Abrir **Apache NetBeans**.
2. Ir a **File > Open Project** y seleccionar la carpeta del proyecto.
3. Esperar a que Maven resuelva y descargue las dependencias del `pom.xml`.
4. Ejecutar la clase principal de Spring Boot (`InkStickerApplication`).

### 4. Ejecutar desde terminal con Maven

mvn spring-boot:run

Una vez arrancada la aplicación, abrir en el navegador:

http://localhost:8080/

*(Si el puerto fue modificado en `application.properties`, utilizar el puerto configurado allí).*

---

## Credenciales y acceso por rol

- **Rol Administrador (cuenta de prueba):**
  - Correo: `admin@gmail.com`
  - Contraseña: `1234`
- **Rol Cliente:**
  - No se entrega una cuenta de cliente preasignada; los usuarios con rol cliente se crean mediante el registro estándar de la aplicación sin privilegios administrativos.

---

## Trabajo colaborativo en Git

- Trabajar en ramas propias y enviar cambios mediante **Pull Request** hacia `main` para revisión entre integrantes.

git switch -c nombre-de-tu-rama
git add .
git commit -m "Descripción breve del cambio"
git push -u origin nombre-de-tu-rama

- No subir la carpeta `target/` ni archivos con credenciales locales.
