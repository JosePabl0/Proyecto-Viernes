package com.inksticker.controller;

import com.inksticker.entity.ArchivoPedido;
import com.inksticker.entity.Pedido;
import com.inksticker.entity.Usuario;
import com.inksticker.repository.PedidoRepository;
import com.inksticker.repository.UsuarioRepository;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.security.Principal;
import java.time.LocalDateTime;
import java.util.UUID;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class UploadController {

    private static final Path CARPETA_UPLOADS = Paths.get("uploads", "pedidos");

    private final PedidoRepository pedidoRepository;
    private final UsuarioRepository usuarioRepository;

    public UploadController(PedidoRepository pedidoRepository, UsuarioRepository usuarioRepository) {
        this.pedidoRepository = pedidoRepository;
        this.usuarioRepository = usuarioRepository;
    }

    @GetMapping("/upload")
    public String mostrarUpload(Principal principal, Model model, RedirectAttributes redirectAttributes) {
        Usuario usuario = buscarUsuarioAutenticado(principal);
        if (usuario == null) {
            redirectAttributes.addFlashAttribute("error", "Debes iniciar sesión para enviar una solicitud personalizada.");
            return "redirect:/login";
        }

        model.addAttribute("usuarioActual", usuario);
        return "home/upload";
    }

    @PostMapping("/upload")
    public String procesarSolicitudPersonalizada(
            @RequestParam(required = false) String nombre,
            @RequestParam(required = false) String telefono,
            @RequestParam(required = false) String correo,
            @RequestParam String servicio,
            @RequestParam(required = false) String otroServicio,
            @RequestParam(required = false) Integer cantidad,
            @RequestParam String tamano,
            @RequestParam(required = false) String tamanoPersonalizado,
            @RequestParam String descripcion,
            @RequestParam(name = "archivos", required = false) MultipartFile[] archivos,
            Principal principal,
            RedirectAttributes redirectAttributes) {

        Usuario usuario = buscarUsuarioAutenticado(principal);
        if (usuario == null) {
            redirectAttributes.addFlashAttribute("error", "Debes iniciar sesión para enviar una solicitud personalizada.");
            return "redirect:/login";
        }

        String servicioLimpio = servicio != null ? servicio.trim() : "";
        String otroServicioLimpio = otroServicio != null ? otroServicio.trim() : "";
        String tamanoLimpio = tamano != null ? tamano.trim() : "";
        String tamanoPersonalizadoLimpio = tamanoPersonalizado != null ? tamanoPersonalizado.trim() : "";
        String descripcionLimpia = descripcion != null ? descripcion.trim() : "";

        if (servicioLimpio.isBlank()) {
            redirectAttributes.addFlashAttribute("error", "Debes seleccionar un tipo de servicio.");
            return "redirect:/upload";
        }

        if ("Otro".equalsIgnoreCase(servicioLimpio) && otroServicioLimpio.isBlank()) {
            redirectAttributes.addFlashAttribute("error", "Debes especificar qué tipo de servicio deseas en 'Otro diseño'.");
            return "redirect:/upload";
        }

        if (tamanoLimpio.isBlank()) {
            redirectAttributes.addFlashAttribute("error", "Debes seleccionar un tamaño aproximado.");
            return "redirect:/upload";
        }

        if ("Personalizado".equalsIgnoreCase(tamanoLimpio) && tamanoPersonalizadoLimpio.isBlank()) {
            redirectAttributes.addFlashAttribute("error", "Debes indicar el tamaño deseado cuando seleccionas 'Personalizado'.");
            return "redirect:/upload";
        }

        if (descripcionLimpia.isBlank()) {
            redirectAttributes.addFlashAttribute("error", "Debes escribir la descripción de tu idea.");
            return "redirect:/upload";
        }

        String servicioFinal = "Otro".equalsIgnoreCase(servicioLimpio)
                ? "Otro: " + otroServicioLimpio
                : servicioLimpio;
        if (servicioFinal.length() > 80) {
            servicioFinal = servicioFinal.substring(0, 80);
        }

        String tamanoFinal = "Personalizado".equalsIgnoreCase(tamanoLimpio)
                ? "Personalizado (" + tamanoPersonalizadoLimpio + ")"
                : tamanoLimpio;
        if (tamanoFinal.length() > 50) {
            tamanoFinal = tamanoFinal.substring(0, 50);
        }

        String codigoOrden = "ORD-" + System.currentTimeMillis();
        String nombreFinal = valorOpcional(nombre, usuario.getNombre());
        String nombreCliente = nombreFinal != null ? nombreFinal : "Cliente";
        String telefonoFinal = valorOpcional(telefono, usuario.getTelefono());
        String telefonoSeguro = (telefonoFinal != null && !telefonoFinal.isBlank()) ? telefonoFinal : "N/A";
        String correoFinal = usuario.getCorreo() != null && !usuario.getCorreo().isBlank()
                ? usuario.getCorreo().trim()
                : valorOpcional(correo, principal.getName());

        Pedido pedido = new Pedido();
        pedido.setCodigoOrden(codigoOrden);
        pedido.setNumeroOrden(codigoOrden);
        pedido.setTipoPedido("PERSONALIZADO");
        pedido.setEstado("Pendiente");
        pedido.setFechaCreacion(LocalDateTime.now());
        pedido.setTotal(BigDecimal.ZERO);
        pedido.setUsuario(usuario);
        pedido.setClienteNombre(nombreCliente);
        pedido.setNombreReceptor(nombreCliente);
        pedido.setClienteTelefono(telefonoSeguro);
        pedido.setTelefonoContacto(telefonoSeguro);
        pedido.setClienteCorreo(correoFinal != null ? correoFinal : "");
        pedido.setDireccionEntrega(
                usuario.getDireccion() != null && !usuario.getDireccion().isBlank()
                        ? usuario.getDireccion().trim()
                        : "Solicitud personalizada / Por coordinar");
        pedido.setMetodoPago("Por coordinar");
        pedido.setServicio(servicioFinal);
        pedido.setTamano(tamanoFinal);

        String detalleCantidad = (cantidad != null && cantidad > 0) ? " | Cantidad aprox.: " + cantidad : "";
        pedido.setDescripcion(descripcionLimpia + detalleCantidad);

        if (archivos != null && archivos.length > 0) {
            try {
                Files.createDirectories(CARPETA_UPLOADS);
                for (MultipartFile archivo : archivos) {
                    if (archivo == null || archivo.isEmpty()) {
                        continue;
                    }
                    String original = archivo.getOriginalFilename() != null
                            ? archivo.getOriginalFilename()
                            : "archivo";
                    String limpio = original.replaceAll("[^a-zA-Z0-9._-]", "_");
                    String guardado = UUID.randomUUID() + "_" + limpio;
                    Path destino = CARPETA_UPLOADS.resolve(guardado).normalize();

                    Files.copy(archivo.getInputStream(), destino, StandardCopyOption.REPLACE_EXISTING);

                    ArchivoPedido adjunto = new ArchivoPedido();
                    adjunto.setNombreOriginal(original);
                    adjunto.setNombreGuardado(guardado);
                    adjunto.setRutaArchivo(destino.toString());
                    adjunto.setTipoContenido(archivo.getContentType());
                    pedido.agregarArchivo(adjunto);
                }
            } catch (IOException ex) {
                redirectAttributes.addFlashAttribute("error", "No se pudieron guardar los archivos adjuntos.");
                return "redirect:/upload";
            }
        }

        pedidoRepository.save(pedido);
        redirectAttributes.addFlashAttribute(
                "mensaje",
                "¡Solicitud enviada! Tu número de orden es " + pedido.getNumeroOrden() + ".");
        return "redirect:/upload";
    }

    private Usuario buscarUsuarioAutenticado(Principal principal) {
        if (principal == null || principal.getName() == null || principal.getName().isBlank()) {
            return null;
        }
        return usuarioRepository.findByCorreoIgnoreCase(principal.getName()).orElse(null);
    }

    private String valorOpcional(String enviado, String respaldoPerfil) {
        if (enviado != null && !enviado.isBlank()) {
            return enviado.trim();
        }
        if (respaldoPerfil != null && !respaldoPerfil.isBlank()) {
            return respaldoPerfil.trim();
        }
        return null;
    }
}