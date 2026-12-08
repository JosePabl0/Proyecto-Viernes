package com.inksticker.entity;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "pedidos")
public class Pedido {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "codigo_orden", nullable = false, unique = true, length = 30)
    private String codigoOrden;

    @Column(nullable = false, unique = true, length = 30)
    private String numeroOrden;

    @Column(nullable = false, length = 25)
    private String tipoPedido;

    @Column(nullable = false, length = 30)
    private String estado = "Pendiente";

    @Column(nullable = false)
    private LocalDateTime fechaCreacion = LocalDateTime.now();

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal total = BigDecimal.ZERO;

    @Column(nullable = false, length = 100)
    private String clienteNombre;

    @Column(name = "nombre_receptor", nullable = false, length = 120)
    private String nombreReceptor;

    @Column(length = 30)
    private String clienteTelefono;

    @Column(name = "telefono_contacto", nullable = false, length = 30)
    private String telefonoContacto;

    @Column(nullable = false, length = 150)
    private String clienteCorreo;

    @Column(name = "direccion_entrega", nullable = false, length = 500)
    private String direccionEntrega = "Solicitud personalizada / Por coordinar";

    @Column(name = "metodo_pago", nullable = false, length = 60)
    private String metodoPago = "Por coordinar";

    @Column(length = 80)
    private String servicio;

    @Column(length = 50)
    private String tamano;

    @Column(length = 1500)
    private String descripcion;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "usuario_id")
    private Usuario usuario;

    @OneToMany(mappedBy = "pedido", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<DetallePedido> detalles = new ArrayList<>();

    @OneToMany(mappedBy = "pedido", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<ArchivoPedido> archivos = new ArrayList<>();

    public Pedido() {
    }

    @PrePersist
    protected void asegurarCodigos() {
        String base = (this.codigoOrden != null && !this.codigoOrden.isBlank())
                ? this.codigoOrden.trim()
                : ((this.numeroOrden != null && !this.numeroOrden.isBlank())
                        ? this.numeroOrden.trim()
                        : "ORD-" + System.currentTimeMillis());
        this.codigoOrden = base;
        if (this.numeroOrden == null || this.numeroOrden.isBlank()) {
            this.numeroOrden = base;
        }

        if (this.nombreReceptor == null || this.nombreReceptor.isBlank()) {
            if (this.clienteNombre != null && !this.clienteNombre.isBlank()) {
                this.nombreReceptor = this.clienteNombre.trim();
            } else if (this.usuario != null && this.usuario.getNombre() != null && !this.usuario.getNombre().isBlank()) {
                this.nombreReceptor = this.usuario.getNombre().trim();
            } else {
                this.nombreReceptor = "Cliente";
            }
        }

        if (this.telefonoContacto == null || this.telefonoContacto.isBlank()) {
            if (this.clienteTelefono != null && !this.clienteTelefono.isBlank()) {
                this.telefonoContacto = this.clienteTelefono.trim();
            } else if (this.usuario != null && this.usuario.getTelefono() != null && !this.usuario.getTelefono().isBlank()) {
                this.telefonoContacto = this.usuario.getTelefono().trim();
            } else {
                this.telefonoContacto = "N/A";
            }
        }

        if (this.direccionEntrega == null || this.direccionEntrega.isBlank()) {
            if (this.usuario != null && this.usuario.getDireccion() != null && !this.usuario.getDireccion().isBlank()) {
                this.direccionEntrega = this.usuario.getDireccion().trim();
            } else {
                this.direccionEntrega = "Solicitud personalizada / Por coordinar";
            }
        }

        if (this.metodoPago == null || this.metodoPago.isBlank()) {
            this.metodoPago = "Por coordinar";
        }
    }

    public void agregarDetalle(DetallePedido detalle) {
        detalle.setPedido(this);
        this.detalles.add(detalle);
    }

    public void agregarArchivo(ArchivoPedido archivo) {
        archivo.setPedido(this);
        this.archivos.add(archivo);
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getCodigoOrden() {
        return codigoOrden;
    }

    public void setCodigoOrden(String codigoOrden) {
        this.codigoOrden = codigoOrden;
    }

    public String getNumeroOrden() {
        return numeroOrden;
    }

    public void setNumeroOrden(String numeroOrden) {
        this.numeroOrden = numeroOrden;
    }

    public String getTipoPedido() {
        return tipoPedido;
    }

    public void setTipoPedido(String tipoPedido) {
        this.tipoPedido = tipoPedido;
    }

    public String getEstado() {
        return estado;
    }

    public void setEstado(String estado) {
        this.estado = estado;
    }

    public LocalDateTime getFechaCreacion() {
        return fechaCreacion;
    }

    public void setFechaCreacion(LocalDateTime fechaCreacion) {
        this.fechaCreacion = fechaCreacion;
    }

    public BigDecimal getTotal() {
        return total;
    }

    public void setTotal(BigDecimal total) {
        this.total = total;
    }

    public String getClienteNombre() {
        return clienteNombre;
    }

    public void setClienteNombre(String clienteNombre) {
        this.clienteNombre = clienteNombre;
    }

    public String getNombreReceptor() {
        return nombreReceptor;
    }

    public void setNombreReceptor(String nombreReceptor) {
        this.nombreReceptor = nombreReceptor;
    }

    public String getClienteTelefono() {
        return clienteTelefono;
    }

    public void setClienteTelefono(String clienteTelefono) {
        this.clienteTelefono = clienteTelefono;
    }

    public String getTelefonoContacto() {
        return telefonoContacto;
    }

    public void setTelefonoContacto(String telefonoContacto) {
        this.telefonoContacto = telefonoContacto;
    }

    public String getClienteCorreo() {
        return clienteCorreo;
    }

    public void setClienteCorreo(String clienteCorreo) {
        this.clienteCorreo = clienteCorreo;
    }

    public String getDireccionEntrega() {
        return direccionEntrega;
    }

    public void setDireccionEntrega(String direccionEntrega) {
        this.direccionEntrega = direccionEntrega;
    }

    public String getMetodoPago() {
        return metodoPago;
    }

    public void setMetodoPago(String metodoPago) {
        this.metodoPago = metodoPago;
    }

    public String getServicio() {
        return servicio;
    }

    public void setServicio(String servicio) {
        this.servicio = servicio;
    }

    public String getTamano() {
        return tamano;
    }

    public void setTamano(String tamano) {
        this.tamano = tamano;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public void setDescripcion(String descripcion) {
        this.descripcion = descripcion;
    }

    public Usuario getUsuario() {
        return usuario;
    }

    public void setUsuario(Usuario usuario) {
        this.usuario = usuario;
    }

    public List<DetallePedido> getDetalles() {
        return detalles;
    }

    public void setDetalles(List<DetallePedido> detalles) {
        this.detalles = detalles;
    }

    public List<ArchivoPedido> getArchivos() {
        return archivos;
    }

    public void setArchivos(List<ArchivoPedido> archivos) {
        this.archivos = archivos;
    }
}