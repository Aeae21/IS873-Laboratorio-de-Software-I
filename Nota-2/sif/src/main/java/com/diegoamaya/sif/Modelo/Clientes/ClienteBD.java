package com.diegoamaya.sif.Modelo.Clientes;

import java.util.List;
import org.springframework.jdbc.core.BeanPropertyRowMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

// Queries for the CLIENTE table (HU-08, CU-07)
@Repository
public class ClienteBD {

    private final JdbcTemplate bd;

    public ClienteBD(JdbcTemplate bd) {
        this.bd = bd;
    }

    // RF-08: list with search by document or name. RNF-04: 20 records per page.
    public List<Cliente> listar(String buscar, int pagina) {
        int desde = Math.max(pagina - 1, 0) * 20;
        String texto = "%" + buscar.trim() + "%";
        return bd.query("SELECT * FROM cliente WHERE numero_documento LIKE ? OR LOWER(nombre) LIKE LOWER(?) "
                + "ORDER BY nombre LIMIT 20 OFFSET ?",
                new BeanPropertyRowMapper<>(Cliente.class), texto, texto, desde);
    }

    public Cliente buscarPorId(int id) {
        return bd.queryForObject("SELECT * FROM cliente WHERE id = ?", new BeanPropertyRowMapper<>(Cliente.class), id);
    }

    // Looks for a customer by type and number of document. Returns null if it does not exist.
    public Cliente buscarPorDocumento(String tipoDocumento, String numeroDocumento) {
        List<Cliente> lista = bd.query("SELECT * FROM cliente WHERE tipo_documento = ? AND numero_documento = ?",
                new BeanPropertyRowMapper<>(Cliente.class), tipoDocumento, numeroDocumento.trim());
        return lista.isEmpty() ? null : lista.get(0);
    }

    // MSG-06: another customer with the same type and number of document
    public boolean existeOtro(String tipoDocumento, String numeroDocumento, Integer id) {
        int idActual = (id == null) ? 0 : id;
        Integer total = bd.queryForObject("SELECT COUNT(*) FROM cliente WHERE tipo_documento = ? "
                + "AND numero_documento = ? AND id <> ?", Integer.class, tipoDocumento, numeroDocumento.trim(), idActual);
        return total > 0;
    }

    public void guardar(Cliente c) {
        if (c.getId() == null) {
            bd.update("INSERT INTO cliente (tipo_documento, numero_documento, nombre, direccion, telefono, celular, "
                    + "correo, estado) VALUES (?, ?, ?, ?, ?, ?, ?, ?)",
                    c.getTipoDocumento(), c.getNumeroDocumento().trim(), c.getNombre(), c.getDireccion(),
                    c.getTelefono(), c.getCelular(), c.getCorreo(), c.getEstado());
        } else {
            bd.update("UPDATE cliente SET tipo_documento = ?, numero_documento = ?, nombre = ?, direccion = ?, "
                    + "telefono = ?, celular = ?, correo = ?, estado = ? WHERE id = ?",
                    c.getTipoDocumento(), c.getNumeroDocumento().trim(), c.getNombre(), c.getDireccion(),
                    c.getTelefono(), c.getCelular(), c.getCorreo(), c.getEstado(), c.getId());
        }
    }

    public void eliminar(int id) {
        bd.update("DELETE FROM cliente WHERE id = ?", id);
    }
}