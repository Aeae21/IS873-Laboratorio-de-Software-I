package com.diegoamaya.sif.Controlador.Facturas;

import com.diegoamaya.sif.Modelo.Facturas.FacturaBD;
import com.diegoamaya.sif.Modelo.Usuarios.Usuario;
import com.diegoamaya.sif.Modelo.Ventas.Venta;
import com.diegoamaya.sif.Modelo.Ventas.VentaBD;
import java.time.LocalDate;
import java.util.List;
import org.springframework.dao.DataAccessException;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.SessionAttribute;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

// HU-10: issue the invoice and see it (CU-08). HU-11: search invoices and purchase history (CU-09).
// Administrador and Vendedor.
@Controller
public class FacturaControlador {

    private final FacturaBD facturas;
    private final VentaBD ventas;

    public FacturaControlador(FacturaBD facturas, VentaBD ventas) {
        this.facturas = facturas;
        this.ventas = ventas;
    }

    // HU-11: search by number, customer, dates and status (RF-11)
    @GetMapping("/facturas")
    public String buscar(@RequestParam(defaultValue = "") String numero,
            @RequestParam(defaultValue = "") String cliente,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
            @RequestParam(defaultValue = "") String estado,
            @RequestParam(defaultValue = "1") int pagina, Model model) {
        if (desde != null && hasta != null && desde.isAfter(hasta)) {
            model.addAttribute("error", "El formato del campo Fecha inicial no es válido.");          // MSG-24
            model.addAttribute("facturas", List.of());
        } else {
            model.addAttribute("facturas", facturas.buscar(numero, cliente, desde, hasta, estado, pagina));
        }
        // The filters go back to the screen, so they stay written and are used when changing page
        model.addAttribute("numero", numero);
        model.addAttribute("cliente", cliente);
        model.addAttribute("desde", desde);
        model.addAttribute("hasta", hasta);
        model.addAttribute("estado", estado);
        model.addAttribute("pagina", pagina);
        return "Vista/Facturas/lista";
    }

    // HU-10: steps 8 to 11 of CU-08, the button "Emitir factura" of the sale
    @PostMapping("/facturas/emitir/{id}")
    public String emitir(@PathVariable int id, @RequestParam(defaultValue = "") String metodoPago,
            @RequestParam(defaultValue = "") String observaciones,
            @SessionAttribute("usuario") Usuario usuario, RedirectAttributes redirect) {
        String error = ventas.revisarPermiso(id, usuario);                                             // MSG-14 or MSG-26
        if (error == null && ventas.detalle(id).isEmpty()) {
            error = "La venta debe tener al menos un producto.";                                       // MSG-13
        }
        if (error == null && metodoPago.isBlank()) {
            error = "Seleccione el método de pago.";                                                   // MSG-12
        }
        if (error == null) {
            try {
                String numero = facturas.emitir(id, metodoPago, observaciones.isBlank() ? null : observaciones,
                        usuario.getId());
                redirect.addFlashAttribute("mensaje", "Factura " + numero + " emitida correctamente."); // MSG-21
                return "redirect:/facturas/" + id;
            } catch (IllegalStateException e) {
                error = e.getMessage();                         // MSG-09: the sale is still PENDIENTE
            } catch (DataAccessException e) {
                error = "No se pudo completar la operación. No se guardó ningún cambio.";             // MSG-23
            }
        }
        redirect.addFlashAttribute("error", error);
        return "redirect:/ventas/" + id;
    }

    // HU-10: the invoice with all its data (DS02 of CU-08)
    @GetMapping("/facturas/{id}")
    public String ver(@PathVariable int id, Model model) {
        Venta v = ventas.buscarPorId(id);
        if (v.getEstadoVenta().equals("PENDIENTE")) {
            return "redirect:/ventas/" + id;       // it is not an invoice yet
        }
        model.addAttribute("factura", v);
        model.addAttribute("detalle", ventas.detalle(id));
        return "Vista/Facturas/detalle";
    }
}