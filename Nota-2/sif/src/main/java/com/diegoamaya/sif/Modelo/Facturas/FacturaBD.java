package com.diegoamaya.sif.Modelo.Facturas;

import com.diegoamaya.sif.Modelo.Movimientos.Movimiento;
import com.diegoamaya.sif.Modelo.Movimientos.MovimientoBD;
import com.diegoamaya.sif.Modelo.Ventas.DetalleVenta;
import com.diegoamaya.sif.Modelo.Ventas.VentaBD;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

// Invoices (HU-10). The invoice is not another table: it is the same sale when it is issued
// (ER model of Nota 1), so this class works with the VENTA table.
@Repository
public class FacturaBD {

    private final JdbcTemplate bd;
    private final VentaBD ventas;
    private final MovimientoBD movimientos;

    public FacturaBD(JdbcTemplate bd, VentaBD ventas, MovimientoBD movimientos) {
        this.bd = bd;
        this.ventas = ventas;
        this.movimientos = movimientos;
    }

    // Step 10 of CU-08 (HU-10). Everything is saved together or nothing is saved (@Transactional):
    // 1. The sale changes to FACTURADA only if it is still PENDIENTE (two clicks do not issue it two times).
    // 2. Each product makes an automatic exit movement that checks and subtracts the stock (CU-S01, CU-S02).
    //    If another sale took the stock first, it throws MSG-09 and everything is undone (rollback).
    // 3. The invoice number is taken at the end, so a failed sale does not use a number.
    @Transactional
    public String emitir(int ventaId, String metodoPago, String observaciones, int usuarioId) {
        int filas = bd.update("UPDATE venta SET estado_venta = 'FACTURADA' WHERE id = ? AND estado_venta = 'PENDIENTE'",
                ventaId);
        if (filas == 0) {
            throw new IllegalStateException("La venta ya fue facturada y no se puede modificar.");     // MSG-14
        }
        for (DetalleVenta d : ventas.detalle(ventaId)) {
            Movimiento m = new Movimiento();
            m.setProductoId(d.getProductoId());
            m.setTipo("SALIDA");
            m.setCantidad(d.getCantidad());
            m.setMotivo("Venta");
            m.setEstado("CONFIRMADO");
            m.setOrigen("VENTA");
            m.setVentaId(ventaId);
            m.setUsuarioId(usuarioId);
            movimientos.registrar(m);
        }
        Long siguiente = bd.queryForObject("SELECT nextval('numero_factura')", Long.class);
        String numero = String.format("FAC-%06d", siguiente);
        bd.update("UPDATE venta SET numero_factura = ?, metodo_pago = ?, observaciones = ?, estado_factura = 'EMITIDA', "
                + "fecha_factura = CURRENT_TIMESTAMP WHERE id = ?", numero, metodoPago, observaciones, ventaId);
        return numero;
    }
}