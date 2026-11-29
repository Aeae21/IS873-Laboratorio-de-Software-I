package com.diegoamaya.sif;

import com.diegoamaya.sif.Modelo.Productos.Producto;
import com.diegoamaya.sif.Modelo.Productos.ProductoBD;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;

// Common things for the tests of all the HU:
// - @SpringBootTest starts the whole program with the database sif_pruebas.
// - MockMvc works like a browser: it sends requests to the controllers without opening Chrome.
// - Each test creates its own products and customers, so one test does not change another test.
@SpringBootTest
@AutoConfigureMockMvc
public abstract class PruebaBase {

    @Autowired
    protected JdbcTemplate bd;

    @Autowired
    protected MockMvc navegador;

    @Autowired
    protected ProductoBD productos;

    // Creates an active product with this stock and price. The SKU is random so it never repeats.
    protected Producto crearProducto(int existencias, int precio) {
        String sku = "PRU-" + UUID.randomUUID().toString().substring(0, 8);
        bd.update("INSERT INTO producto (sku, producto, tipo_producto_id, precio_venta, existencias, estado) "
                + "SELECT ?, ?, id, ?, ?, 'ACTIVO' FROM tipo_producto WHERE tipo_producto = 'Herramientas'",
                sku, "Producto " + sku, precio, existencias);
        return productos.buscarPorSku(sku);
    }

    // Creates a customer (CC) with a random document and returns its id
    protected int crearCliente(String estado) {
        String documento = String.valueOf(System.nanoTime() % 10000000000L);
        return bd.queryForObject("INSERT INTO cliente (tipo_documento, numero_documento, nombre, direccion, telefono, "
                + "celular, estado) VALUES ('CC', ?, 'Cliente de prueba', 'Calle 1', '6060000', '3000000000', ?) "
                + "RETURNING id", Integer.class, documento, estado);
    }

    protected String documentoDe(int clienteId) {
        return bd.queryForObject("SELECT numero_documento FROM cliente WHERE id = ?", String.class, clienteId);
    }

    protected int idUsuario(String nombreUsuario) {
        return bd.queryForObject("SELECT id FROM usuario WHERE nombre_usuario = ?", Integer.class, nombreUsuario);
    }

    protected int existencias(int productoId) {
        return bd.queryForObject("SELECT existencias FROM producto WHERE id = ?", Integer.class, productoId);
    }

    // Logs in like a person on the login screen and returns the session (name and role at the top)
    protected MockHttpSession iniciarSesion(String usuario, String contrasena) throws Exception {
        return (MockHttpSession) navegador.perform(formLogin("/login")
                .user("nombreUsuario", usuario).password("contrasena", contrasena))
                .andReturn().getRequest().getSession();
    }
}