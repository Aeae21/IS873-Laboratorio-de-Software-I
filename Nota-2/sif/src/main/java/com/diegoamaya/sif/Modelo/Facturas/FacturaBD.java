package com.diegoamaya.sif.Modelo.Facturas;

import com.diegoamaya.sif.Modelo.Movimientos.Movimiento;
import com.diegoamaya.sif.Modelo.Movimientos.MovimientoBD;
import com.diegoamaya.sif.Modelo.Ventas.DetalleVenta;
import com.diegoamaya.sif.Modelo.Ventas.Venta;
import com.diegoamaya.sif.Modelo.Ventas.VentaBD;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.springframework.jdbc.core.BeanPropertyRowMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

// Invoices (HU-10 and HU-11). The invoice is not another table: it is the same sale when it is issued
// (ER model of Nota 1), so this class works with the VENTA table.
@Repository
public class FacturaBD {

    private final JdbcTemplate bd;
    private final VentaBD ventas;
    private final MovimientoBD movimientos;

    // Sale + data of the customer + name of the seller
    private static final String CONSULTA = "SELECT v.*, c.tipo_documento, c.numero_documento, "
            + "c.nombre AS nombre_cliente, c.direccion, c.telefono, c.celular, c.correo, "
            + "u.nombre_completo AS nombre_vendedor "
            + "FROM venta v JOIN cliente c ON c.id = v.cliente_id JOIN usuario u ON u.id = v.usuario_id ";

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

    // HU-11 (RF-11): invoices by number, customer (document or name), dates and status.
    // Looking for a customer gives the purchase history of the customer. The newest invoices go first.
    public List<Venta> buscar(String numero, String cliente, LocalDate desde, LocalDate hasta, String estado,
            int pagina) {
        String sql = CONSULTA + "WHERE v.estado_venta = 'FACTURADA' ";
        List<Object> datos = new ArrayList<>();
        if (!numero.isBlank()) {
            sql += "AND LOWER(v.numero_factura) LIKE LOWER(?) ";
            datos.add("%" + numero.trim() + "%");
        }
        if (!cliente.isBlank()) {
            sql += "AND (c.numero_documento LIKE ? OR LOWER(c.nombre) LIKE LOWER(?)) ";
            datos.add("%" + cliente.trim() + "%");
            datos.add("%" + cliente.trim() + "%");
        }
        if (desde != null) {
            sql += "AND v.fecha_factura >= ? ";
            datos.add(desde.atStartOfDay());
        }
        if (hasta != null) {
            sql += "AND v.fecha_factura < ? ";
            datos.add(hasta.plusDays(1).atStartOfDay());          // the whole last day
        }
        if (!estado.isBlank()) {
            sql += "AND v.estado_factura = ? ";
            datos.add(estado);
        }
        sql += "ORDER BY v.numero_factura DESC LIMIT 20 OFFSET ?"; // RNF-04: 20 records per page
        datos.add(Math.max(pagina - 1, 0) * 20);
        return bd.query(sql, new BeanPropertyRowMapper<>(Venta.class), datos.toArray());
    }
}