package co.edu.autonoma.adopcionmascotas.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import co.edu.autonoma.adopcionmascotas.dto.MascotaRequest;
import co.edu.autonoma.adopcionmascotas.dto.MascotaResponse;
import co.edu.autonoma.adopcionmascotas.exception.ApiException;
import co.edu.autonoma.adopcionmascotas.model.EstadoMascota;
import co.edu.autonoma.adopcionmascotas.model.Mascota;
import co.edu.autonoma.adopcionmascotas.model.Rol;
import co.edu.autonoma.adopcionmascotas.repository.MascotaRepository;
import co.edu.autonoma.adopcionmascotas.repository.SolicitudRepository;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class MascotaServiceTallerTest {

    private static final Identidad FUNDACION = new Identidad(Rol.FUNDACION, "Refugio Bosque");

    @Mock
    private MascotaRepository mascotas;

    @Mock
    private SolicitudRepository solicitudes;

    private MascotaService servicio;

    @BeforeEach
    void prepararServicio() {
        servicio = new MascotaService(mascotas, solicitudes, new AutorizacionService());
    }

    @Test
    void reemplazarFichaAdoptadaActualizaDescripcionYConservaEstado() {
        Mascota existente = ficha(18L, "Lino", EstadoMascota.ADOPTADA);
        existente.setRaza("Criolla");
        when(mascotas.findById(18L)).thenReturn(Optional.of(existente));
        MascotaRequest cambios = new MascotaRequest("  Lino  ", "Perro", null, "  Sociable  ", null);

        MascotaResponse respuesta = servicio.reemplazar(FUNDACION, 18L, cambios);

        assertThat(respuesta.getId()).isEqualTo(18L);
        assertThat(respuesta.getNombre()).isEqualTo("Lino");
        assertThat(respuesta.getDescripcion()).isEqualTo("Sociable");
        assertThat(respuesta.getRaza()).isNull();
        assertThat(existente.getDescripcion()).isEqualTo("Sociable");
        assertThat(respuesta.getEstado()).isEqualTo(EstadoMascota.ADOPTADA);
    }

    @Test
    void reemplazarFichaAusenteResponde404YSigueSinGuardados() {
        when(mascotas.findById(99L)).thenReturn(Optional.empty());
        MascotaRequest cambios = new MascotaRequest("Tilo", "Perro", null, null, null);

        ApiException error = assertThrows(ApiException.class,
                () -> servicio.reemplazar(FUNDACION, 99L, cambios));

        assertThat(error.getEstado()).isEqualTo(HttpStatus.NOT_FOUND);
        verify(mascotas, never()).save(any());
    }

    @Test
    void listaFiltradaDevuelveAmbasFichasEnElOrdenDelRepositorio() {
        EstadoMascota disponible = EstadoMascota.DISPONIBLE;
        when(mascotas.findByEstadoOrderByIdAsc(disponible))
                .thenReturn(List.of(ficha(4L, "Tilo", disponible), ficha(7L, "Lino", disponible)));

        List<MascotaResponse> resultado = servicio.listar(disponible);

        assertThat(resultado).extracting(MascotaResponse::getNombre).containsExactly("Tilo", "Lino");
        assertThat(resultado).extracting(MascotaResponse::getEstado).containsOnly(disponible);
        verify(mascotas, never()).findAllByOrderByIdAsc();
    }

    @Test
    void fichaNuevaSeGuardaDisponibleYOmiteLaDescripcionVacia() {
        when(mascotas.save(any(Mascota.class))).thenAnswer(invocacion -> invocacion.getArgument(0));
        MascotaRequest nueva = new MascotaRequest("  Olivo ", "Gato", null, "  ", null);

        MascotaResponse publicada = servicio.crear(FUNDACION, nueva);

        ArgumentCaptor<Mascota> registro = ArgumentCaptor.forClass(Mascota.class);
        verify(mascotas).save(registro.capture());
        assertThat(registro.getValue().getEstado()).isEqualTo(EstadoMascota.DISPONIBLE);
        assertThat(registro.getValue().getNombre()).isEqualTo("Olivo");
        assertThat(publicada.getDescripcion()).isNull();
    }

    private Mascota ficha(long id, String nombre, EstadoMascota estado) {
        Mascota mascota = Mascota.builder().nombre(nombre).especie("Perro").build();
        ReflectionTestUtils.setField(mascota, "id", id);
        mascota.setEstado(estado);
        return mascota;
    }
}
