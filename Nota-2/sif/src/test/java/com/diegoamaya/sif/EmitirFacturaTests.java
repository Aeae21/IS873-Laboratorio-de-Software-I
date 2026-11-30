package com.diegoamaya.sif;

import com.diegoamaya.sif.Modelo.Facturas.FacturaBD;
import com.diegoamaya.sif.Modelo.Productos.Producto;
import com.diegoamaya.sif.Modelo.Ventas.VentaBD;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import static org.junit.jupiter.api.Assertions.assertEquals;

// HU-10: issue the invoice. Acceptance criteria of the backlog: the stock is never negative
// and only one sale is invoiced when there is stock for one. It is the same test as the
// proof of concept (HU-00), now with the real program.
class EmitirFacturaTests extends PruebaBase {

    @Autowired
    private VentaBD ventas;

    @Autowired
    private FacturaBD facturas;

    @Test
    void dosVendedoresFacturanLaUltimaUnidadAlMismoTiempo() throws Exception {
        Producto p = crearProducto(1, 1000);                                   // only 1 unit
        int venta1 = ventas.crear(crearCliente("ACTIVO"), idUsuario("vendedor1"));
        int venta2 = ventas.crear(crearCliente("ACTIVO"), idUsuario("admin"));
        ventas.agregarProducto(venta1, p, 1);
        ventas.agregarProducto(venta2, p, 1);

        // Two threads are two sellers who click "Emitir factura" at the same time.
        // synchronizedList: the two threads can add to the list at the same time without problems.
        List<String> resultados = Collections.synchronizedList(new ArrayList<>());
        Thread vendedor1 = new Thread(() -> resultados.add(emitir(venta1)));
        Thread vendedor2 = new Thread(() -> resultados.add(emitir(venta2)));
        vendedor1.start();
        vendedor2.start();
        vendedor1.join();                                                        // wait for the two sellers
        vendedor2.join();

        assertEquals(1, resultados.stream().filter(r -> r.startsWith("FAC-")).count());     // only one invoice
        assertEquals(1, resultados.stream().filter(r -> r.startsWith("No hay existencias")).count()); // MSG-09
        assertEquals(0, existencias(p.getId()));                                              // never negative
    }

    // Returns the invoice number (FAC-000001), or the message MSG-09 if there is no stock
    private String emitir(int venta) {
        try {
            return facturas.emitir(venta, "Efectivo", null, idUsuario("admin"));
        } catch (IllegalStateException e) {
            return e.getMessage();
        }
    }
}