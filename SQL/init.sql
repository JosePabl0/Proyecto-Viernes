USE inksticker_db;

-- ==========================================================
-- 1. ASEGURAR COLUMNA ROL EN USUARIOS (PARA SPRING SECURITY)
-- ==========================================================
SET @existe_col_rol := (
    SELECT COUNT(*)
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'usuarios'
      AND COLUMN_NAME = 'rol'
);

SET @sql_add_rol := IF(
    @existe_col_rol = 0,
    'ALTER TABLE usuarios ADD COLUMN rol VARCHAR(30) NOT NULL DEFAULT ''USER'' AFTER contrasena;',
    'SELECT 1;'
);

PREPARE stmt_rol FROM @sql_add_rol;
EXECUTE stmt_rol;
DEALLOCATE PREPARE stmt_rol;

-- ==========================================================
-- 2. ROLES INICIALES
-- ==========================================================
INSERT IGNORE INTO roles (nombre) VALUES
    ('SuperAdmin'),
    ('Administrador de Empresa'),
    ('Cliente');

-- ==========================================================
-- 3. CREACION Y ACTIVACION DEL ADMINISTRADOR INICIAL
-- Correo: admin@gmail.com | Clave: 1234
-- ==========================================================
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

-- ==========================================================
-- 4. CONFIGURACION INICIAL DEL ESTUDIO (HU-19)
-- ==========================================================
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

-- ==========================================================
-- 5. BANNERS INICIALES (HU-20)
-- ==========================================================
INSERT IGNORE INTO banners (id, tipo, titulo, subtitulo, texto_boton, url_boton, imagen, orden, activo) VALUES
    (1, 'HERO', 'Tatuajes Temporales y Stickers Personalizados', 'Sube tu propio arte o explora nuestras colecciones exclusivas con acabado profesional.', 'Explorar Tienda', '/tienda', 'https://images.unsplash.com/photo-1565058379802-bbe93b2f703a?auto=format&fit=crop&w=1400&q=85', 1, TRUE),
    (2, 'PROMO', 'Diseños a tu Medida', 'Adjunta tu archivo en PNG, JPG, PDF o SVG y recibe cotización directa.', 'Subir Diseño', '/upload', 'https://images.unsplash.com/photo-1513364776144-60967b0f800f?auto=format&fit=crop&w=900&q=85', 2, TRUE);

-- ==========================================================
-- 6. CATEGORIAS INICIALES
-- ==========================================================
INSERT IGNORE INTO categorias (nombre, descripcion, imagen, activa) VALUES
    ('Stickers', 'Stickers resistentes con acabados mate o brillante', NULL, TRUE),
    ('Tatuajes Temporales', 'Tatuajes temporales de larga duración', NULL, TRUE);

-- ==========================================================
-- 7. PRODUCTOS INICIALES
-- ==========================================================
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