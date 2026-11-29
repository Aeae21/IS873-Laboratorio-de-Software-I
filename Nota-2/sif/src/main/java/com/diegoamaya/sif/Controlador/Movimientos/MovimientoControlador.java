package com.diegoamaya.sif.Controlador.Movimientos;

import com.diegoamaya.sif.Modelo.Movimientos.Movimiento;
import com.diegoamaya.sif.Modelo.Movimientos.MovimientoBD;
import com.diegoamaya.sif.Modelo.Productos.Producto;
import com.diegoamaya.sif.Modelo.Productos.ProductoBD;
import com.diegoamaya.sif.Modelo.Usuarios.Usuario;
import java.time.LocalDate;
import org.springframework.dao.DataAccessException;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.SessionAttribute;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

// HU-07: Manage inventory movements (only the Administrador). Mockup 11.5.2 of Nota 1.
@Controller
public class MovimientoControlador {

    private final MovimientoBD movimientos;
    private final ProductoBD productos;

    public MovimientoControlador(MovimientoBD movimientos, ProductoBD productos) {
        this.movimientos = movimientos;
        this.productos = productos;
    }

    // Form to register a movement + history with filters (FA02)
    @GetMapping("/movimientos")
    public String listar(@RequestParam(defaultValue = "") String sku,
            @RequestParam(defaultValue = "") String producto,
            @RequestParam(defaultValue = "") String tipo,
            @RequestParam(defaultValue = "") String estado,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
            @RequestParam(defaultValue = "1") int pagina, Model model) {
        Movimiento nuevo = new Movimiento();
        nuevo.setSku(sku);
        model.addAttribute("movimiento", nuevo);
        model.addAttribute("productoElegido", sku.isBlank() ? null : productos.buscarPorSku(sku));
        model.addAttribute("movimientos", movimientos.consultar(producto, tipo, estado, desde, hasta, pagina));
        // The filters go back to the screen, so they stay written and are used when changing page
        model.addAttribute("producto", producto);
        model.addAttribute("tipo", tipo);
        model.addAttribute("estado", estado);
        model.addAttribute("desde", desde);
        model.addAttribute("hasta", hasta);
        model.addAttribute("pagina", pagina);
        return "Vista/Movimientos/lista";
    }

    // Steps 3 to 7 of CU-06. BindingResult receives the error when the quantity is not a whole number.
    @PostMapping("/movimientos/guardar")
    public String guardar(@ModelAttribute("movimiento") Movimiento m, BindingResult datos,
            @SessionAttribute("usuario") Usuario usuario, Model model, RedirectAttributes redirect) {
        Producto p = (m.getSku() == null || m.getSku().isBlank()) ? null : productos.buscarPorSku(m.getSku());
        String error = validar(m, datos, p, true);
        if (error == null) {
            m.setProductoId(p.getId());
            m.setOrigen("MANUAL");
            m.setUsuarioId(usuario.getId());
            try {
                movimientos.registrar(m);
                redirect.addFlashAttribute("mensaje", "Registro guardado correctamente.");           // MSG-20
                // It goes back with the SKU, so the screen shows the product and its new stock (DS01 and DS02)
                return "redirect:/movimientos?sku=" + p.getSku();
            } catch (IllegalStateException e) {
                error = e.getMessage();                                                                // MSG-09
            } catch (DataAccessException e) {
                error = "No se pudo completar la operación. No se guardó ningún cambio.";             // MSG-23
            }
        }
        model.addAttribute("error", error);
        model.addAttribute("productoElegido", p);
        model.addAttribute("movimientos", movimientos.consultar("", "", "", null, null, 1));
        model.addAttribute("producto", "");
        model.addAttribute("tipo", "");
        model.addAttribute("estado", "");
        model.addAttribute("pagina", 1);
        return "Vista/Movimientos/lista";
    }

    // FA01-3: edit the quantity, the reason or the observation of a movement EN PROCESO
    @GetMapping("/movimientos/editar/{id}")
    public String editar(@PathVariable int id, Model model, RedirectAttributes redirect) {
        Movimiento m = movimientos.buscarPorId(id);
        if (!m.getEstado().equals("EN PROCESO")) {
            redirect.addFlashAttribute("error", "El movimiento ya fue confirmado y no se puede modificar."); // MSG-15
            return "redirect:/movimientos";
        }
        model.addAttribute("movimiento", m);
        return "Vista/Movimientos/formulario";
    }

    @PostMapping("/movimientos/actualizar")
    public String actualizar(@ModelAttribute("movimiento") Movimiento m, BindingResult datos, Model model,
            RedirectAttributes redirect) {
        Movimiento guardado = movimientos.buscarPorId(m.getId());
        if (!guardado.getEstado().equals("EN PROCESO")) {
            redirect.addFlashAttribute("error", "El movimiento ya fue confirmado y no se puede modificar."); // MSG-15
            return "redirect:/movimientos";
        }
        // The product and the type do not change; they are shown again if there is an error
        m.setNumero(guardado.getNumero());
        m.setSku(guardado.getSku());
        m.setNombreProducto(guardado.getNombreProducto());
        m.setTipo(guardado.getTipo());
        String error = validar(m, datos, null, false);
        if (error != null) {
            model.addAttribute("error", error);
            return "Vista/Movimientos/formulario";
        }
        movimientos.editar(m);
        redirect.addFlashAttribute("mensaje", "Registro guardado correctamente.");                   // MSG-20
        return "redirect:/movimientos";
    }

    // FA01-4: confirm a movement EN PROCESO. Now the stock changes.
    @PostMapping("/movimientos/confirmar/{id}")
    public String confirmar(@PathVariable int id, RedirectAttributes redirect) {
        try {
            movimientos.confirmar(id);
            redirect.addFlashAttribute("mensaje", "Registro guardado correctamente.");               // MSG-20
        } catch (IllegalStateException e) {
            redirect.addFlashAttribute("error", e.getMessage());                                      // MSG-09 or MSG-15
        } catch (DataAccessException e) {
            redirect.addFlashAttribute("error", "No se pudo completar la operación. No se guardó ningún cambio."); // MSG-23
        }
        return "redirect:/movimientos";
    }

    // FA01-3: cancel a movement EN PROCESO. A CONFIRMADO movement can not be cancelled.
    @PostMapping("/movimientos/anular/{id}")
    public String anular(@PathVariable int id, RedirectAttributes redirect) {
        Movimiento m = movimientos.buscarPorId(id);
        if (m.getEstado().equals("CONFIRMADO")) {
            redirect.addFlashAttribute("error", "El movimiento ya fue confirmado y no se puede modificar."); // MSG-15
        } else if (m.getEstado().equals("EN PROCESO")) {
            movimientos.anular(id);
            redirect.addFlashAttribute("mensaje", "Registro guardado correctamente.");               // MSG-20
        }
        return "redirect:/movimientos";
    }

    // Exceptions of step 4 of CU-06, in the same order as the use case. Returns the message, or null if OK.
    // When editing (nuevo = false) the product is not checked again because it does not change.
    private String validar(Movimiento m, BindingResult datos, Producto p, boolean nuevo) {
        // MSG-05: required fields DE01 to DE04
        if (nuevo && (m.getSku() == null || m.getSku().isBlank())) return "Debe diligenciar el campo Producto (SKU).";
        if (nuevo && (m.getTipo() == null || m.getTipo().isBlank())) return "Debe diligenciar el campo Tipo.";
        if (m.getCantidad() == null && !datos.hasFieldErrors("cantidad")) return "Debe diligenciar el campo Cantidad.";
        if (m.getMotivo() == null || m.getMotivo().isBlank()) return "Debe diligenciar el campo Motivo.";
        // MSG-08: the quantity must be a whole number greater than zero (it rejects "abc", "2.5", "0" and "-3")
        if (datos.hasFieldErrors("cantidad") || m.getCantidad() <= 0) {
            return "La cantidad debe ser un número entero mayor a cero.";
        }
        if (nuevo) {
            if (p == null) return "No se encontraron registros.";                                     // MSG-19
            if (p.getEstado().equals("INACTIVO")) return "El producto está inactivo y no se puede usar."; // MSG-10
        }
        // DE06: the observation is required when the reason is "Otro"
        if (m.getMotivo().equals("Otro") && (m.getObservacion() == null || m.getObservacion().isBlank())) {
            return "Debe diligenciar el campo Observación.";                                          // MSG-05
        }
        return null;
    }
}