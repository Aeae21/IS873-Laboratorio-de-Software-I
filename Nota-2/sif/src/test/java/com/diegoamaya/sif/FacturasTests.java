package com.diegoamaya.sif;

import com.diegoamaya.sif.Modelo.Facturas.FacturaBD;
import com.diegoamaya.sif.Modelo.Productos.Producto;
import com.diegoamaya.sif.Modelo.Ventas.VentaBD;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import static org.junit.jupiter.api.Assertions.assertEquals;

// HU-11: search invoices and purchase history. Acceptance criterion of the backlog:
// the search by customer gives all the invoices of the customer.
class FacturasTests extends PruebaBase {

    @Autowired
    private VentaBD ventas;

    @Autowired
    private FacturaBD facturas;

    @Test
    void buscarPorClienteDaElHistorialDeCompras() {
        int cliente = crearCliente("ACTIVO");
        Producto p = crearProducto(5, 1000);
        facturar(cliente, p);
        facturar(cliente, p);
        ventas.crear(cliente, idUsuario("vendedor1"));        // a sale PENDIENTE is not an invoice

        assertEquals(2, facturas.buscar("", documentoDe(cliente), null, null, "", 1).size());
    }

    // Issues an invoice of one product for this customer
    private void facturar(int clienteId, Producto p) {
        int venta = ventas.crear(clienteId, idUsuario("vendedor1"));
        ventas.agregarProducto(venta, p, 1);
        facturas.emitir(venta, "Transferencia", null, idUsuario("vendedor1"));
    }
}