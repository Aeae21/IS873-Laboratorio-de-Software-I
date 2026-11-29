package com.diegoamaya.sif;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;

// HU-08: customers. Acceptance criterion of the backlog: the document is unique for each type (CC, CE or NIT).
class ClientesTests extends PruebaBase {

    @Test
    void elDocumentoNoSeRepiteParaElMismoTipo() throws Exception {
        String documento = documentoDe(crearCliente("ACTIVO"));        // a customer CC with this number exists
        MockHttpSession sesion = iniciarSesion("vendedor1", "vendedor123");

        navegador.perform(nuevoCliente(sesion, "CC", documento))         // same type and number: MSG-06
                .andExpect(model().attribute("error", "Ya existe un registro con el mismo Número de documento."));

        navegador.perform(nuevoCliente(sesion, "NIT", documento))        // same number, other type: it is saved
                .andExpect(flash().attribute("mensaje", "Registro guardado correctamente."));
    }

    // The form "Nuevo cliente" with all the fields, like a person fills it in the browser
    private MockHttpServletRequestBuilder nuevoCliente(MockHttpSession sesion, String tipo, String numero) {
        return post("/clientes/guardar").session(sesion).with(csrf())
                .param("tipoDocumento", tipo).param("numeroDocumento", numero).param("nombre", "Correcaminos")
                .param("direccion", "Ruta 66").param("telefono", "6061111").param("celular", "3001111111")
                .param("correo", "").param("estado", "ACTIVO");
    }
}