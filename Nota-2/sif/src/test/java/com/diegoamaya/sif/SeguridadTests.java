package com.diegoamaya.sif;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpSession;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;

// HU-13: final tests. RNF-03: the permissions are checked by the system, not only hidden in the menu.
// The Vendedor writes the address of a screen of the Administrador and the system sends MSG-04.
class SeguridadTests extends PruebaBase {

    @Test
    void elVendedorNoAbrePantallasDelAdministrador() throws Exception {
        MockHttpSession sesion = iniciarSesion("vendedor1", "vendedor123");
        for (String pantalla : new String[]{"/usuarios", "/tipos", "/productos/nuevo", "/movimientos"}) {
            navegador.perform(get(pantalla).session(sesion))
                    .andExpect(redirectedUrl("/?sinPermiso"));                                  // MSG-04
        }
    }
}