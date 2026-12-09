package com.inksticker.controller;

import com.inksticker.entity.ArchivoPedido;
import com.inksticker.entity.Banner;
import com.inksticker.entity.Categoria;
import com.inksticker.entity.ConfiguracionEstudio;
import com.inksticker.entity.DetallePedido;
import com.inksticker.entity.Pedido;
import com.inksticker.entity.Producto;
import com.inksticker.entity.Usuario;
import com.inksticker.repository.ArchivoPedidoRepository;
import com.inksticker.repository.BannerRepository;
import com.inksticker.repository.CategoriaRepository;
import com.inksticker.repository.ConfiguracionEstudioRepository;
import com.inksticker.repository.PedidoRepository;
import com.inksticker.repository.ProductoRepository;
import com.inksticker.repository.UsuarioRepository;
import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import jakarta.validation.Valid;
import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.Principal;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin")
public class AdminController {

    private final ProductoRepository productoRepository;
    private final CategoriaRepository categoriaRepository;
    private final ConfiguracionEstudioRepository configuracionEstudioRepository;
    private final BannerRepository bannerRepository;
    private final UsuarioRepository usuarioRepository;
    private final PedidoRepository pedidoRepository;
    private final ArchivoPedidoRepository archivoPedidoRepository;

    public AdminController(
            ProductoRepository productoRepository,
            CategoriaRepository categoriaRepository,
            ConfiguracionEstudioRepository configuracionEstudioRepository,
            BannerRepository bannerRepository,
            UsuarioRepository usuarioRepository,
            PedidoRepository pedidoRepository,
            ArchivoPedidoRepository archivoPedidoRepository) {
        this.productoRepository = productoRepository;
        this.categoriaRepository = categoriaRepository;
        this.configuracionEstudioRepository = configuracionEstudioRepository;
        this.bannerRepository = bannerRepository;
        this.usuarioRepository = usuarioRepository;
        this.pedidoRepository = pedidoRepository;
        this.archivoPedidoRepository = archivoPedidoRepository;
    }

    @GetMapping({"", "/"})
    public String panelPrincipal(Principal principal, Model model) {
        Usuario adminActual = obtenerAdminActual(principal);
        long totalProductos = productoRepository.count();
        long totalCategorias = categoriaRepository.count();
        long totalBanners = bannerRepository.count();
        long totalUsuarios = usuarioRepository.count();

        List<Producto> ultimosProductos = productoRepository.findAll().stream()
                .sorted(Comparator.comparing(Producto::getId, Comparator.nullsLast(Comparator.reverseOrder())))
                .limit(5)
                .toList();

        List<String> avisosSistema = new ArrayList<>();
        if (totalBanners == 0) {
            avisosSistema.add("No hay banners registrados todavía en la base de datos.");
        }
        avisosSistema.add("Catálogo actual: " + totalProductos + " productos y " + totalCategorias + " categorías.");
        avisosSistema.add("Usuarios registrados en el sistema: " + totalUsuarios + ".");

        model.addAttribute("adminActual", adminActual);
        model.addAttribute("totalUsuarios", totalUsuarios);
        model.addAttribute("totalProductos", totalProductos);
        model.addAttribute("totalCategorias", totalCategorias);
        model.addAttribute("totalBanners", totalBanners);
        model.addAttribute("ultimosProductos", ultimosProductos);
        model.addAttribute("avisosSistema", avisosSistema);
        model.addAttribute("configEstudio", obtenerConfiguracionActual());
        return "admin/panel";
    }

    @GetMapping("/usuarios")
    public String gestionarUsuarios(Principal principal, Model model) {
        model.addAttribute("adminActual", obtenerAdminActual(principal));
        model.addAttribute("usuarios", usuarioRepository.findAll());
        return "admin/usuarios";
    }

    @GetMapping("/productos")
    public String gestionarProductos(Principal principal, Model model) {
        model.addAttribute("adminActual", obtenerAdminActual(principal));
        model.addAttribute("productos", productoRepository.findAllByOrderByIdDesc());
        model.addAttribute("categorias", categoriaRepository.findAll());
        return "admin/productos";
    }

    @GetMapping("/pedidos")
    public String gestionarPedidos(Principal principal, Model model) {
        model.addAttribute("adminActual", obtenerAdminActual(principal));
        model.addAttribute("activeSection", "pedidos");
        model.addAttribute("pedidos", pedidoRepository.findAllByOrderByFechaCreacionDesc());
        return "admin/pedidos";
    }

    @GetMapping("/pedidos/{id}/recibo-pdf")
    public ResponseEntity<byte[]> descargarReciboPdf(
            @PathVariable Long id,
            RedirectAttributes redirectAttributes) {

        Pedido pedido = pedidoRepository.findById(id).orElse(null);
        if (pedido == null) {
            return ResponseEntity.notFound().build();
        }

        try {
            byte[] pdfBytes = generarPdfReciboPedido(pedido, obtenerConfiguracionActual());
            String nombreArchivo = "recibo-" + (pedido.getNumeroOrden() != null
                    ? pedido.getNumeroOrden().replaceAll("[^a-zA-Z0-9_-]", "_")
                    : "pedido-" + pedido.getId()) + ".pdf";

            return ResponseEntity.ok()
                    .contentType(MediaType.APPLICATION_PDF)
                    .contentLength(pdfBytes.length)
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + nombreArchivo + "\"")
                    .body(pdfBytes);
        } catch (DocumentException | IOException ex) {
            redirectAttributes.addFlashAttribute("errorMsg", "No se pudo generar el PDF del pedido.");
            return ResponseEntity.internalServerError().build();
        }
    }

    @PostMapping("/pedidos/{id}/estado")
    public String actualizarEstadoPedido(
            @PathVariable Long id,
            @RequestParam String estado,
            RedirectAttributes redirectAttributes) {

        Pedido pedido = pedidoRepository.findById(id).orElse(null);
        if (pedido == null) {
            redirectAttributes.addFlashAttribute("errorMsg", "El pedido indicado no existe.");
            return "redirect:/admin/pedidos";
        }

        if (estado == null || estado.isBlank()) {
            redirectAttributes.addFlashAttribute("errorMsg", "Debes seleccionar un estado válido.");
            return "redirect:/admin/pedidos";
        }

        pedido.setEstado(estado.trim());
        pedidoRepository.save(pedido);
        redirectAttributes.addFlashAttribute(
                "exitoMsg",
                "Estado del pedido " + pedido.getNumeroOrden() + " actualizado a \"" + pedido.getEstado() + "\".");
        return "redirect:/admin/pedidos";
    }

    @GetMapping("/pedidos/archivos/{archivoId}/descargar")
    public ResponseEntity<Resource> descargarArchivoPedido(@PathVariable Long archivoId) {
        ArchivoPedido archivo = archivoPedidoRepository.findById(archivoId).orElse(null);
        if (archivo == null || archivo.getRutaArchivo() == null) {
            return ResponseEntity.notFound().build();
        }

        try {
            Path ruta = Paths.get(archivo.getRutaArchivo()).normalize();
            if (!Files.exists(ruta) || !Files.isReadable(ruta)) {
                return ResponseEntity.notFound().build();
            }

            byte[] contenido = Files.readAllBytes(ruta);
            ByteArrayResource recurso = new ByteArrayResource(contenido);

            String nombreDescarga = (archivo.getNombreOriginal() != null && !archivo.getNombreOriginal().isBlank())
                    ? archivo.getNombreOriginal()
                    : archivo.getNombreGuardado();

            MediaType mediaType = MediaType.APPLICATION_OCTET_STREAM;
            if (archivo.getTipoContenido() != null && !archivo.getTipoContenido().isBlank()) {
                try {
                    mediaType = MediaType.parseMediaType(archivo.getTipoContenido());
                } catch (IllegalArgumentException ignored) {
                    mediaType = MediaType.APPLICATION_OCTET_STREAM;
                }
            }

            return ResponseEntity.ok()
                    .contentType(mediaType)
                    .contentLength(contenido.length)
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + nombreDescarga + "\"")
                    .body(recurso);
        } catch (IOException ex) {
            return ResponseEntity.internalServerError().build();
        }
    }

    @GetMapping("/roles")
    public String gestionarRoles(Principal principal, Model model) {
        model.addAttribute("adminActual", obtenerAdminActual(principal));
        model.addAttribute("usuarios", usuarioRepository.findAll());
        return "admin/roles";
    }

    @GetMapping("/roles/buscar")
    public String buscarUsuarioParaRoles(
            Principal principal,
            @RequestParam(name = "correo", required = false) String correo,
            Model model) {

        model.addAttribute("adminActual", obtenerAdminActual(principal));
        String correoExacto = (correo != null) ? correo.trim() : "";
        model.addAttribute("correoBuscado", correoExacto);

        if (correoExacto.isEmpty()) {
            model.addAttribute("mensajeError", "Debes ingresar un correo electrónico exacto.");
            return "admin/roles";
        }

        Usuario usuario = usuarioRepository.findByCorreoIgnoreCase(correoExacto).orElse(null);
        if (usuario == null) {
            model.addAttribute("mensajeError", "No existe ningún usuario con el correo exacto: " + correoExacto);
            return "admin/roles";
        }

        model.addAttribute("usuarioEncontrado", usuario);
        model.addAttribute("permisosActivos", new ArrayList<String>());
        return "admin/roles";
    }

    @PostMapping("/roles/guardar")
    public String guardarRolYPermisos(
            Principal principal,
            @RequestParam Long usuarioId,
            @RequestParam String correo,
            @RequestParam String rol,
            @RequestParam(name = "permisos", required = false) List<String> permisos,
            RedirectAttributes redirectAttributes) {

        Usuario usuario = usuarioRepository.findById(usuarioId).orElse(null);
        if (usuario == null) {
            redirectAttributes.addFlashAttribute("mensajeError", "El usuario seleccionado no existe.");
            return "redirect:/admin/roles";
        }

        String rolNormalizado = ("ADMIN".equalsIgnoreCase(rol) || "ADMINISTRADOR".equalsIgnoreCase(rol))
                ? "ADMIN"
                : "CLIENTE";

        usuario.setRol(rolNormalizado);
        usuarioRepository.save(usuario);

        List<String> permisosFinales = "ADMIN".equals(rolNormalizado) && permisos != null
                ? permisos
                : new ArrayList<>();

        redirectAttributes.addFlashAttribute("mensajeExito",
                "Rol actualizado a " + ("ADMIN".equals(rolNormalizado) ? "Administrador" : "Cliente")
                + " para " + usuario.getCorreo() + ".");
        redirectAttributes.addFlashAttribute("usuarioEncontrado", usuario);
        redirectAttributes.addFlashAttribute("correoBuscado", usuario.getCorreo());
        redirectAttributes.addFlashAttribute("permisosActivos", permisosFinales);
        return "redirect:/admin/roles/buscar?correo=" + usuario.getCorreo();
    }

    @PostMapping("/roles/eliminar")
    public String eliminarUsuarioDesdeRoles(
            Principal principal,
            @RequestParam Long usuarioId,
            @RequestParam(required = false) String correo,
            RedirectAttributes redirectAttributes) {

        Usuario adminActual = obtenerAdminActual(principal);
        if (adminActual != null && adminActual.getId().equals(usuarioId)) {
            redirectAttributes.addFlashAttribute("mensajeError", "No puedes eliminar tu propia cuenta de administrador activa.");
            return "redirect:/admin/roles";
        }

        if (usuarioRepository.existsById(usuarioId)) {
            usuarioRepository.deleteById(usuarioId);
            redirectAttributes.addFlashAttribute("mensajeExito",
                    "Usuario " + (correo != null && !correo.isBlank() ? correo : "#" + usuarioId) + " eliminado correctamente.");
        } else {
            redirectAttributes.addFlashAttribute("mensajeError", "El usuario no existe o ya fue eliminado.");
        }
        return "redirect:/admin/roles";
    }

    @GetMapping("/reportes")
    public String verReportes(Principal principal, Model model) {
        model.addAttribute("adminActual", obtenerAdminActual(principal));
        model.addAttribute("totalProductos", productoRepository.count());
        model.addAttribute("totalCategorias", categoriaRepository.count());
        model.addAttribute("totalBanners", bannerRepository.count());
        model.addAttribute("totalUsuarios", usuarioRepository.count());
        return "admin/reportes";
    }

    @GetMapping("/configuracion")
    public String configuracionAdmin(Principal principal, Model model) {
        Usuario adminActual = obtenerAdminActual(principal);
        model.addAttribute("adminActual", adminActual);
        model.addAttribute("configEstudio", obtenerConfiguracionActual());
        return "admin/configuracion";
    }

    @PostMapping("/configuracion/perfil")
    public String actualizarPerfilAdmin(
            Principal principal,
            @RequestParam String nombre,
            @RequestParam(required = false) String telefono,
            @RequestParam(required = false) String provincia,
            @RequestParam(required = false) String canton,
            @RequestParam(required = false) String distrito,
            @RequestParam(required = false) String direccion,
            RedirectAttributes redirectAttributes) {

        Usuario adminActual = obtenerAdminActual(principal);
        if (adminActual != null) {
            adminActual.setNombre(nombre.trim());
            adminActual.setTelefono(telefono != null ? telefono.trim() : "");
            adminActual.setProvincia(provincia != null ? provincia.trim() : "");
            adminActual.setCanton(canton != null ? canton.trim() : "");
            adminActual.setDistrito(distrito != null ? distrito.trim() : "");
            adminActual.setDireccion(direccion != null ? direccion.trim() : "");
            usuarioRepository.save(adminActual);
            redirectAttributes.addFlashAttribute("exitoMsg", "Datos personales del administrador actualizados.");
        }
        return "redirect:/admin/configuracion";
    }

    @GetMapping("/catalogo")
    public String gestionarCatalogo(
            Principal principal,
            @RequestParam(name = "buscar", required = false) String buscar,
            @RequestParam(name = "categoriaId", required = false) Long categoriaId,
            @RequestParam(name = "editarProductoId", required = false) Long editarProductoId,
            @RequestParam(name = "editarCategoriaId", required = false) Long editarCategoriaId,
            Model model) {

        List<Producto> productos;
        if (buscar != null && !buscar.isBlank()) {
            productos = productoRepository.findByNombreContainingIgnoreCaseOrderByIdDesc(buscar.trim());
        } else if (categoriaId != null) {
            productos = productoRepository.findByCategoriaIdOrderByIdDesc(categoriaId);
        } else {
            productos = productoRepository.findAllByOrderByIdDesc();
        }

        Producto productoForm = new Producto();
        if (editarProductoId != null) {
            productoForm = productoRepository.findById(editarProductoId).orElse(new Producto());
        }

        Categoria categoriaForm = new Categoria();
        if (editarCategoriaId != null) {
            categoriaForm = categoriaRepository.findById(editarCategoriaId).orElse(new Categoria());
        }

        model.addAttribute("adminActual", obtenerAdminActual(principal));
        model.addAttribute("activeSection", "catalogo");
        model.addAttribute("productos", productos);
        model.addAttribute("categorias", categoriaRepository.findAll());
        model.addAttribute("productoForm", productoForm);
        model.addAttribute("categoriaForm", categoriaForm);
        model.addAttribute("buscarFiltro", buscar != null ? buscar : "");
        model.addAttribute("categoriaFiltroId", categoriaId);
        return "admin/catalogo";
    }

    @PostMapping("/productos/guardar")
    public String guardarProducto(
            @Valid @ModelAttribute("productoForm") Producto productoForm,
            BindingResult result,
            @RequestParam(name = "categoriaId", required = false) Long categoriaId,
            RedirectAttributes redirectAttributes) {

        if (categoriaId != null) {
            categoriaRepository.findById(categoriaId).ifPresent(productoForm::setCategoria);
        }

        if (productoForm.getCategoria() == null) {
            redirectAttributes.addFlashAttribute("errorMsg", "Debes seleccionar una categoria valida.");
            return "redirect:/admin/catalogo";
        }

        if (result.hasErrors()) {
            redirectAttributes.addFlashAttribute("errorMsg", "Revisa los campos obligatorios del producto.");
            return "redirect:/admin/catalogo";
        }

        productoRepository.save(productoForm);
        redirectAttributes.addFlashAttribute("exitoMsg", "Producto guardado correctamente.");
        return "redirect:/admin/catalogo";
    }

    @PostMapping("/productos/{id}/toggle")
    public String alternarEstadoProducto(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        productoRepository.findById(id).ifPresent(producto -> {
            producto.setActivo(!producto.isActivo());
            productoRepository.save(producto);
        });
        redirectAttributes.addFlashAttribute("exitoMsg", "Estado del producto actualizado.");
        return "redirect:/admin/catalogo";
    }

    @PostMapping("/productos/{id}/eliminar")
    public String eliminarProducto(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        if (productoRepository.existsById(id)) {
            productoRepository.deleteById(id);
            redirectAttributes.addFlashAttribute("exitoMsg", "Producto eliminado.");
        }
        return "redirect:/admin/catalogo";
    }

    @PostMapping("/categorias/guardar")
    public String guardarCategoria(
            @Valid @ModelAttribute("categoriaForm") Categoria categoriaForm,
            BindingResult result,
            RedirectAttributes redirectAttributes) {

        if (result.hasErrors()
                || categoriaForm.getNombre() == null || categoriaForm.getNombre().isBlank()
                || categoriaForm.getDescripcion() == null || categoriaForm.getDescripcion().isBlank()
                || categoriaForm.getImagen() == null || categoriaForm.getImagen().isBlank()) {
            redirectAttributes.addFlashAttribute(
                    "errorMsg",
                    "El nombre, la descripción y la imagen de la categoría son obligatorios.");
            return "redirect:/admin/catalogo";
        }

        categoriaForm.setNombre(categoriaForm.getNombre().trim());
        categoriaForm.setDescripcion(categoriaForm.getDescripcion().trim());
        categoriaForm.setImagen(categoriaForm.getImagen().trim());

        categoriaRepository.save(categoriaForm);
        redirectAttributes.addFlashAttribute("exitoMsg", "Categoria guardada correctamente.");
        return "redirect:/admin/catalogo";
    }

    @PostMapping("/categorias/{id}/toggle")
    public String alternarEstadoCategoria(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        categoriaRepository.findById(id).ifPresent(categoria -> {
            categoria.setActiva(!categoria.isActiva());
            categoriaRepository.save(categoria);
        });
        redirectAttributes.addFlashAttribute("exitoMsg", "Estado de la categoria actualizado.");
        return "redirect:/admin/catalogo";
    }

    @PostMapping("/categorias/{id}/eliminar")
    public String eliminarCategoria(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            categoriaRepository.deleteById(id);
            redirectAttributes.addFlashAttribute("exitoMsg", "Categoria eliminada.");
        } catch (Exception ex) {
            redirectAttributes.addFlashAttribute("errorMsg",
                    "No se puede eliminar la categoria porque tiene productos asociados. Puedes desactivarla.");
        }
        return "redirect:/admin/catalogo";
    }

    @GetMapping("/estudio")
    public String editarConfiguracionEstudio(Principal principal, Model model) {
        model.addAttribute("adminActual", obtenerAdminActual(principal));
        model.addAttribute("activeSection", "estudio");
        model.addAttribute("configEstudio", obtenerConfiguracionActual());
        return "admin/estudio";
    }

    @PostMapping("/estudio/guardar")
    public String guardarConfiguracionEstudio(
            @Valid @ModelAttribute("configEstudio") ConfiguracionEstudio configEstudio,
            BindingResult result,
            Model model,
            RedirectAttributes redirectAttributes) {

        if (result.hasErrors()) {
            model.addAttribute("activeSection", "estudio");
            model.addAttribute("errorMsg", "Verifica el nombre del estudio y el numero de WhatsApp.");
            return "admin/estudio";
        }

        configEstudio.setId(1L);
        configuracionEstudioRepository.save(configEstudio);
        redirectAttributes.addFlashAttribute("exitoMsg", "Configuracion del estudio guardada correctamente.");
        return "redirect:/admin/estudio";
    }

    @GetMapping("/banners")
    public String gestionarBanners(
            Principal principal,
            @RequestParam(name = "editarId", required = false) Long editarId,
            Model model) {

        Banner bannerForm = new Banner();
        if (editarId != null) {
            bannerForm = bannerRepository.findById(editarId).orElse(new Banner());
        }

        model.addAttribute("adminActual", obtenerAdminActual(principal));
        model.addAttribute("activeSection", "banners");
        model.addAttribute("banners", bannerRepository.findAllByOrderByOrdenAscIdAsc());
        model.addAttribute("bannerForm", bannerForm);
        return "admin/banners";
    }

    @PostMapping("/banners/guardar")
    public String guardarBanner(
            @Valid @ModelAttribute("bannerForm") Banner bannerForm,
            BindingResult result,
            RedirectAttributes redirectAttributes) {

        if (result.hasErrors()) {
            redirectAttributes.addFlashAttribute("errorMsg",
                    "El titulo y la imagen del banner son obligatorios.");
            return "redirect:/admin/banners";
        }

        bannerRepository.save(bannerForm);
        redirectAttributes.addFlashAttribute("exitoMsg", "Banner guardado correctamente.");
        return "redirect:/admin/banners";
    }

    @PostMapping("/banners/{id}/toggle")
    public String alternarEstadoBanner(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        bannerRepository.findById(id).ifPresent(banner -> {
            banner.setActivo(!banner.isActivo());
            bannerRepository.save(banner);
        });
        redirectAttributes.addFlashAttribute("exitoMsg", "Estado del banner actualizado.");
        return "redirect:/admin/banners";
    }

    @PostMapping("/banners/{id}/eliminar")
    public String eliminarBanner(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        if (bannerRepository.existsById(id)) {
            bannerRepository.deleteById(id);
            redirectAttributes.addFlashAttribute("exitoMsg", "Banner eliminado.");
        }
        return "redirect:/admin/banners";
    }

    private byte[] generarPdfReciboPedido(Pedido pedido, ConfiguracionEstudio config)
            throws DocumentException, IOException {

        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        Document document = new Document(PageSize.A4, 36, 36, 36, 36);
        PdfWriter.getInstance(document, baos);
        document.open();

        Font tituloFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 18, new Color(23, 23, 23));
        Font subtituloFont = FontFactory.getFont(FontFactory.HELVETICA, 10, new Color(100, 100, 100));
        Font seccionFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 12, new Color(30, 30, 30));
        Font normalFont = FontFactory.getFont(FontFactory.HELVETICA, 10, new Color(40, 40, 40));
        Font negritaFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10, new Color(25, 25, 25));
        Font headerTablaFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10, Color.WHITE);

        String nombreEstudio = (config != null && config.getNombreEstudio() != null && !config.getNombreEstudio().isBlank())
                ? config.getNombreEstudio()
                : "InkSticker Studio";

        Paragraph encabezado = new Paragraph(nombreEstudio + " — Comprobante de Pedido", tituloFont);
        encabezado.setSpacingAfter(4f);
        document.add(encabezado);

        String fechaTexto = (pedido.getFechaCreacion() != null)
                ? pedido.getFechaCreacion().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"))
                : "Sin fecha";
        String ordenTexto = (pedido.getNumeroOrden() != null && !pedido.getNumeroOrden().isBlank())
                ? pedido.getNumeroOrden()
                : (pedido.getCodigoOrden() != null ? pedido.getCodigoOrden() : "#" + pedido.getId());

        Paragraph sub = new Paragraph(
                "Orden: " + ordenTexto + " | Tipo: " + valorSeguro(pedido.getTipoPedido()) + " | Fecha: " + fechaTexto,
                subtituloFont);
        sub.setSpacingAfter(14f);
        document.add(sub);

        PdfPTable validacionTable = new PdfPTable(2);
        validacionTable.setWidthPercentage(100f);
        validacionTable.setSpacingAfter(14f);

        PdfPCell celdaValidacion = new PdfPCell();
        celdaValidacion.setColspan(2);
        celdaValidacion.setBackgroundColor(new Color(248, 244, 232));
        celdaValidacion.setPadding(10f);
        celdaValidacion.setBorderColor(new Color(201, 164, 76));

        Paragraph valTitulo = new Paragraph("VALIDACIÓN DE PAGO Y RESPALDO ADMINISTRATIVO", seccionFont);
        valTitulo.setSpacingAfter(4f);
        celdaValidacion.addElement(valTitulo);

        celdaValidacion.addElement(new Phrase(
                "Estado actual del pedido: " + valorSeguro(pedido.getEstado()) + "\n",
                negritaFont));
        celdaValidacion.addElement(new Phrase(
                "Método / Referencia de pago: " + valorSeguro(pedido.getMetodoPago()) + "\n",
                normalFont));
        celdaValidacion.addElement(new Phrase(
                "Observación: Documento de respaldo para que el administrador verifique los datos y el pago registrado del pedido.",
                subtituloFont));

        validacionTable.addCell(celdaValidacion);
        document.add(validacionTable);

        String correoCliente = (pedido.getClienteCorreo() != null && !pedido.getClienteCorreo().isBlank())
                ? pedido.getClienteCorreo()
                : (pedido.getUsuario() != null ? pedido.getUsuario().getCorreo() : null);

        String telefonoCliente = (pedido.getClienteTelefono() != null && !pedido.getClienteTelefono().isBlank())
                ? pedido.getClienteTelefono()
                : ((pedido.getTelefonoContacto() != null && !pedido.getTelefonoContacto().isBlank())
                        ? pedido.getTelefonoContacto()
                        : (pedido.getUsuario() != null ? pedido.getUsuario().getTelefono() : null));

        Paragraph secCliente = new Paragraph("Datos del Cliente y Entrega", seccionFont);
        secCliente.setSpacingAfter(6f);
        document.add(secCliente);

        PdfPTable clienteTable = new PdfPTable(2);
        clienteTable.setWidthPercentage(100f);
        clienteTable.setSpacingAfter(14f);
        agregarFilaClaveValor(clienteTable, "Cliente:", valorSeguro(pedido.getClienteNombre()), negritaFont, normalFont);
        agregarFilaClaveValor(clienteTable, "Correo electrónico:", valorSeguro(correoCliente), negritaFont, normalFont);
        agregarFilaClaveValor(clienteTable, "Teléfono:", valorSeguro(telefonoCliente), negritaFont, normalFont);
        agregarFilaClaveValor(clienteTable, "Receptor:", valorSeguro(pedido.getNombreReceptor()), negritaFont, normalFont);
        agregarFilaClaveValor(clienteTable, "Dirección de entrega:", valorSeguro(pedido.getDireccionEntrega()), negritaFont, normalFont);
        if (pedido.getServicio() != null && !pedido.getServicio().isBlank()) {
            agregarFilaClaveValor(clienteTable, "Servicio:", pedido.getServicio().trim(), negritaFont, normalFont);
        }
        if (pedido.getTamano() != null && !pedido.getTamano().isBlank()) {
            agregarFilaClaveValor(clienteTable, "Tamaño:", pedido.getTamano().trim(), negritaFont, normalFont);
        }
        document.add(clienteTable);

        Paragraph secDetalle = new Paragraph("Detalle del Pedido", seccionFont);
        secDetalle.setSpacingAfter(6f);
        document.add(secDetalle);

        if (pedido.getDetalles() != null && !pedido.getDetalles().isEmpty()) {
            PdfPTable itemsTable = new PdfPTable(new float[]{4f, 1.2f, 2f, 2.2f});
            itemsTable.setWidthPercentage(100f);
            itemsTable.setSpacingAfter(12f);

            String[] headers = {"Producto / Concepto", "Cant.", "Precio Unit.", "Subtotal"};
            for (String h : headers) {
                PdfPCell hc = new PdfPCell(new Phrase(h, headerTablaFont));
                hc.setBackgroundColor(new Color(30, 35, 48));
                hc.setPadding(8f);
                hc.setHorizontalAlignment("Producto / Concepto".equals(h) ? Element.ALIGN_LEFT : Element.ALIGN_RIGHT);
                itemsTable.addCell(hc);
            }

            for (DetallePedido d : pedido.getDetalles()) {
                PdfPCell cProd = new PdfPCell(new Phrase(valorSeguro(d.getNombreProducto()), normalFont));
                cProd.setPadding(7f);
                itemsTable.addCell(cProd);

                PdfPCell cCant = new PdfPCell(new Phrase(String.valueOf(d.getCantidad()), normalFont));
                cCant.setPadding(7f);
                cCant.setHorizontalAlignment(Element.ALIGN_RIGHT);
                itemsTable.addCell(cCant);

                BigDecimal precioUnit = d.getPrecioUnitario() != null ? d.getPrecioUnitario() : BigDecimal.ZERO;
                PdfPCell cPrecio = new PdfPCell(new Phrase("₡" + precioUnit, normalFont));
                cPrecio.setPadding(7f);
                cPrecio.setHorizontalAlignment(Element.ALIGN_RIGHT);
                itemsTable.addCell(cPrecio);

                BigDecimal subTotal = d.getSubtotal() != null
                        ? d.getSubtotal()
                        : precioUnit.multiply(BigDecimal.valueOf(d.getCantidad()));
                PdfPCell cSub = new PdfPCell(new Phrase("₡" + subTotal, normalFont));
                cSub.setPadding(7f);
                cSub.setHorizontalAlignment(Element.ALIGN_RIGHT);
                itemsTable.addCell(cSub);
            }

            document.add(itemsTable);
        }

        BigDecimal total = pedido.getTotal() != null ? pedido.getTotal() : BigDecimal.ZERO;
        Paragraph totalParrafo = new Paragraph("Total del pedido: ₡" + total, seccionFont);
        totalParrafo.setAlignment(Element.ALIGN_RIGHT);
        totalParrafo.setSpacingBefore(4f);
        totalParrafo.setSpacingAfter(14f);
        document.add(totalParrafo);

        if (pedido.getArchivos() != null && !pedido.getArchivos().isEmpty()) {
            Paragraph secArchivos = new Paragraph("Archivos Adjuntos del Pedido", seccionFont);
            secArchivos.setSpacingAfter(6f);
            document.add(secArchivos);

            for (ArchivoPedido arch : pedido.getArchivos()) {
                String nombreArch = (arch.getNombreOriginal() != null && !arch.getNombreOriginal().isBlank())
                        ? arch.getNombreOriginal()
                        : arch.getNombreGuardado();
                document.add(new Paragraph("• " + valorSeguro(nombreArch), normalFont));
            }
        }

        document.close();
        return baos.toByteArray();
    }

    private void agregarFilaClaveValor(
            PdfPTable tabla,
            String clave,
            String valor,
            Font claveFont,
            Font valorFont) {

        PdfPCell cClave = new PdfPCell(new Phrase(clave, claveFont));
        cClave.setBorder(PdfPCell.NO_BORDER);
        cClave.setPadding(4f);

        PdfPCell cValor = new PdfPCell(new Phrase(valor, valorFont));
        cValor.setBorder(PdfPCell.NO_BORDER);
        cValor.setPadding(4f);

        tabla.addCell(cClave);
        tabla.addCell(cValor);
    }

    private String valorSeguro(String val) {
        return (val != null && !val.isBlank()) ? val.trim() : "No especificado";
    }

    private Usuario obtenerAdminActual(Principal principal) {
        if (principal == null || principal.getName() == null) {
            return null;
        }
        return usuarioRepository.findByCorreoIgnoreCase(principal.getName()).orElse(null);
    }

    private ConfiguracionEstudio obtenerConfiguracionActual() {
        return configuracionEstudioRepository.findById(1L).orElseGet(() -> {
            ConfiguracionEstudio cfg = new ConfiguracionEstudio();
            cfg.setId(1L);
            cfg.setNombreEstudio("InkSticker Studio");
            cfg.setWhatsapp("50688888888");
            return cfg;
        });
    }
}