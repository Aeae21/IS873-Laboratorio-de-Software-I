package com.diegoamaya.sif;

import com.diegoamaya.sif.Modelo.Movimientos.Movimiento;
import com.diegoamaya.sif.Modelo.Movimientos.MovimientoBD;
import com.diegoamaya.sif.Modelo.Productos.Producto;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

// HU-07: inventory movements. Acceptance criteria of the backlog (Excel of Nota 1):
// a confirmed entry adds, EN PROCESO does not change the stock, and an exit bigger than the stock is not saved.
class MovimientosTests extends PruebaBase {

    @Autowired
    private MovimientoBD movimientos;

    @Test
    void soloLosMovimientosConfirmadosCambianLasExistencias() {
        Producto p = crearProducto(5, 1000);                                  // a new product with 5 units

        movimientos.registrar(movimiento(p, "ENTRADA", 10, "CONFIRMADO"));    // confirmed entry: 5 + 10
        assertEquals(15, existencias(p.getId()));

        movimientos.registrar(movimiento(p, "ENTRADA", 3, "EN PROCESO"));     // EN PROCESO: no change
        assertEquals(15, existencias(p.getId()));

        IllegalStateException error = assertThrows(IllegalStateException.class,        // exit of 20: MSG-09
                () -> movimientos.registrar(movimiento(p, "SALIDA", 20, "CONFIRMADO")));
        assertEquals("No hay existencias suficientes de " + p.getProducto() + ". Disponibles: 15.", error.getMessage());
        assertEquals(15, existencias(p.getId()));                                        // nothing changed
    }

    // Makes a manual movement of the admin user
    private Movimiento movimiento(Producto p, String tipo, int cantidad, String estado) {
        Movimiento m = new Movimiento();
        m.setProductoId(p.getId());
        m.setTipo(tipo);
        m.setCantidad(cantidad);
        m.setMotivo("Ajuste por conteo");
        m.setEstado(estado);
        m.setUsuarioId(idUsuario("admin"));
        return m;
    }
}