package com.diegoamaya.sif;

import com.diegoamaya.sif.Modelo.Productos.Producto;
import com.diegoamaya.sif.Modelo.Ventas.VentaBD;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import static org.junit.jupiter.api.Assertions.assertEquals;

// HU-09: register a sale. Acceptance criteria of the backlog: the sale stays PENDIENTE
// and the subtotals and the total are correct.
class VentasTests extends PruebaBase {

    @Autowired
    private VentaBD ventas;

    @Test
    void ventaConTresProductosCalculaBienSubtotalesYTotal() {
        Producto yunque = crearProducto(10, 350000);
        Producto patines = crearProducto(10, 1200000);
        Producto agujero = crearProducto(10, 90000);
        int venta = ventas.crear(crearCliente("ACTIVO"), idUsuario("vendedor1"));

        ventas.agregarProducto(venta, yunque, 2);       // 2 x   350.000 =   700.000
        ventas.agregarProducto(venta, patines, 1);      // 1 x 1.200.000 = 1.200.000
        ventas.agregarProducto(venta, agujero, 3);      // 3 x    90.000 =   270.000

        assertEquals(700000L, ventas.detalle(venta).get(0).getSubtotal());
        assertEquals(2170000L, ventas.buscarPorId(venta).getTotal());
        assertEquals("PENDIENTE", ventas.buscarPorId(venta).getEstadoVenta());
    }
}