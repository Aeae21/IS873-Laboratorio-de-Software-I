package com.diegoamaya.sif.Modelo.Ventas;

// One product of a sale (DETALLE_VENTA table)
public class DetalleVenta {

    private Integer id;
    private Integer ventaId;
    private Integer productoId;
    private String sku;                 // SKU and name of the product, they come with a JOIN
    private String producto;
    private Integer cantidad;
    private Integer precioUnitario;     // the price when the product was added
    private Long subtotal;              // cantidad * precio unitario (CU-S03)

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }

    public Integer getVentaId() { return ventaId; }
    public void setVentaId(Integer ventaId) { this.ventaId = ventaId; }

    public Integer getProductoId() { return productoId; }
    public void setProductoId(Integer productoId) { this.productoId = productoId; }

    public String getSku() { return sku; }
    public void setSku(String sku) { this.sku = sku; }

    public String getProducto() { return producto; }
    public void setProducto(String producto) { this.producto = producto; }

    public Integer getCantidad() { return cantidad; }
    public void setCantidad(Integer cantidad) { this.cantidad = cantidad; }

    public Integer getPrecioUnitario() { return precioUnitario; }
    public void setPrecioUnitario(Integer precioUnitario) { this.precioUnitario = precioUnitario; }

    public Long getSubtotal() { return subtotal; }
    public void setSubtotal(Long subtotal) { this.subtotal = subtotal; }
}