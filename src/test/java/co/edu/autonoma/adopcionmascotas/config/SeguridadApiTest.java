package co.edu.autonoma.adopcionmascotas.config;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import co.edu.autonoma.adopcionmascotas.controller.MascotaController;
import co.edu.autonoma.adopcionmascotas.model.Mascota;
import co.edu.autonoma.adopcionmascotas.repository.MascotaRepository;
import co.edu.autonoma.adopcionmascotas.repository.SolicitudRepository;
import co.edu.autonoma.adopcionmascotas.service.AutorizacionService;
import co.edu.autonoma.adopcionmascotas.service.MascotaService;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

@WebMvcTest(MascotaController.class)
@Import({SeguridadApi.class, MascotaService.class, AutorizacionService.class})
class SeguridadApiTest {

    private static final String CATALOGO = "/api/mascotas";
    private static final long ID_FICHA = 52L;

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private MascotaRepository mascotas;

    @MockitoBean
    private SolicitudRepository solicitudes;

    @Test
    void catalogoSinCredencialesResponde200() throws Exception {
        when(mascotas.findAllByOrderByIdAsc()).thenReturn(List.of(ficha()));

        mvc.perform(get(CATALOGO))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].nombre").value("Zuri"));
    }

    @Test
    void publicacionSinCredencialesResponde401() throws Exception {
        mvc.perform(publicarFicha())
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(mascotas, solicitudes);
    }

    @Test
    void publicacionComoFundacionResponde201() throws Exception {
        when(mascotas.save(any(Mascota.class))).thenAnswer(invocacion -> {
            Mascota creada = invocacion.getArgument(0);
            ReflectionTestUtils.setField(creada, "id", ID_FICHA);
            return creada;
        });

        mvc.perform(publicarFicha().headers(basic("equipo-refugio", "aula-refugio-31")))
                .andExpect(status().isCreated())
                .andExpect(header().string(HttpHeaders.LOCATION, CATALOGO + "/" + ID_FICHA))
                .andExpect(jsonPath("$.nombre").value("Zuri"))
                .andExpect(jsonPath("$.estado").value("DISPONIBLE"));
    }

    @Test
    void eliminacionComoFundacionResponde403() throws Exception {
        mvc.perform(delete(CATALOGO + "/{id}", ID_FICHA)
                        .headers(basic("equipo-refugio", "aula-refugio-31")))
                .andExpect(status().isForbidden());

        verifyNoInteractions(mascotas, solicitudes);
    }

    @Test
    void eliminacionComoAdminResponde204() throws Exception {
        Mascota existente = ficha();
        when(mascotas.findById(ID_FICHA)).thenReturn(Optional.of(existente));

        mvc.perform(delete(CATALOGO + "/{id}", ID_FICHA)
                        .headers(basic("admin-refugio", "aula-admin-64")))
                .andExpect(status().isNoContent());

        verify(mascotas).delete(existente);
    }

    @Test
    void publicacionConClaveErradaResponde401() throws Exception {
        mvc.perform(publicarFicha().headers(basic("equipo-refugio", "incorrecta")))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(mascotas, solicitudes);
    }

    private MockHttpServletRequestBuilder publicarFicha() {
        return post(CATALOGO)
                .contentType(APPLICATION_JSON)
                .content("""
                        {"nombre":"Zuri","especie":"Gata"}
                        """);
    }

    private HttpHeaders basic(String usuario, String contrasena) {
        HttpHeaders cabeceras = new HttpHeaders();
        cabeceras.setBasicAuth(usuario, contrasena);
        return cabeceras;
    }

    private Mascota ficha() {
        Mascota mascota = Mascota.builder().nombre("Zuri").especie("Gata").build();
        ReflectionTestUtils.setField(mascota, "id", ID_FICHA);
        return mascota;
    }
}
