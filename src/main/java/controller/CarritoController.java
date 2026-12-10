package com.inksticker.controller;

import com.inksticker.entity.DetallePedido;
import com.inksticker.entity.ItemCarrito;
import com.inksticker.entity.Pedido;
import com.inksticker.entity.Producto;
import com.inksticker.entity.Usuario;
import com.inksticker.repository.PedidoRepository;
import com.inksticker.repository.UsuarioRepository;
import com.inksticker.service.CarritoService;
import java.math.BigDecimal;
import java.security.Principal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/carrito")
public class CarritoController {

    private final CarritoService carritoService;
    private final PedidoRepository pedidoRepository;
    private final UsuarioRepository usuarioRepository;

    public CarritoController(
            CarritoService carritoService,
            PedidoRepository pedidoRepository,
            UsuarioRepository usuarioRepository) {
        this.carritoService = carritoService;
        this.pedidoRepository = pedidoRepository;
        this.usuarioRepository = usuarioRepository;
    }

    @GetMapping
    public String mostrarCarrito(Principal principal, Model model) {

        List<ItemCarrito> items = carritoService.obtenerItems();
        BigDecimal total = carritoService.calcularTotal();
        int cantidadProductos = carritoService.contarProductos();

        boolean usuarioLogueado = false;
        if (principal != null && principal.getName() != null && !principal.getName().isBlank()) {
            String nombreAuth = principal.getName().trim();
            if (!"anonymousUser".equalsIgnoreCase(nombreAuth) && !"anonymous".equalsIgnoreCase(nombreAuth)) {
                usuarioLogueado = usuarioRepository.findByCorreoIgnoreCase(nombreAuth).isPresent();
            }
        }

        model.addAttribute("items", items);
        model.addAttribute("total", total);
        model.addAttribute("cantidadProductos", cantidadProductos);
        model.addAttribute("usuarioLogueado", usuarioLogueado);

        return "cart/carrito";
    }

    @PostMapping("/agregar")
    public String agregarProducto(
            @RequestParam Long productoId,
            @RequestParam(defaultValue = "1") int cantidad,
            RedirectAttributes redirectAttributes) {

        try {
            carritoService.agregarProducto(productoId, cantidad);
            redirectAttributes.addFlashAttribute(
                    "mensaje", "¡Producto agregado al carrito correctamente!");
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
            return "redirect:/tienda";
        }

        return "redirect:/carrito";
    }

    @PostMapping("/actualizar")
    public String actualizarCantidad(
            @RequestParam Long productoId,
            @RequestParam int cantidad,
            RedirectAttributes redirectAttributes) {

        carritoService.actualizarCantidad(productoId, cantidad);

        redirectAttributes.addFlashAttribute(
                "mensaje", "Cantidad actualizada correctamente.");

        return "redirect:/carrito";
    }

    @PostMapping("/eliminar")
    public String eliminarProducto(
            @RequestParam Long productoId,
            RedirectAttributes redirectAttributes) {

        carritoService.eliminarProducto(productoId);

        redirectAttributes.addFlashAttribute(
                "mensaje", "Producto eliminado del carrito.");

        return "redirect:/carrito";
    }

    @PostMapping("/vaciar")
    public String vaciarCarrito(RedirectAttributes redirectAttributes) {

        carritoService.vaciarCarrito();

        redirectAttributes.addFlashAttribute(
                "mensaje", "El carrito se ha vaciado correctamente.");

        return "redirect:/carrito";
    }

    @PostMapping("/confirmar")
    public String confirmarPedido(
            Principal principal,
            RedirectAttributes redirectAttributes) {

        List<ItemCarrito> items = carritoService.obtenerItems();
        if (items == null || items.isEmpty()) {
            redirectAttributes.addFlashAttribute("error", "Tu carrito está vacío.");
            return "redirect:/carrito";
        }

        String correoUsuario = (principal != null) ? principal.getName() : null;
        if (correoUsuario == null || correoUsuario.isBlank()
                || "anonymousUser".equalsIgnoreCase(correoUsuario.trim())) {
            redirectAttributes.addFlashAttribute(
                    "error", "Debes iniciar sesión para confirmar tu compra.");
            return "redirect:/login";
        }

        Optional<Usuario> usuarioOpt = usuarioRepository.findByCorreoIgnoreCase(correoUsuario);
        if (usuarioOpt.isEmpty()) {
            redirectAttributes.addFlashAttribute(
                    "error", "No se encontró tu cuenta de usuario. Inicia sesión nuevamente.");
            return "redirect:/login";
        }

        return "redirect:/carrito/pago";
    }

    @GetMapping("/pago")
    public String mostrarPago(Principal principal, Model model) {

        if (principal == null) {
            return "redirect:/login";
        }

        if (carritoService.obtenerItems().isEmpty()) {
            return "redirect:/carrito";
        }

        model.addAttribute("total", carritoService.calcularTotal());
        model.addAttribute("items", carritoService.obtenerItems());

        return "cart/pago";
    }

    // Procesar el pago
    @PostMapping("/pago")
    public String procesarPago(
            @RequestParam String metodoPago,
            Principal principal,
            RedirectAttributes redirectAttributes) {

        if (principal == null) {
            return "redirect:/login";
        }

        if (carritoService.obtenerItems().isEmpty()) {
            return "redirect:/carrito";
        }

        Optional<Usuario> usuarioOpt
                = usuarioRepository.findByCorreoIgnoreCase(principal.getName());

        if (usuarioOpt.isEmpty()) {
            return "redirect:/login";
        }

        // Validar el metodo de pago
        String metodo;

        if ("TARJETA".equals(metodoPago)) {
            metodo = "Tarjeta";
        } else if ("SINPE".equals(metodoPago)) {
            metodo = "SINPE Movil";
        } else {
            redirectAttributes.addFlashAttribute(
                    "error", "Metodo de pago no valido.");

            return "redirect:/carrito/pago";
        }

        // Generar referencia de la transaccion
        String codigoTransaccion = "SIM-"
                + UUID.randomUUID().toString().substring(0, 12);

        // Registrar el pedido
        Pedido pedido = registrarPedidoPagado(
                usuarioOpt.get(),
                metodo,
                codigoTransaccion);

        redirectAttributes.addFlashAttribute(
                "mensaje",
                "¡Pago exitoso! Tu pedido "
                + pedido.getCodigoOrden()
                + " ha sido registrado correctamente.");

        return "redirect:/carrito";
    }

    /**
     * Método auxiliar listo para invocar desde el flujo/pasarela de pagos
     * cuando el pago del usuario haya sido confirmado como aprobado.
     */
    public Pedido registrarPedidoPagado(Usuario usuario, String metodoPago, String codigoTransaccion) {
        List<ItemCarrito> items = carritoService.obtenerItems();
        if (items == null || items.isEmpty()) {
            throw new IllegalStateException("No se puede registrar un pedido con el carrito vacío.");
        }
        if (usuario == null) {
            throw new IllegalStateException("No se puede registrar un pedido de tienda sin usuario autenticado.");
        }

        BigDecimal total = carritoService.calcularTotal();
        if (total == null) {
            total = BigDecimal.ZERO;
        }

        String codigo = "ORD-" + System.currentTimeMillis();

        Pedido pedido = new Pedido();
        pedido.setCodigoOrden(codigo);
        pedido.setNumeroOrden(codigo);
        pedido.setTipoPedido("TIENDA");
        pedido.setEstado("Pagado");
        pedido.setFechaCreacion(LocalDateTime.now());
        pedido.setTotal(total);
        pedido.setUsuario(usuario);
        pedido.setClienteNombre(usuario.getNombre() != null && !usuario.getNombre().isBlank()
                ? usuario.getNombre()
                : "Cliente InkSticker");
        pedido.setClienteCorreo(usuario.getCorreo());
        pedido.setClienteTelefono(usuario.getTelefono() != null ? usuario.getTelefono() : "");
        pedido.setNombreReceptor(pedido.getClienteNombre());
        pedido.setTelefonoContacto(pedido.getClienteTelefono());
        if (usuario.getDireccion() != null && !usuario.getDireccion().isBlank()) {
            pedido.setDireccionEntrega(usuario.getDireccion());
        }

        String metodoLimpio = (metodoPago != null && !metodoPago.isBlank())
                ? metodoPago.trim()
                : "Pasarela de pago";
        if (codigoTransaccion != null && !codigoTransaccion.isBlank()) {
            pedido.setMetodoPago(metodoLimpio + " (" + codigoTransaccion.trim() + ")");
        } else {
            pedido.setMetodoPago(metodoLimpio);
        }

        for (ItemCarrito item : items) {
            Producto prod = item.getProducto();
            int cant = item.getCantidad();
            BigDecimal precioUnit = (prod != null && prod.getPrecio() != null)
                    ? prod.getPrecio()
                    : BigDecimal.ZERO;
            BigDecimal subtotal = precioUnit.multiply(BigDecimal.valueOf(cant));
            String nombreProd = (prod != null && prod.getNombre() != null)
                    ? prod.getNombre()
                    : "Producto";

            DetallePedido detalle = new DetallePedido(nombreProd, cant, precioUnit, subtotal);
            pedido.agregarDetalle(detalle);
        }

        Pedido guardado = pedidoRepository.save(pedido);
        carritoService.vaciarCarrito();
        return guardado;
    }
}