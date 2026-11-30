package co.edu.autonoma.adopcionmascotas.config;

import static co.edu.autonoma.adopcionmascotas.service.AutorizacionService.CABECERA_ROL;
import static co.edu.autonoma.adopcionmascotas.service.AutorizacionService.CABECERA_USUARIO;

import co.edu.autonoma.adopcionmascotas.model.Rol;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Collections;
import java.util.Enumeration;
import java.util.List;
import java.util.Map;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

final class CabecerasDeIdentidad extends OncePerRequestFilter {

    private static final Map<String, Rol> ROLES = Map.of(
            "ROLE_FUNDACION", Rol.FUNDACION,
            "ROLE_COORDINADOR", Rol.COORDINADOR,
            "ROLE_SOLICITANTE", Rol.SOLICITANTE,
            "ROLE_ADMIN", Rol.FUNDACION);

    @Override
    protected void doFilterInternal(
            HttpServletRequest solicitud, HttpServletResponse respuesta, FilterChain cadena)
            throws ServletException, IOException {
        var cuenta = SecurityContextHolder.getContext().getAuthentication();
        if (cuenta == null || !cuenta.isAuthenticated() || cuenta instanceof AnonymousAuthenticationToken) {
            cadena.doFilter(solicitud, respuesta);
            return;
        }

        // los controladores reciben la identidad que ya autentico Spring
        var rol = cuenta.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .filter(ROLES::containsKey)
                .map(ROLES::get)
                .findFirst();
        if (rol.isEmpty()) {
            respuesta.setStatus(HttpServletResponse.SC_FORBIDDEN);
            return;
        }

        cadena.doFilter(new SolicitudIdentificada(solicitud, rol.get(), cuenta.getName()), respuesta);
    }

    private static final class SolicitudIdentificada extends HttpServletRequestWrapper {

        private final Rol rol;
        private final String usuario;

        private SolicitudIdentificada(HttpServletRequest solicitud, Rol rol, String usuario) {
            super(solicitud);
            this.rol = rol;
            this.usuario = usuario;
        }

        @Override
        public String getHeader(String nombre) {
            if (esCabeceraDeIdentidad(nombre)) {
                return CABECERA_ROL.equalsIgnoreCase(nombre) ? rol.name() : usuario;
            }
            return super.getHeader(nombre);
        }

        @Override
        public Enumeration<String> getHeaders(String nombre) {
            if (esCabeceraDeIdentidad(nombre)) {
                return Collections.enumeration(List.of(getHeader(nombre)));
            }
            return super.getHeaders(nombre);
        }

        @Override
        public Enumeration<String> getHeaderNames() {
            var nombres = Collections.list(super.getHeaderNames());
            nombres.removeIf(SolicitudIdentificada::esCabeceraDeIdentidad);
            nombres.add(CABECERA_ROL);
            nombres.add(CABECERA_USUARIO);
            return Collections.enumeration(nombres);
        }

        private static boolean esCabeceraDeIdentidad(String nombre) {
            return CABECERA_ROL.equalsIgnoreCase(nombre) || CABECERA_USUARIO.equalsIgnoreCase(nombre);
        }
    }
}
