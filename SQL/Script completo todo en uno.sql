DROP DATABASE IF EXISTS inksticker_db;

CREATE DATABASE inksticker_db
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

USE inksticker_db;

-- ==========================================================
-- 1. ADMINISTRADORES, ROLES Y BITACORA (HU-02, HU-04)
-- ==========================================================
CREATE TABLE administradores (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    nombre VARCHAR(100) NOT NULL,
    correo VARCHAR(150) NOT NULL UNIQUE,
    contrasena VARCHAR(255) NOT NULL,
    activo BOOLEAN NOT NULL DEFAULT TRUE
);

CREATE TABLE roles (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    nombre VARCHAR(100) NOT NULL UNIQUE
);

CREATE TABLE administrador_roles (
    administrador_id BIGINT NOT NULL,
    rol_id BIGINT NOT NULL,
    PRIMARY KEY (administrador_id, rol_id),
    CONSTRAINT fk_admin_roles_admin FOREIGN KEY (administrador_id) REFERENCES administradores(id) ON DELETE CASCADE,
    CONSTRAINT fk_admin_roles_rol FOREIGN KEY (rol_id) REFERENCES roles(id) ON DELETE CASCADE
);

CREATE TABLE bitacora (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    administrador_id BIGINT NOT NULL,
    fecha_hora DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    accion TEXT NOT NULL,
    CONSTRAINT fk_bitacora_admin FOREIGN KEY (administrador_id) REFERENCES administradores(id) ON DELETE CASCADE
);

-- ==========================================================
-- 2. CATALOGO: CATEGORIAS Y PRODUCTOS (HU-05..08, HU-16)
-- ==========================================================
CREATE TABLE categorias (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    nombre VARCHAR(100) NOT NULL UNIQUE,
    descripcion VARCHAR(500),
    imagen VARCHAR(255),
    activa BOOLEAN NOT NULL DEFAULT TRUE
);

CREATE TABLE productos (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    nombre VARCHAR(150) NOT NULL,
    descripcion TEXT,
    precio DECIMAL(10, 2) NOT NULL,
    imagen VARCHAR(255),
    material VARCHAR(100),
    medidas VARCHAR(100),
    etiqueta VARCHAR(100),
    durabilidad VARCHAR(100),
    activo BOOLEAN NOT NULL DEFAULT TRUE,
    categoria_id BIGINT NOT NULL,
    CONSTRAINT fk_producto_categoria FOREIGN KEY (categoria_id) REFERENCES categorias(id)
);

-- ==========================================================
-- 3. CLIENTES / CUENTAS DE LOGIN Y ARCHIVOS SUBIDOS (HU-01, HU-09, HU-18)
-- ==========================================================
CREATE TABLE usuarios (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    nombre VARCHAR(100) NOT NULL,
    correo VARCHAR(150) NOT NULL UNIQUE,
    contrasena VARCHAR(255) NOT NULL,
    rol VARCHAR(30) NOT NULL DEFAULT 'USER',
    telefono VARCHAR(30),
    provincia VARCHAR(60),
    canton VARCHAR(80),
    distrito VARCHAR(80),
    direccion VARCHAR(500)
);

CREATE TABLE archivos_subidos (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    nombre VARCHAR(255) NOT NULL,
    nombre_original VARCHAR(255),
    tipo_contenido VARCHAR(100),
    tamano_bytes BIGINT,
    path VARCHAR(500) NOT NULL,
    fecha_subida TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    usuario_id BIGINT,
    CONSTRAINT fk_archivo_usuario FOREIGN KEY (usuario_id) REFERENCES usuarios(id) ON DELETE SET NULL
);

-- ==========================================================
-- 4. CARRITOS Y PEDIDOS (HU-13, HU-14, HU-15, HU-17, HU-18)
-- ==========================================================
CREATE TABLE carritos (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    usuario_id BIGINT,
    CONSTRAINT fk_carrito_usuario FOREIGN KEY (usuario_id) REFERENCES usuarios(id) ON DELETE CASCADE
);

CREATE TABLE item_carritos (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    carrito_id BIGINT NOT NULL,
    producto_id BIGINT NOT NULL,
    cantidad INT NOT NULL DEFAULT 1,
    medidas VARCHAR(100),
    acabado VARCHAR(50),
    archivo_id BIGINT,
    CONSTRAINT fk_item_carrito_carrito FOREIGN KEY (carrito_id) REFERENCES carritos(id) ON DELETE CASCADE,
    CONSTRAINT fk_item_carrito_producto FOREIGN KEY (producto_id) REFERENCES productos(id),
    CONSTRAINT fk_item_carrito_archivo FOREIGN KEY (archivo_id) REFERENCES archivos_subidos(id) ON DELETE SET NULL
);

CREATE TABLE pedidos (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    codigo_orden VARCHAR(30) NOT NULL UNIQUE,
    usuario_id BIGINT NOT NULL,
    tipo_pedido VARCHAR(25) NOT NULL DEFAULT 'TIENDA',
    fecha_creacion TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    estado VARCHAR(50) NOT NULL DEFAULT 'Pendiente',
    nombre_receptor VARCHAR(120) NOT NULL,
    telefono_contacto VARCHAR(30) NOT NULL,
    provincia VARCHAR(60),
    canton VARCHAR(80),
    distrito VARCHAR(80),
    direccion_entrega VARCHAR(500) NOT NULL,
    metodo_pago VARCHAR(60) NOT NULL,
    costo_envio DECIMAL(10, 2) NOT NULL DEFAULT 0.00,
    total DECIMAL(10, 2) NOT NULL DEFAULT 0.00,
    servicio VARCHAR(80),
    tamano VARCHAR(50),
    descripcion VARCHAR(1500),
    notas VARCHAR(500),
    CONSTRAINT fk_pedido_usuario FOREIGN KEY (usuario_id) REFERENCES usuarios(id)
);

CREATE TABLE item_pedidos (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    pedido_id BIGINT NOT NULL,
    producto_id BIGINT NOT NULL,
    cantidad INT NOT NULL DEFAULT 1,
    precio_unitario DECIMAL(10, 2) NOT NULL,
    medidas VARCHAR(100),
    acabado VARCHAR(50),
    archivo_id BIGINT,
    CONSTRAINT fk_item_pedido_pedido FOREIGN KEY (pedido_id) REFERENCES pedidos(id) ON DELETE CASCADE,
    CONSTRAINT fk_item_pedido_producto FOREIGN KEY (producto_id) REFERENCES productos(id),
    CONSTRAINT fk_item_pedido_archivo FOREIGN KEY (archivo_id) REFERENCES archivos_subidos(id) ON DELETE SET NULL
);

-- ==========================================================
-- 5. CONFIGURACION DEL ESTUDIO Y BANNERS (HU-11, HU-12, HU-19, HU-20)
-- ==========================================================
CREATE TABLE configuracion_estudio (
    id BIGINT PRIMARY KEY,
    nombre_estudio VARCHAR(120) NOT NULL,
    whatsapp VARCHAR(30) NOT NULL,
    mensaje_whatsapp VARCHAR(300),
    correo_contacto VARCHAR(150),
    direccion_fisica VARCHAR(300),
    mapa_embed_url TEXT,
    horario_atencion VARCHAR(255),
    instagram_url VARCHAR(255),
    facebook_url VARCHAR(255),
    tiktok_url VARCHAR(255)
);

CREATE TABLE banners (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    tipo VARCHAR(30) NOT NULL DEFAULT 'HERO',
    titulo VARCHAR(150) NOT NULL,
    subtitulo VARCHAR(300),
    texto_boton VARCHAR(60),
    url_boton VARCHAR(255),
    imagen VARCHAR(255) NOT NULL,
    orden INT NOT NULL DEFAULT 1,
    activo BOOLEAN NOT NULL DEFAULT TRUE
);

-- ==========================================================
-- 6. DATOS SEMILLA INICIALES
-- ==========================================================
INSERT IGNORE INTO roles (nombre) VALUES
    ('SuperAdmin'),
    ('Administrador de Empresa'),
    ('Cliente');

-- Usuario administrador para login en Spring Security (ROLE_ADMIN):
-- Correo: admin@gmail.com | Clave: 1234
INSERT INTO usuarios (nombre, correo, contrasena, rol)
VALUES (
    'Administrador',
    'admin@gmail.com',
    '$2a$10$2uS5l/mDaavuKB4rARPFWuTO/hRdFmeZVtdQ/7lWsW5.FiRBV1EC2',
    'ADMIN'
)
ON DUPLICATE KEY UPDATE
    nombre = VALUES(nombre),
    contrasena = VALUES(contrasena),
    rol = 'ADMIN';

-- Registro en tabla administradores y asignacion de rol SuperAdmin
INSERT IGNORE INTO administradores (nombre, correo, contrasena, activo) VALUES
    ('Administrador', 'admin@gmail.com', '$2a$10$2uS5l/mDaavuKB4rARPFWuTO/hRdFmeZVtdQ/7lWsW5.FiRBV1EC2', TRUE);

UPDATE administradores
SET nombre = 'Administrador',
    contrasena = '$2a$10$2uS5l/mDaavuKB4rARPFWuTO/hRdFmeZVtdQ/7lWsW5.FiRBV1EC2',
    activo = TRUE
WHERE correo = 'admin@gmail.com';

INSERT IGNORE INTO administrador_roles (administrador_id, rol_id)
SELECT a.id, r.id
FROM administradores a
JOIN roles r ON r.nombre = 'SuperAdmin'
WHERE a.correo = 'admin@gmail.com';

INSERT IGNORE INTO configuracion_estudio (
    id,
    nombre_estudio,
    whatsapp,
    mensaje_whatsapp,
    correo_contacto,
    direccion_fisica,
    mapa_embed_url,
    horario_atencion,
    instagram_url,
    facebook_url,
    tiktok_url
) VALUES (
    1,
    'InkSticker Studio',
    '50688888888',
    'Hola InkSticker, me gustaría cotizar un diseño personalizado.',
    'contacto@inksticker.com',
    'San José, Costa Rica',
    'https://www.google.com/maps/embed?pb=!1m18!1m12!1m3!1d3930.0!2d-84.0907!3d9.9281!2m3!1f0!2f0!3f0!3m2!1i1024!2i768!4f13.1!3m3!1m2!1s0x0%3A0x0!2zOcKwNTUnNDEuMiJOIDg0wrAwNScyNi41Ilc!5e0!3m2!1ses!2scr!4v1700000000000',
    'Lunes a Viernes: 9:00 AM - 6:00 PM | Sábados: 10:00 AM - 3:00 PM',
    'https://www.instagram.com/',
    'https://www.facebook.com/',
    'https://www.tiktok.com/'
);

INSERT IGNORE INTO banners (id, tipo, titulo, subtitulo, texto_boton, url_boton, imagen, orden, activo) VALUES
    (1, 'HERO', 'Tatuajes Temporales y Stickers Personalizados', 'Sube tu propio arte o explora nuestras colecciones exclusivas con acabado profesional.', 'Explorar Tienda', '/tienda', 'https://images.unsplash.com/photo-1565058379802-bbe93b2f703a?auto=format&fit=crop&w=1400&q=85', 1, TRUE),
    (2, 'PROMO', 'Diseños a tu Medida', 'Adjunta tu archivo en PNG, JPG, PDF o SVG y recibe cotización directa.', 'Subir Diseño', '/upload', 'https://images.unsplash.com/photo-1513364776144-60967b0f800f?auto=format&fit=crop&w=900&q=85', 2, TRUE);

INSERT IGNORE INTO categorias (nombre, descripcion, imagen, activa) VALUES
    ('Stickers', 'Stickers resistentes con acabados mate o brillante', NULL, TRUE),
    ('Tatuajes Temporales', 'Tatuajes temporales de larga duración', NULL, TRUE);

INSERT IGNORE INTO productos (nombre, descripcion, precio, imagen, material, medidas, etiqueta, durabilidad, activo, categoria_id)
SELECT
    'Sticker Ejemplo',
    'Sticker troquelado de prueba',
    1500.00,
    NULL,
    'Vinilo adhesivo',
    '5x5 cm',
    'Nuevo',
    '2-3 años',
    TRUE,
    c.id
FROM categorias c
WHERE c.nombre = 'Stickers';