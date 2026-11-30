package com.diegoamaya.sif.Modelo.Ventas;

import com.diegoamaya.sif.Modelo.Productos.Producto;
import com.diegoamaya.sif.Modelo.Usuarios.Usuario;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.springframework.jdbc.core.BeanPropertyRowMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

// Queries and rules for the VENTA and DETALLE_VENTA tables (HU-09, CU-08)
@Repository
public class VentaBD {

    private final JdbcTemplate bd;

    // Sale + data of the customer + name of the seller
    private static final String CONSULTA = "SELECT v.*, c.tipo_documento, c.numero_documento, "
            + "c.nombre AS nombre_cliente, c.direccion, c.telefono, c.celular, c.correo, "
            + "u.nombre_completo AS nombre_vendedor "
            + "FROM venta v JOIN cliente c ON c.id = v.cliente_id JOIN usuario u ON u.id = v.usuario_id ";

    public VentaBD(JdbcTemplate bd) {
        this.bd = bd;
    }

    // Step 2 of CU-08: creates the sale PENDIENTE and returns its id
    public int crear(int clienteId, int usuarioId) {
        return bd.queryForObject("INSERT INTO venta (cliente_id, usuario_id) VALUES (?, ?) RETURNING id",
                Integer.class, clienteId, usuarioId);
    }

    public Venta buscarPorId(int id) {
        return bd.queryForObject(CONSULTA + "WHERE v.id = ?", new BeanPropertyRowMapper<>(Venta.class), id);
    }

    // Products of the sale with their SKU and name
    public List<DetalleVenta> detalle(int ventaId) {
        return bd.query("SELECT d.*, p.sku, p.producto FROM detalle_venta d JOIN producto p ON p.id = d.producto_id "
                + "WHERE d.venta_id = ? ORDER BY d.id", new BeanPropertyRowMapper<>(DetalleVenta.class), ventaId);
    }

    // RF-09: list of sales by status, customer, seller or date. The newest sales go first.
    public List<Venta> listar(String estado, String cliente, String vendedor, LocalDate fecha, int pagina) {
        String sql = CONSULTA + "WHERE 1 = 1 ";
        List<Object> datos = new ArrayList<>();
        if (!estado.isBlank()) {
            sql += "AND v.estado_venta = ? ";
            datos.add(estado);
        }
        if (!cliente.isBlank()) {
            sql += "AND (c.numero_documento LIKE ? OR LOWER(c.nombre) LIKE LOWER(?)) ";
            datos.add("%" + cliente.trim() + "%");
            datos.add("%" + cliente.trim() + "%");
        }
        if (!vendedor.isBlank()) {
            sql += "AND LOWER(u.nombre_completo) LIKE LOWER(?) ";
            datos.add("%" + vendedor.trim() + "%");
        }
        if (fecha != null) {
            sql += "AND v.fecha_registro >= ? AND v.fecha_registro < ? ";
            datos.add(fecha.atStartOfDay());
            datos.add(fecha.plusDays(1).atStartOfDay());
        }
        sql += "ORDER BY v.id DESC LIMIT 20 OFFSET ?";             // RNF-04: 20 records per page
        datos.add(Math.max(pagina - 1, 0) * 20);
        return bd.query(sql, new BeanPropertyRowMapper<>(Venta.class), datos.toArray());
    }

    // FA01: changes the customer of a sale PENDIENTE
    public void cambiarCliente(int ventaId, int clienteId) {
        bd.update("UPDATE venta SET cliente_id = ? WHERE id = ? AND estado_venta = 'PENDIENTE'", clienteId, ventaId);
    }

    // How many units of this product are already in the sale (0 if it is not there)
    public int cantidadEnVenta(int ventaId, int productoId) {
        Integer total = bd.queryForObject("SELECT COALESCE(SUM(cantidad), 0) FROM detalle_venta "
                + "WHERE venta_id = ? AND producto_id = ?", Integer.class, ventaId, productoId);
        return total;
    }

    // Steps 4 and 5 of CU-08. The price is taken now and it is the price of the invoice.
    // If the product is already in the sale, the quantity is added (business rule of CU-08).
    // The subtotal uses long (BIGINT): a big quantity times a big price does not fit in int.
    public void agregarProducto(int ventaId, Producto p, int cantidad) {
        int filas = bd.update("UPDATE detalle_venta SET cantidad = cantidad + ?, "
                + "subtotal = CAST(cantidad + ? AS BIGINT) * precio_unitario WHERE venta_id = ? AND producto_id = ?",
                cantidad, cantidad, ventaId, p.getId());
        if (filas == 0) {
            long subtotal = (long) cantidad * p.getPrecioVenta();                                  // CU-S03
            bd.update("INSERT INTO detalle_venta (venta_id, producto_id, cantidad, precio_unitario, subtotal) "
                    + "VALUES (?, ?, ?, ?, ?)", ventaId, p.getId(), cantidad, p.getPrecioVenta(), subtotal);
        }
        calcularTotal(ventaId);
    }

    // FA01: removes one product from the sale and calculates the total again
    public void quitarProducto(int ventaId, int detalleId) {
        bd.update("DELETE FROM detalle_venta WHERE id = ? AND venta_id = ?", detalleId, ventaId);
        calcularTotal(ventaId);
    }

    // CU-S03: total = sum of the subtotals (ACME does not charge IVA)
    private void calcularTotal(int ventaId) {
        bd.update("UPDATE venta SET total = (SELECT COALESCE(SUM(subtotal), 0) FROM detalle_venta WHERE venta_id = ?) "
                + "WHERE id = ?", ventaId, ventaId);
    }

    // FA01-3: deletes a sale PENDIENTE (its products are deleted too). The stock does not change.
    public void eliminar(int ventaId) {
        bd.update("DELETE FROM venta WHERE id = ? AND estado_venta = 'PENDIENTE'", ventaId);
    }

    // FA01-1 of CU-08: an invoiced sale can not change (MSG-14) and the Vendedor only changes
    // their own sales (MSG-26). The Administrador can change all the sales PENDIENTE.
    // Returns the message, or null if the user can change the sale.
    public String revisarPermiso(int ventaId, Usuario usuario) {
        Venta v = buscarPorId(ventaId);
        if (v.getEstadoVenta().equals("FACTURADA")) {
            return "La venta ya fue facturada y no se puede modificar.";
        }
        if (usuario.getRol().equals("VENDEDOR") && !v.getUsuarioId().equals(usuario.getId())) {
            return "Solo puede modificar las ventas que usted registró.";
        }
        return null;
    }
}