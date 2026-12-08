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
    public String mostrarCarrito(Model model) {

        List<ItemCarrito> items = carritoService.obtenerItems();
        BigDecimal total = carritoService.calcularTotal();
        int cantidadProductos = carritoService.contarProductos();

        model.addAttribute("items", items);
        model.addAttribute("total", total);
        model.addAttribute("cantidadProductos", cantidadProductos);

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

        BigDecimal total = carritoService.calcularTotal();
        if (total == null) {
            total = BigDecimal.ZERO;
        }

        Pedido pedido = new Pedido();
        pedido.setNumeroOrden("ORD-" + System.currentTimeMillis());
        pedido.setTipoPedido("TIENDA");
        pedido.setEstado("Pendiente");
        pedido.setFechaCreacion(LocalDateTime.now());
        pedido.setTotal(total);

        String correoUsuario = (principal != null) ? principal.getName() : null;
        Optional<Usuario> usuarioOpt = (correoUsuario != null)
                ? usuarioRepository.findByCorreoIgnoreCase(correoUsuario)
                : Optional.empty();

        if (usuarioOpt.isPresent()) {
            Usuario u = usuarioOpt.get();
            pedido.setUsuario(u);
            pedido.setClienteNombre(u.getNombre() != null ? u.getNombre() : "Cliente InkSticker");
            pedido.setClienteCorreo(u.getCorreo() != null ? u.getCorreo() : correoUsuario);
            pedido.setClienteTelefono(u.getTelefono() != null ? u.getTelefono() : "");
        } else {
            pedido.setClienteNombre("Cliente Tienda");
            pedido.setClienteCorreo(correoUsuario != null ? correoUsuario : "cliente@inksticker.local");
            pedido.setClienteTelefono("");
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

        pedidoRepository.save(pedido);
        carritoService.vaciarCarrito();

        redirectAttributes.addFlashAttribute(
                "mensaje",
                "¡Pedido confirmado! Tu número de orden es " + pedido.getNumeroOrden() + ".");
        return "redirect:/carrito";
    }
}