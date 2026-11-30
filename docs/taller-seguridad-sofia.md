# Taller de Spring Security

## Reglas de acceso

| Operación | Acceso | Motivo |
|---|---|---|
| Consultar el catálogo y las fichas | Público | Cualquiera puede conocer las mascotas |
| Enviar una solicitud de adopción | Público | Se puede iniciar una solicitud sin cuenta |
| Publicar o modificar fichas | Fundación y administración autenticadas | El personal de la fundación mantiene el catálogo |
| Consultar el listado y revisar solicitudes | Fundación, coordinación y administración autenticadas | El personal gestiona las adopciones |
| Consultar o retirar una solicitud propia | Solicitante autenticado | El correo de la cuenta determina la titularidad |
| Borrar una ficha del catálogo | Solo `ADMIN` | Una eliminación puede quitar una ficha publicada |

También pueden consultar el detalle de una solicitud la fundación, coordinación y administración. El retiro queda reservado al solicitante titular antes de que empiece la revisión.

## Cuentas locales

| Usuario | Clave de demostración | Rol de Spring |
|---|---|---|
| `equipo-refugio` | `aula-refugio-31` | `FUNDACION` |
| `equipo-adopciones` | `aula-adopcion-42` | `COORDINADOR` |
| `mila@example.test` | `aula-solicitud-53` | `SOLICITANTE` |
| `admin-refugio` | `aula-admin-64` | `ADMIN` |

## Demostración

Importa la [colección de Postman](seguridad-sofia.postman_collection.json) y ejecuta las peticiones en orden contra la API local. Las pruebas de borrado toman el identificador de la ficha temporal creada en el paso 3.

| Caso | Petición y contexto | Resultado esperado |
|---|---|---|
| 1 | GET de mascotas sin credenciales | 200 |
| 2 | POST de mascota sin credenciales | 401 |
| 3 | POST de mascota como fundación | 201 |
| 4 | DELETE de la ficha como fundación | 403 |
| 5 | DELETE de la ficha como administración | 204 |
| 6 | POST de mascota con clave incorrecta | 401 |

`SeguridadApiTest` comprueba estos seis casos mediante MockMvc con repositorios simulados.

## Preguntas de reflexión

1. Borrar una ficha es la operación más sensible del catálogo. Spring Security exige el rol `ADMIN` antes de que la petición llegue al controlador. La regla de negocio que conserva fichas con solicitudes sigue aplicándose.
2. La cadena de filtros autentica la cuenta, aplica las reglas por ruta y pone su identidad a disposición de los controladores existentes. El servicio de adopciones conserva sus verificaciones de permisos y titularidad.
3. Un 401 indica que faltan credenciales válidas. Un 403 indica que la cuenta está autenticada pero carece del permiso requerido.

### BCrypt, JWT y HTTPS

- BCrypt conserva en el hash la sal y el costo. Spring usa esos parámetros para comprobar la contraseña presentada. La sal aleatoria hace que dos hashes de la misma contraseña puedan ser distintos.
- En el JWT de la guía, el sujeto es `ana` y el rol es `USUARIO`. `sub` identifica al sujeto, `iat` señala la emisión y `exp` marca el vencimiento. Modificar el rol invalida la firma. El contenido del token se puede leer, así que las contraseñas y demás secretos quedan fuera.
- HTTP Basic codifica las credenciales en Base64. HTTPS cifra el transporte. TLS combina mecanismos asimétricos para autenticar o acordar claves y cifrado simétrico para proteger los datos de la sesión.
