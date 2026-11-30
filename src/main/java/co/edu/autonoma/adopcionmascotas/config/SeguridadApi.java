package co.edu.autonoma.adopcionmascotas.config;

import static org.springframework.http.HttpMethod.DELETE;
import static org.springframework.http.HttpMethod.GET;
import static org.springframework.http.HttpMethod.POST;
import static org.springframework.security.config.Customizer.withDefaults;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.www.BasicAuthenticationFilter;

@Configuration(proxyBeanMethods = false)
public class SeguridadApi {

    private static final String MASCOTAS = "/api/mascotas";
    private static final String FICHAS = "/api/mascotas/**";

    @Bean
    PasswordEncoder codificador() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    InMemoryUserDetailsManager cuentasDeDemostracion(PasswordEncoder codificador) {
        return new InMemoryUserDetailsManager(
                cuenta("equipo-refugio", "aula-refugio-31", "FUNDACION", codificador),
                cuenta("equipo-adopciones", "aula-adopcion-42", "COORDINADOR", codificador),
                cuenta("mila@example.test", "aula-solicitud-53", "SOLICITANTE", codificador),
                cuenta("admin-refugio", "aula-admin-64", "ADMIN", codificador));
    }

    @Bean
    SecurityFilterChain seguridad(HttpSecurity http) throws Exception {
        return http
                .sessionManagement(sesion -> sesion.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .csrf(AbstractHttpConfigurer::disable)
                .authorizeHttpRequests(acceso -> acceso
                        .requestMatchers("/error").permitAll()
                        .requestMatchers(GET, MASCOTAS, FICHAS).permitAll()
                        .requestMatchers(POST, "/api/solicitudes-adopcion").permitAll()
                        .requestMatchers(DELETE, MASCOTAS, FICHAS).hasRole("ADMIN")
                        .anyRequest().authenticated())
                .httpBasic(withDefaults())
                .addFilterAfter(new CabecerasDeIdentidad(), BasicAuthenticationFilter.class)
                .build();
    }

    private UserDetails cuenta(String usuario, String clave, String rol, PasswordEncoder codificador) {
        return User.withUsername(usuario)
                .password(codificador.encode(clave))
                .roles(rol)
                .build();
    }
}
