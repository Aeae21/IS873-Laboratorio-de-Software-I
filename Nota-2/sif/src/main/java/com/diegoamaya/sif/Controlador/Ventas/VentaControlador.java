package com.diegoamaya.sif.Controlador.Ventas;

import com.diegoamaya.sif.Modelo.Clientes.Cliente;
import com.diegoamaya.sif.Modelo.Clientes.ClienteBD;
import com.diegoamaya.sif.Modelo.Productos.Producto;
import com.diegoamaya.sif.Modelo.Productos.ProductoBD;
import com.diegoamaya.sif.Modelo.Usuarios.Usuario;
import com.diegoamaya.sif.Modelo.Ventas.Venta;
import com.diegoamaya.sif.Modelo.Ventas.VentaBD;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.SessionAttribute;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

// HU-09: register a sale (CU-08). Mockup 11.5.3 of Nota 1. The invoice is issued in FacturaControlador (HU-10).
// Administrador and Vendedor. The Vendedor only changes their own sales (MSG-26).
@Controller
public class VentaControlador {

    private final VentaBD ventas;
    private final ClienteBD clientes;
    private final ProductoBD productos;

    public VentaControlador(VentaBD ventas, ClienteBD clientes, ProductoBD productos) {
        this.ventas = ventas;
        this.clientes = clientes;
        this.productos = productos;
    }

    // RF-09: list of sales by status, customer, seller or date
    @GetMapping("/ventas")
    public String listar(@RequestParam(defaultValue = "") String estado,
            @RequestParam(defaultValue = "") String cliente,
            @RequestParam(defaultValue = "") String vendedor,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha,
            @RequestParam(defaultValue = "1") int pagina, Model model) {
        model.addAttribute("ventas", ventas.listar(estado, cliente, vendedor, fecha, pagina));
        model.addAttribute("estado", estado);
        model.addAttribute("cliente", cliente);
        model.addAttribute("vendedor", vendedor);
        model.addAttribute("fecha", fecha);
        model.addAttribute("pagina", pagina);
        return "Vista/Ventas/lista";
    }

    // Step 1 of CU-08: "Nueva venta", the user writes the document of the customer
    @GetMapping("/ventas/nueva")
    public String nueva() {
        return "Vista/Ventas/formulario";
    }

    // Step 2 of CU-08: the customer must exist and be ACTIVO (MSG-11). Then the sale is created PENDIENTE.
    @PostMapping("/ventas/nueva")
    public String crear(@RequestParam String tipoDocumento, @RequestParam String numeroDocumento,
            @SessionAttribute("usuario") Usuario usuario, Model model) {
        String error = null;
        Cliente c = null;
        if (numeroDocumento.isBlank()) {
            error = "Debe diligenciar el campo Documento del cliente.";                                // MSG-05
        } else {
            c = clientes.buscarPorDocumento(tipoDocumento, numeroDocumento);
            if (c == null || c.getEstado().equals("INACTIVO")) {
                error = "El cliente no existe o está inactivo.";                                       // MSG-11
            }
        }
        if (error != null) {
            model.addAttribute("error", error);
            model.addAttribute("clienteNoExiste", c == null);     // FA02: shows the link to register the customer
            model.addAttribute("tipoDocumento", tipoDocumento);
            model.addAttribute("numeroDocumento", numeroDocumento);
            return "Vista/Ventas/formulario";
        }
        int id = ventas.crear(c.getId(), usuario.getId());
        return "redirect:/ventas/" + id;
    }

    // Shows the sale PENDIENTE (DS01). An invoiced sale is shown as an invoice.
    @GetMapping("/ventas/{id}")
    public String ver(@PathVariable int id, Model model) {
        Venta v = ventas.buscarPorId(id);
        if (v.getEstadoVenta().equals("FACTURADA")) {
            return "redirect:/facturas/" + id;
        }
        model.addAttribute("venta", v);
        model.addAttribute("detalle", ventas.detalle(id));
        return "Vista/Ventas/formulario";
    }

    // FA01: change the customer of the sale
    @PostMapping("/ventas/{id}/cliente")
    public String cambiarCliente(@PathVariable int id, @RequestParam String tipoDocumento,
            @RequestParam String numeroDocumento, @SessionAttribute("usuario") Usuario usuario,
            RedirectAttributes redirect) {
        String error = ventas.revisarPermiso(id, usuario);   // MSG-14 or MSG-26
        if (error == null) {
            Cliente c = numeroDocumento.isBlank() ? null : clientes.buscarPorDocumento(tipoDocumento, numeroDocumento);
            if (c == null || c.getEstado().equals("INACTIVO")) {
                error = "El cliente no existe o está inactivo.";                                       // MSG-11
            } else {
                ventas.cambiarCliente(id, c.getId());
            }
        }
        redirect.addFlashAttribute("error", error);
        return "redirect:/ventas/" + id;
    }

    // Steps 3 to 5 of CU-08: add a product (SKU) and its quantity
    @PostMapping("/ventas/{id}/agregar")
    public String agregar(@PathVariable int id, @RequestParam String sku, @RequestParam String cantidad,
            @SessionAttribute("usuario") Usuario usuario, RedirectAttributes redirect) {
        String error = ventas.revisarPermiso(id, usuario);   // MSG-14 or MSG-26
        if (error == null) {
            error = agregarProducto(id, sku, cantidad);
        }
        redirect.addFlashAttribute("error", error);
        return "redirect:/ventas/" + id;
    }

    // Exceptions of step 4 of CU-08. Returns the message, or null if the product was added.
    private String agregarProducto(int ventaId, String sku, String texto) {
        if (sku.isBlank()) return "Debe diligenciar el campo SKU.";                                    // MSG-05
        if (texto.isBlank()) return "Debe diligenciar el campo Cantidad.";                             // MSG-05
        Producto p = productos.buscarPorSku(sku);
        if (p == null) return "No se encontraron registros.";                                          // MSG-19
        if (p.getEstado().equals("INACTIVO")) return "El producto está inactivo y no se puede usar.";    // MSG-10
        int cantidad;
        try {
            cantidad = Integer.parseInt(texto.trim());          // "abc" or "2.5" are not whole numbers
        } catch (NumberFormatException e) {
            cantidad = 0;
        }
        if (cantidad <= 0) return "La cantidad debe ser un número entero mayor a cero.";               // MSG-08
        // CU-S01: the quantity already in the sale + the new quantity can not be more than the stock
        if (ventas.cantidadEnVenta(ventaId, p.getId()) + (long) cantidad > p.getExistencias()) {
            return "No hay existencias suficientes de " + p.getProducto() + ". Disponibles: "
                    + p.getExistencias() + ".";                                                         // MSG-09
        }
        ventas.agregarProducto(ventaId, p, cantidad);
        return null;
    }

    // FA01: remove a product from the sale
    @PostMapping("/ventas/{id}/quitar/{detalleId}")
    public String quitar(@PathVariable int id, @PathVariable int detalleId,
            @SessionAttribute("usuario") Usuario usuario, RedirectAttributes redirect) {
        String error = ventas.revisarPermiso(id, usuario);   // MSG-14 or MSG-26
        if (error == null) {
            ventas.quitarProducto(id, detalleId);
        }
        redirect.addFlashAttribute("error", error);
        return "redirect:/ventas/" + id;
    }

    // FA01-3: delete the sale PENDIENTE. The stock does not change.
    @PostMapping("/ventas/{id}/eliminar")
    public String eliminar(@PathVariable int id, @SessionAttribute("usuario") Usuario usuario,
            RedirectAttributes redirect) {
        String error = ventas.revisarPermiso(id, usuario);   // MSG-14 or MSG-26
        if (error != null) {
            redirect.addFlashAttribute("error", error);
            return "redirect:/ventas/" + id;
        }
        ventas.eliminar(id);
        return "redirect:/ventas";
    }
}