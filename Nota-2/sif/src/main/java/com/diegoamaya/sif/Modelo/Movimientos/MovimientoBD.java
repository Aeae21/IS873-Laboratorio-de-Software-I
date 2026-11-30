package com.diegoamaya.sif.Modelo.Movimientos;

import com.diegoamaya.sif.Modelo.Productos.Producto;
import com.diegoamaya.sif.Modelo.Productos.ProductoBD;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.springframework.jdbc.core.BeanPropertyRowMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

// Queries and rules for the MOVIMIENTO_INVENTARIO table (HU-07, CU-06)
@Repository
public class MovimientoBD {

    private final JdbcTemplate bd;
    private final ProductoBD productos;

    // Movement + SKU and name of the product + name of the user
    private static final String CONSULTA = "SELECT m.*, p.sku, p.producto AS nombre_producto, u.nombre_usuario "
            + "FROM movimiento_inventario m JOIN producto p ON p.id = m.producto_id "
            + "JOIN usuario u ON u.id = m.usuario_id ";

    public MovimientoBD(JdbcTemplate bd, ProductoBD productos) {
        this.bd = bd;
        this.productos = productos;
    }

    // FA02: history with filters. An empty filter is not used. The newest movements go first.
    public List<Movimiento> consultar(String producto, String tipo, String estado, LocalDate desde, LocalDate hasta,
            int pagina) {
        String sql = CONSULTA + "WHERE 1 = 1 ";
        List<Object> datos = new ArrayList<>();
        if (!producto.isBlank()) {
            sql += "AND (LOWER(p.sku) LIKE LOWER(?) OR LOWER(p.producto) LIKE LOWER(?)) ";
            datos.add("%" + producto.trim() + "%");
            datos.add("%" + producto.trim() + "%");
        }
        if (!tipo.isBlank()) {
            sql += "AND m.tipo = ? ";
            datos.add(tipo);
        }
        if (!estado.isBlank()) {
            sql += "AND m.estado = ? ";
            datos.add(estado);
        }
        if (desde != null) {
            sql += "AND m.fecha >= ? ";
            datos.add(desde.atStartOfDay());
        }
        if (hasta != null) {
            sql += "AND m.fecha < ? ";
            datos.add(hasta.plusDays(1).atStartOfDay());      // the whole last day
        }
        sql += "ORDER BY m.id DESC LIMIT 20 OFFSET ?";           // RNF-04: 20 records per page
        datos.add(Math.max(pagina - 1, 0) * 20);
        return bd.query(sql, new BeanPropertyRowMapper<>(Movimiento.class), datos.toArray());
    }

    public Movimiento buscarPorId(int id) {
        return bd.queryForObject(CONSULTA + "WHERE m.id = ?", new BeanPropertyRowMapper<>(Movimiento.class), id);
    }

    // Steps 5 and 6 of CU-06: saves a new movement with its number, user and date.
    // HU-10: it also saves the sale (venta_id) when the movement is the automatic exit of an invoice.
    // If it is CONFIRMADO, it changes the stock (CU-S02). Everything is saved together or nothing is saved:
    // if there is not enough stock, it throws MSG-09 and Spring undoes everything (rollback).
    @Transactional
    public void registrar(Movimiento m) {
        if (m.getEstado().equals("CONFIRMADO")) {
            cambiarExistencias(m.getProductoId(), m.getTipo(), m.getCantidad());
        }
        Long siguiente = bd.queryForObject("SELECT nextval('numero_movimiento')", Long.class);
        m.setNumero(String.format("MOV-%06d", siguiente));
        bd.update("INSERT INTO movimiento_inventario (numero, producto_id, tipo, cantidad, motivo, observacion, estado, "
                + "origen, venta_id, usuario_id) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
                m.getNumero(), m.getProductoId(), m.getTipo(), m.getCantidad(), m.getMotivo(), m.getObservacion(),
                m.getEstado(), m.getOrigen(), m.getVentaId(), m.getUsuarioId());
    }

    // FA01-3: only a movement EN PROCESO can change its quantity, reason and observation
    public void editar(Movimiento m) {
        bd.update("UPDATE movimiento_inventario SET cantidad = ?, motivo = ?, observacion = ? "
                + "WHERE id = ? AND estado = 'EN PROCESO'",
                m.getCantidad(), m.getMotivo(), m.getObservacion(), m.getId());
    }

    // FA01-3: a movement EN PROCESO is cancelled. The stock does not change.
    public void anular(int id) {
        bd.update("UPDATE movimiento_inventario SET estado = 'ANULADO' WHERE id = ? AND estado = 'EN PROCESO'", id);
    }

    // FA01-4: confirms a movement EN PROCESO and changes the stock (steps 5 to 7).
    // First it changes the status only if it is still EN PROCESO, so two clicks at the same time
    // do not change the stock two times. If there is not enough stock (MSG-09), everything is undone.
    @Transactional
    public void confirmar(int id) {
        int filas = bd.update("UPDATE movimiento_inventario SET estado = 'CONFIRMADO' "
                + "WHERE id = ? AND estado = 'EN PROCESO'", id);
        if (filas == 0) {
            throw new IllegalStateException("El movimiento ya fue confirmado y no se puede modificar.");   // MSG-15
        }
        Movimiento m = buscarPorId(id);
        cambiarExistencias(m.getProductoId(), m.getTipo(), m.getCantidad());
    }

    // CU-S02: an entry adds and an exit subtracts. An exit without enough stock throws MSG-09.
    // IllegalStateException is a RuntimeException, so @Transactional undoes all the changes.
    private void cambiarExistencias(int productoId, String tipo, int cantidad) {
        if (tipo.equals("ENTRADA")) {
            productos.sumarExistencias(productoId, cantidad);
        } else if (!productos.restarExistencias(productoId, cantidad)) {
            Producto p = productos.buscarPorId(productoId);
            throw new IllegalStateException("No hay existencias suficientes de " + p.getProducto()
                    + ". Disponibles: " + p.getExistencias() + ".");                                       // MSG-09
        }
    }
}