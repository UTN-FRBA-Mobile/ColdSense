<p align="center">
  <img src="docs/tienda/grafico-destacado.png" alt="ColdSense: monitoreá tus heladeras desde el celular" width="100%">
</p>

# ColdSense

**Controlá la temperatura de tus heladeras y recibí alertas al instante.**

| | |
|---|---|
| **Categoría** | Herramientas |
| **Clasificación** | Apta para todo público |
| **Requiere** | Android 8.0 o superior |
| **Idiomas** | Español, inglés |
| **Precio** | Gratis |

## Descripción

¿Se cortó la luz en el local? ¿Alguien dejó mal cerrada la cámara de frío? Con **ColdSense** te enterás antes de que se pierda la mercadería.

ColdSense conecta los sensores de temperatura de tus heladeras, freezers y cámaras de frío con tu celular. Ves el estado de todas en una sola pantalla y, si alguna se sale del rango que configuraste o el sensor deja de responder, te llega una notificación al momento, estés donde estés.

Pensada para comercios, restaurantes, laboratorios, farmacias y cualquier lugar donde la cadena de frío importa.

### Qué podés hacer

- 🌡️ **Ver todas tus heladeras de un vistazo.** Temperatura actual y estado de cada una: *Normal*, *En alerta* o *Sin conexión*.
- 🔔 **Recibir alertas push** cuando una heladera se sale del rango o el sensor se desconecta. Avisa una sola vez por problema, sin llenarte de notificaciones.
- 📈 **Revisar el historial** con gráficos de la última hora, 24 horas, 7 días o el último mes, con promedio, máxima y mínima.
- ➕ **Agregar sensores en segundos.** La app busca el sensor y solo tenés que ponerle un nombre y el rango de temperatura.
- ⚙️ **Ajustar los parámetros** de cada heladera: temperatura mínima, máxima y cada cuánto se toma una lectura.
- 👥 **Compartir una heladera con tu equipo.** Invitá a otra persona con su email: le llega la invitación y, si la acepta, ve la heladera y recibe sus alertas.
- 📬 **Tener todo en la campanita.** Alertas e invitaciones quedan guardadas, con un puntito en las que todavía no leíste.
- 🔒 **Entrar con tu huella.** Protegé tu sesión con la biometría del celular.
- 🌙 **Modo claro u oscuro**, en español o en inglés.

Iniciá sesión con tu email o con tu cuenta de Google. Cada usuario ve solo sus heladeras y las que le compartieron.

## Capturas

<table>
  <tr>
    <td><img src="docs/tienda/01-inicio.png" alt="Inicio con todas las heladeras" width="200"></td>
    <td><img src="docs/tienda/02-detalle.png" alt="Detalle de una heladera con el gráfico de temperatura" width="200"></td>
    <td><img src="docs/tienda/03-notificaciones.png" alt="Bandeja de notificaciones con una invitación y una alerta" width="200"></td>
    <td><img src="docs/tienda/04-compartir.png" alt="Compartir una heladera por email" width="200"></td>
  </tr>
</table>

## Novedades de la versión 1.0

- Compartí heladeras con otras personas por email.
- Nueva bandeja de notificaciones en la pantalla de inicio.
- Ingreso con huella digital.
- Barra de navegación renovada.

## Permisos

| Permiso | Para qué se usa |
|---|---|
| Notificaciones | Avisarte cuando una heladera entra en alerta o te invitan a una. |
| Internet y red local | Comunicarse con el servidor que recibe las lecturas de los sensores. |
| Biometría | Entrar con tu huella, solo si lo activás en Configuración. |

---

## Para desarrolladores

El proyecto tiene dos partes:

- [`android/`](android): la app (Kotlin, Jetpack Compose, Retrofit, Firebase Auth y Cloud Messaging, BiometricPrompt).
- [`backend/`](backend): un servidor Spring Boot con los datos en memoria. Cómo correrlo y la lista de endpoints están en [`backend/README.md`](backend/README.md).

Para probar sin cuenta de Firebase, los builds debug aceptan dos usuarios de prueba (contraseña `demo1234`): `demo@coldsense.com` y `demo2@coldsense.com`. El segundo sirve para probar las invitaciones con un solo celular.

Las imágenes de esta página están en [`docs/tienda/`](docs/tienda), con los tamaños que pide Google Play: capturas de 1080 × 1920, gráfico destacado de 1024 × 500 e ícono de 512 × 512.

Licencia [MIT](LICENSE).
