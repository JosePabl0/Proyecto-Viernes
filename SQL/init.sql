-- ============================================================================
-- INKSTICKER - INIT.SQL DEFINITIVO (Paso 0 + Esquema + Datos Iniciales)
-- ============================================================================

-- PASO 0: Crear la base de datos si no existe y seleccionarla
CREATE DATABASE IF NOT EXISTS inksticker_db
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE inksticker_db;

SET NAMES utf8mb4;
SET CHARACTER SET utf8mb4;

-- ----------------------------------------------------------------------------
--  administrador
-- ----------------------------------------------------------------------------
UPDATE usuarios
SET verificado = 1
WHERE correo = 'admin@gmail.com';
SELECT id, nombre, correo, rol, verificado FROM usuarios;

-- ----------------------------------------------------------------------------
-- 1. USUARIOS
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS usuarios (
    id BIGINT NOT NULL AUTO_INCREMENT,
    nombre VARCHAR(100) NOT NULL,
    correo VARCHAR(150) NOT NULL,
    contrasena VARCHAR(255) NOT NULL,
    telefono VARCHAR(30) NULL,
    provincia VARCHAR(60) NULL,
    canton VARCHAR(80) NULL,
    distrito VARCHAR(80) NULL,
    direccion VARCHAR(500) NULL,
    rol VARCHAR(30) NOT NULL DEFAULT 'CLIENTE',
    PRIMARY KEY (id),
    CONSTRAINT uk_usuario_correo UNIQUE (correo)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ----------------------------------------------------------------------------
-- 2. CATEGORIAS
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS categorias (
    id BIGINT NOT NULL AUTO_INCREMENT,
    nombre VARCHAR(100) NOT NULL,
    descripcion VARCHAR(500) NOT NULL,
    imagen VARCHAR(500) NOT NULL,
    activa BOOLEAN NOT NULL DEFAULT TRUE,
    PRIMARY KEY (id),
    CONSTRAINT uk_categoria_nombre UNIQUE (nombre)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ----------------------------------------------------------------------------
-- 3. PRODUCTOS
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS productos (
    id BIGINT NOT NULL AUTO_INCREMENT,
    nombre VARCHAR(150) NOT NULL,
    descripcion TEXT NULL,
    precio DECIMAL(10, 2) NOT NULL,
    imagen VARCHAR(500) NULL,
    material VARCHAR(100) NULL,
    medidas VARCHAR(100) NULL,
    etiqueta VARCHAR(100) NULL,
    activo BOOLEAN NOT NULL DEFAULT TRUE,
    categoria_id BIGINT NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_producto_nombre UNIQUE (nombre),
    CONSTRAINT fk_producto_categoria
        FOREIGN KEY (categoria_id) REFERENCES categorias (id)
        ON UPDATE CASCADE
        ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ----------------------------------------------------------------------------
-- 4. PEDIDOS (incluye metodo_pago base listo para adaptar luego)
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS pedidos (
    id BIGINT NOT NULL AUTO_INCREMENT,
    codigo_orden VARCHAR(30) NOT NULL,
    numero_orden VARCHAR(30) NOT NULL,
    tipo_pedido VARCHAR(25) NOT NULL,
    estado VARCHAR(30) NOT NULL DEFAULT 'Pendiente',
    fecha_creacion DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    total DECIMAL(12, 2) NOT NULL DEFAULT 0.00,
    cliente_nombre VARCHAR(100) NOT NULL,
    nombre_receptor VARCHAR(120) NOT NULL,
    cliente_telefono VARCHAR(30) NULL,
    telefono_contacto VARCHAR(30) NOT NULL,
    cliente_correo VARCHAR(150) NOT NULL,
    direccion_entrega VARCHAR(500) NOT NULL DEFAULT 'Solicitud personalizada / Por coordinar',
    metodo_pago VARCHAR(60) NOT NULL DEFAULT 'Por coordinar',
    servicio VARCHAR(80) NULL,
    tamano VARCHAR(50) NULL,
    descripcion VARCHAR(1500) NULL,
    usuario_id BIGINT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_pedido_codigo_orden UNIQUE (codigo_orden),
    CONSTRAINT uk_pedido_numero_orden UNIQUE (numero_orden),
    CONSTRAINT fk_pedido_usuario
        FOREIGN KEY (usuario_id) REFERENCES usuarios (id)
        ON UPDATE CASCADE
        ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ----------------------------------------------------------------------------
-- 5. PEDIDO_DETALLES
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS pedido_detalles (
    id BIGINT NOT NULL AUTO_INCREMENT,
    pedido_id BIGINT NOT NULL,
    nombre_producto VARCHAR(150) NOT NULL,
    cantidad INT NOT NULL,
    precio_unitario DECIMAL(12, 2) NOT NULL,
    subtotal DECIMAL(12, 2) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_pedido_detalle_pedido
        FOREIGN KEY (pedido_id) REFERENCES pedidos (id)
        ON UPDATE CASCADE
        ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ----------------------------------------------------------------------------
-- 6. PEDIDO_ARCHIVOS
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS pedido_archivos (
    id BIGINT NOT NULL AUTO_INCREMENT,
    pedido_id BIGINT NOT NULL,
    nombre_original VARCHAR(255) NOT NULL,
    nombre_guardado VARCHAR(255) NOT NULL,
    ruta_archivo VARCHAR(500) NOT NULL,
    tipo_contenido VARCHAR(120) NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_pedido_archivo_pedido
        FOREIGN KEY (pedido_id) REFERENCES pedidos (id)
        ON UPDATE CASCADE
        ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ----------------------------------------------------------------------------
-- 7. CONFIGURACION_ESTUDIO
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS configuracion_estudio (
    id BIGINT NOT NULL,
    nombre_estudio VARCHAR(120) NOT NULL,
    whatsapp VARCHAR(30) NOT NULL,
    mensaje_whatsapp VARCHAR(300) NULL,
    correo_contacto VARCHAR(150) NULL,
    direccion_fisica VARCHAR(300) NULL,
    mapa_embed_url TEXT NULL,
    horario_atencion VARCHAR(255) NULL,
    instagram_url VARCHAR(255) NULL,
    facebook_url VARCHAR(255) NULL,
    tiktok_url VARCHAR(255) NULL,
    PRIMARY KEY (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ----------------------------------------------------------------------------
-- 8. BANNERS
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS banners (
    id BIGINT NOT NULL AUTO_INCREMENT,
    tipo VARCHAR(30) NOT NULL DEFAULT 'HERO',
    titulo VARCHAR(150) NOT NULL,
    subtitulo VARCHAR(300) NULL,
    texto_boton VARCHAR(60) NULL,
    url_boton VARCHAR(255) NULL,
    imagen VARCHAR(500) NOT NULL,
    orden INT NOT NULL DEFAULT 1,
    activo BOOLEAN NOT NULL DEFAULT TRUE,
    PRIMARY KEY (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ============================================================================
-- DATOS INICIALES IDEMPOTENTES
-- ============================================================================

INSERT IGNORE INTO usuarios (
    nombre, correo, contrasena, telefono, provincia, canton, distrito, direccion, rol
) VALUES (
    'Administrador',
    'admin@gmail.com',
    '$2a$10$XJWddy50MJTX/fMyY2n9TuoyZMpYvyfQrLsQuus.BHRxN.XqV2/f2',
    NULL,
    NULL,
    NULL,
    NULL,
    NULL,
    'ADMIN'
);

INSERT INTO configuracion_estudio (
    id, nombre_estudio, whatsapp, mensaje_whatsapp, correo_contacto,
    direccion_fisica, mapa_embed_url, horario_atencion,
    instagram_url, facebook_url, tiktok_url
) VALUES (
    1,
    'InkSticker Studio',
    '+50600000000',
    'Hola, quiero consultar sobre stickers, diseños o tatuajes.',
    'contacto@inksticker.local',
    'Costa Rica',
    NULL,
    'Lunes a Sábado: 9:00 a.m. - 6:00 p.m.',
    NULL,
    NULL,
    NULL
) AS nuevo
ON DUPLICATE KEY UPDATE
    nombre_estudio = nuevo.nombre_estudio;

INSERT IGNORE INTO categorias (nombre, descripcion, imagen, activa) VALUES
('Stickers Vinilo', 'Calcomanías troqueladas resistentes al agua y al sol para laptop, botella, casco o auto.', 'https://images.unsplash.com/photo-1572375992501-4b0892d50c69?auto=format&fit=crop&w=900&q=85', TRUE),
('Stickers Holográficos', 'Stickers con acabado iridiscente y brillo tornasol para destacar ilustraciones y marcas.', 'https://images.unsplash.com/photo-1618005182384-a83a8bd57fbe?auto=format&fit=crop&w=900&q=85', TRUE),
('Diseños y Tatuajes', 'Ilustraciones originales, flash sheets y propuestas gráficas listas para tatuar o imprimir.', 'https://images.unsplash.com/photo-1590246814883-5776466499a6?auto=format&fit=crop&w=900&q=85', TRUE),
('Stencil y Calcos', 'Papel hectográfico, plantillas y materiales para transferir líneas limpias y precisas.', 'https://images.unsplash.com/photo-1513364776144-60967b0f800f?auto=format&fit=crop&w=900&q=85', TRUE),
('Cuidado y Bálsamos', 'Bálsamos hidratantes y protectores formulados para el cuidado de la piel tatuada.', 'https://images.unsplash.com/photo-1608248543803-ba4f8c70ae0b?auto=format&fit=crop&w=900&q=85', TRUE),
('Máquinas y Bobinas', 'Equipos y herramientas para línea, sombra y relleno en el estudio.', 'https://images.unsplash.com/photo-1565058379802-bbe93b2f703a?auto=format&fit=crop&w=900&q=85', TRUE),
('Insumos de Estudio', 'Accesorios de trabajo, tintas, vasos y elementos esenciales del día a día.', 'https://images.unsplash.com/photo-1547891654-e66ed7ebb968?auto=format&fit=crop&w=900&q=85', TRUE),
('Kits y Packs', 'Paquetes combinados de stickers, flashes y cuidado al mejor precio.', 'https://images.unsplash.com/photo-1513519245088-0e12902e5a38?auto=format&fit=crop&w=900&q=85', TRUE);

-- Productos: Stickers Vinilo
INSERT IGNORE INTO productos (
    nombre, descripcion, precio, imagen, material, medidas, etiqueta, activo, categoria_id
)
SELECT
    'Sticker Vinilo Mate - Cyber Cat',
    'Calcomanía troquelada en vinilo de alta adherencia con laminado mate resistente a rayaduras, humedad y sol.',
    1500.00,
    'https://images.unsplash.com/photo-1572375992501-4b0892d50c69?auto=format&fit=crop&w=600&q=80',
    'Vinilo polimérico mate',
    '8 cm x 8 cm',
    'MÁS VENDIDO',
    TRUE,
    c.id
FROM categorias c
WHERE c.nombre = 'Stickers Vinilo';

INSERT IGNORE INTO productos (
    nombre, descripcion, precio, imagen, material, medidas, etiqueta, activo, categoria_id
)
SELECT
    'Sticker Vinilo Brillo - Neo Dagger',
    'Sticker de ilustración urbana con acabado brillante, ideal para termos, cuadernos o setups de escritorio.',
    1600.00,
    'https://images.unsplash.com/photo-1561214115-f2f134cc4912?auto=format&fit=crop&w=600&q=80',
    'Vinilo adhesivo brillo UV',
    '9 cm x 6 cm',
    'NUEVO',
    TRUE,
    c.id
FROM categorias c
WHERE c.nombre = 'Stickers Vinilo';

-- Productos: Stickers Holográficos
INSERT IGNORE INTO productos (
    nombre, descripcion, precio, imagen, material, medidas, etiqueta, activo, categoria_id
)
SELECT
    'Sticker Holográfico - Astral Skull',
    'Diseño con reflejos arcoíris según el ángulo de luz, fabricado con adhesivo permanente resistente al exterior.',
    2200.00,
    'https://images.unsplash.com/photo-1618005182384-a83a8bd57fbe?auto=format&fit=crop&w=600&q=80',
    'Vinilo holográfico laminado',
    '8.5 cm x 8.5 cm',
    'DESTACADO',
    TRUE,
    c.id
FROM categorias c
WHERE c.nombre = 'Stickers Holográficos';

-- Productos: Diseños y Tatuajes
INSERT IGNORE INTO productos (
    nombre, descripcion, precio, imagen, material, medidas, etiqueta, activo, categoria_id
)
SELECT
    'Flash Sheet - Neo Traditional Roses',
    'Lámina de diseños originales estilo neo-tradicional con alto contraste, lista para referencia o sesión en estudio.',
    8500.00,
    'https://images.unsplash.com/photo-1590246814883-5776466499a6?auto=format&fit=crop&w=600&q=80',
    'Papel algodón 250 g',
    '21 cm x 29.7 cm (A4)',
    'EDICIÓN LIMITADA',
    TRUE,
    c.id
FROM categorias c
WHERE c.nombre = 'Diseños y Tatuajes';

-- Productos: Stencil y Calcos
INSERT IGNORE INTO productos (
    nombre, descripcion, precio, imagen, material, medidas, etiqueta, activo, categoria_id
)
SELECT
    'Pack Hojas Stencil Térmicas (x25)',
    'Hojas de transferencia de 4 capas compatibles con impresora térmica de stencil o trazado manual limpio.',
    6500.00,
    'https://images.unsplash.com/photo-1513364776144-60967b0f800f?auto=format&fit=crop&w=600&q=80',
    'Papel hectográfico 4 capas',
    '21.6 cm x 27.9 cm (Carta)',
    'ESTUDIO',
    TRUE,
    c.id
FROM categorias c
WHERE c.nombre = 'Stencil y Calcos';

-- Productos: Cuidado y Bálsamos
INSERT IGNORE INTO productos (
    nombre, descripcion, precio, imagen, material, medidas, etiqueta, activo, categoria_id
)
SELECT
    'Bálsamo Hidratante para Tatuajes',
    'Fórmula enriquecida con manteca de karité y vitamina E para mantener la piel hidratada y proteger el color del tatuaje.',
    2500.00,
    'https://images.unsplash.com/photo-1608248597359-9d57a07004f2?auto=format&fit=crop&w=600&q=80',
    'Manteca de Karité y Vitamina E',
    '50 ml',
    'MÁS VENDIDO',
    TRUE,
    c.id
FROM categorias c
WHERE c.nombre = 'Cuidado y Bálsamos';

INSERT IGNORE INTO productos (
    nombre, descripcion, precio, imagen, material, medidas, etiqueta, activo, categoria_id
)
SELECT
    'Bálsamo Natural de Coco',
    'Bálsamo suave a base de aceite de coco natural para calmar la piel recién tatuada sin sensación pesada.',
    3000.00,
    'https://images.unsplash.com/photo-1526947425960-945c6e72858f?auto=format&fit=crop&w=600&q=80',
    'Aceite de Coco Orgánico',
    '100 g',
    'NATURAL',
    TRUE,
    c.id
FROM categorias c
WHERE c.nombre = 'Cuidado y Bálsamos';

-- Productos: Kits y Packs
INSERT IGNORE INTO productos (
    nombre, descripcion, precio, imagen, material, medidas, etiqueta, activo, categoria_id
)
SELECT
    'Pack Starter 10 Stickers + Bálsamo',
    'Combo ideal con 10 stickers surtidos (vinilo y holográfico) más un bálsamo hidratante de 50 ml.',
    9800.00,
    'https://images.unsplash.com/photo-1513519245088-0e12902e5a38?auto=format&fit=crop&w=600&q=80',
    'Vinilo + Bálsamo de Karité',
    'Pack 11 piezas',
    'COMBO',
    TRUE,
    c.id
FROM categorias c
WHERE c.nombre = 'Kits y Packs';