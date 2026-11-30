package co.edu.autonoma.adopcionmascotas.taller.prestamos;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

@ExtendWith(MockitoExtension.class)
class PrestamoServiceTest {

    @Mock
    private PrestamoRepository repositorio;

    @InjectMocks
    private PrestamoService servicio;

    @Test
    void actualizarGuardaElCodigoYEstadoNuevos() {
        Prestamo anterior = new Prestamo(8L, "BICI-06", Estado.ACTIVO);
        Prestamo actualizado = new Prestamo(8L, "BICI-32", Estado.FINALIZADO);
        when(repositorio.buscar(8L)).thenReturn(Optional.of(anterior));
        when(repositorio.guardar(actualizado)).thenReturn(actualizado);

        Ficha respuesta = servicio.actualizar(8L, "BICI-32", Estado.FINALIZADO);

        assertThat(respuesta).isEqualTo(new Ficha("BICI-32", Estado.FINALIZADO));
        verify(repositorio).guardar(actualizado);
    }

    @Test
    void actualizarUnPrestamoAusenteResponde404SinGuardar() {
        when(repositorio.buscar(31L)).thenReturn(Optional.empty());

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> servicio.actualizar(31L, "BICI-32", Estado.FINALIZADO));

        assertThat(error.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        verify(repositorio, never()).guardar(any());
    }

    @Test
    void filtrarPrestamosActivosMuestraLosDosCodigos() {
        when(repositorio.buscarPorEstado(Estado.ACTIVO)).thenReturn(List.of(
                new Prestamo(8L, "BICI-06", Estado.ACTIVO),
                new Prestamo(12L, "BICI-28", Estado.ACTIVO)));

        List<Ficha> respuesta = servicio.listarPorEstado(Estado.ACTIVO);

        assertThat(respuesta).extracting(Ficha::codigo).containsExactly("BICI-06", "BICI-28");
        assertThat(respuesta).extracting(Ficha::estado).containsOnly(Estado.ACTIVO);
    }

    // el ejemplo de la guia vive en las pruebas porque el backend solo gestiona adopciones
    enum Estado {
        ACTIVO, FINALIZADO
    }

    record Prestamo(long id, String codigo, Estado estado) {
    }

    record Ficha(String codigo, Estado estado) {
        static Ficha desde(Prestamo prestamo) {
            return new Ficha(prestamo.codigo(), prestamo.estado());
        }
    }

    interface PrestamoRepository {
        Optional<Prestamo> buscar(long id);

        Prestamo guardar(Prestamo prestamo);

        List<Prestamo> buscarPorEstado(Estado estado);
    }

    static class PrestamoService {
        private final PrestamoRepository repositorio;

        PrestamoService(PrestamoRepository repositorio) {
            this.repositorio = repositorio;
        }

        Ficha actualizar(long id, String codigo, Estado estado) {
            Prestamo anterior = repositorio.buscar(id)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Préstamo inexistente"));
            return Ficha.desde(repositorio.guardar(new Prestamo(anterior.id(), codigo, estado)));
        }

        List<Ficha> listarPorEstado(Estado estado) {
            return repositorio.buscarPorEstado(estado).stream().map(Ficha::desde).toList();
        }
    }
}
