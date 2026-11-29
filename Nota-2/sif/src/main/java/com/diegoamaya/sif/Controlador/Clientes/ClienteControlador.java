package com.diegoamaya.sif.Controlador.Clientes;

import com.diegoamaya.sif.Modelo.Clientes.Cliente;
import com.diegoamaya.sif.Modelo.Clientes.ClienteBD;
import com.diegoamaya.sif.Modelo.Usuarios.Usuario;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.SessionAttribute;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

// HU-08: Manage customers. Administrador and Vendedor create, check and edit;
// only the Administrador disables and deletes (permissions matrix of Nota 1).
@Controller
public class ClienteControlador {

    private final ClienteBD clientes;

    public ClienteControlador(ClienteBD clientes) {
        this.clientes = clientes;
    }

    // List with search by document or name
    @GetMapping("/clientes")
    public String listar(@RequestParam(defaultValue = "") String buscar, @RequestParam(defaultValue = "1") int pagina,
            Model model) {
        model.addAttribute("clientes", clientes.listar(buscar, pagina));
        model.addAttribute("buscar", buscar);
        model.addAttribute("pagina", pagina);
        return "Vista/Clientes/lista";
    }

    @GetMapping("/clientes/nuevo")
    public String nuevo(Model model) {
        model.addAttribute("cliente", new Cliente());
        return "Vista/Clientes/formulario";
    }

    @GetMapping("/clientes/editar/{id}")
    public String editar(@PathVariable int id, Model model) {
        model.addAttribute("cliente", clientes.buscarPorId(id));
        return "Vista/Clientes/formulario";
    }

    @PostMapping("/clientes/guardar")
    public String guardar(@ModelAttribute("cliente") Cliente c, @SessionAttribute("usuario") Usuario usuario,
            Model model, RedirectAttributes redirect) {
        if (c.getCorreo() != null && c.getCorreo().isBlank()) {
            c.setCorreo(null);       // the email is optional
        }
        String error = validar(c, usuario);
        if (error != null) {
            model.addAttribute("error", error);
            return "Vista/Clientes/formulario";
        }
        clientes.guardar(c);
        redirect.addFlashAttribute("mensaje", "Registro guardado correctamente.");                   // MSG-20
        return "redirect:/clientes";
    }

    // Only the Administrador (Seguridad.java). A customer with sales is not deleted, it is disabled:
    // the sale points to the customer (foreign key), so the database does not let us delete it.
    @PostMapping("/clientes/eliminar/{id}")
    public String eliminar(@PathVariable int id, RedirectAttributes redirect) {
        try {
            clientes.eliminar(id);
        } catch (DataIntegrityViolationException e) {
            redirect.addFlashAttribute("error",
                    "No se puede eliminar porque tiene registros asociados. Puede deshabilitarlo.");    // MSG-18
        }
        return "redirect:/clientes";
    }

    // Exceptions of RF-08. Returns the message, or null if everything is OK.
    private String validar(Cliente c, Usuario usuario) {
        // MSG-05: required fields (the email is optional)
        if (c.getTipoDocumento() == null || c.getTipoDocumento().isBlank()) return "Debe diligenciar el campo Tipo de documento.";
        if (c.getNumeroDocumento().isBlank()) return "Debe diligenciar el campo Número de documento.";
        if (c.getNombre().isBlank()) return "Debe diligenciar el campo Nombre o razón social.";
        if (c.getDireccion().isBlank()) return "Debe diligenciar el campo Dirección.";
        if (c.getTelefono().isBlank()) return "Debe diligenciar el campo Teléfono.";
        if (c.getCelular().isBlank()) return "Debe diligenciar el campo Celular.";

        // MSG-24: simple email format: text@text.text
        if (c.getCorreo() != null && !c.getCorreo().matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")) {
            return "El formato del campo Correo no es válido.";
        }

        // MSG-06: the same type and number of document can not repeat
        if (clientes.existeOtro(c.getTipoDocumento(), c.getNumeroDocumento(), c.getId())) {
            return "Ya existe un registro con el mismo Número de documento.";
        }

        // RNF-03: only the Administrador disables. The Vendedor can not change the status (MSG-04).
        if (usuario.getRol().equals("VENDEDOR")) {
            String estadoActual = (c.getId() == null) ? "ACTIVO" : clientes.buscarPorId(c.getId()).getEstado();
            if (!c.getEstado().equals(estadoActual)) {
                return "No tiene permiso para realizar esta operación.";
            }
        }
        return null;
    }
}