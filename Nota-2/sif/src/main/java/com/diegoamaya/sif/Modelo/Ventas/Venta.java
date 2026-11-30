package com.diegoamaya.sif.Modelo.Ventas;

import java.time.LocalDateTime;

// Data of a sale (VENTA table). When the invoice is issued, the same sale is the invoice.
public class Venta {

    private Integer id;
    private String numeroFactura;           // FAC-000001, only when the invoice is issued
    private Integer clienteId;
    private Integer usuarioId;              // the seller who registered the sale
    private String metodoPago;              // Efectivo, Transferencia or Efectivo y Transferencia
    private String estadoVenta;             // PENDIENTE or FACTURADA
    private String estadoFactura;           // EMITIDA, AJUSTADA or ANULADA
    private Long total;
    private String observaciones;
    private LocalDateTime fechaRegistro;
    private LocalDateTime fechaFactura;

    // Data of the customer and the seller, they come with a JOIN
    private String tipoDocumento;
    private String numeroDocumento;
    private String nombreCliente;
    private String direccion;
    private String telefono;
    private String celular;
    private String correo;
    private String nombreVendedor;

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }

    public String getNumeroFactura() { return numeroFactura; }
    public void setNumeroFactura(String numeroFactura) { this.numeroFactura = numeroFactura; }

    public Integer getClienteId() { return clienteId; }
    public void setClienteId(Integer clienteId) { this.clienteId = clienteId; }

    public Integer getUsuarioId() { return usuarioId; }
    public void setUsuarioId(Integer usuarioId) { this.usuarioId = usuarioId; }

    public String getMetodoPago() { return metodoPago; }
    public void setMetodoPago(String metodoPago) { this.metodoPago = metodoPago; }

    public String getEstadoVenta() { return estadoVenta; }
    public void setEstadoVenta(String estadoVenta) { this.estadoVenta = estadoVenta; }

    public String getEstadoFactura() { return estadoFactura; }
    public void setEstadoFactura(String estadoFactura) { this.estadoFactura = estadoFactura; }

    public Long getTotal() { return total; }
    public void setTotal(Long total) { this.total = total; }

    public String getObservaciones() { return observaciones; }
    public void setObservaciones(String observaciones) { this.observaciones = observaciones; }

    public LocalDateTime getFechaRegistro() { return fechaRegistro; }
    public void setFechaRegistro(LocalDateTime fechaRegistro) { this.fechaRegistro = fechaRegistro; }

    public LocalDateTime getFechaFactura() { return fechaFactura; }
    public void setFechaFactura(LocalDateTime fechaFactura) { this.fechaFactura = fechaFactura; }

    public String getTipoDocumento() { return tipoDocumento; }
    public void setTipoDocumento(String tipoDocumento) { this.tipoDocumento = tipoDocumento; }

    public String getNumeroDocumento() { return numeroDocumento; }
    public void setNumeroDocumento(String numeroDocumento) { this.numeroDocumento = numeroDocumento; }

    public String getNombreCliente() { return nombreCliente; }
    public void setNombreCliente(String nombreCliente) { this.nombreCliente = nombreCliente; }

    public String getDireccion() { return direccion; }
    public void setDireccion(String direccion) { this.direccion = direccion; }

    public String getTelefono() { return telefono; }
    public void setTelefono(String telefono) { this.telefono = telefono; }

    public String getCelular() { return celular; }
    public void setCelular(String celular) { this.celular = celular; }

    public String getCorreo() { return correo; }
    public void setCorreo(String correo) { this.correo = correo; }

    public String getNombreVendedor() { return nombreVendedor; }
    public void setNombreVendedor(String nombreVendedor) { this.nombreVendedor = nombreVendedor; }
}