# ColdSense Backend (mock)

Backend Spring Boot con datos en memoria (sin base de datos). Todos los endpoints requieren un ID token válido de Firebase Authentication.
Cada usuario tiene sus propias heladeras (con sus sensores y lecturas) y recibe solo las alertas de ellas.

## Requisitos
- Java 17 o superior
- Maven 3.9+

## Correr

El backend usa Firebase Admin para verificar los tokens. Descargá una clave de cuenta de servicio desde **Firebase Console → Project settings → Service accounts** y guardala fuera del repositorio. No uses `google-services.json` para el backend ni subas la clave de servicio a Git.

Configurá la ruta de la clave y ejecutá:

```bash
export GOOGLE_APPLICATION_CREDENTIALS="/ruta/segura/firebase-service-account.json"
export FIREBASE_PROJECT_ID="coldsense-159a5"
mvn spring-boot:run
```

Queda escuchando en http://localhost:8080.

**Ojo con el proyecto:** la clave y `FIREBASE_PROJECT_ID` tienen que ser del mismo proyecto que la app instalada.
Los builds **debug** usan `android/app/src/debug/google-services.json` (`coldsense-49974`) y los **release**
`android/app/google-services.json` (`coldsense-159a5`). Si no coinciden, todo responde 401 y el log del backend dice
`incorrect "aud" (audience) claim`.

### Modo demo (sin credenciales)
Si no configurás `GOOGLE_APPLICATION_CREDENTIALS`, el backend arranca igual en **modo demo** (lo avisa en el log):
solo acepta llamadas desde esta PC (el emulador cuenta como esta PC) y no manda push. Sirve para probar la app
con el usuario mock de los builds debug (`demo@coldsense.com` / `demo1234`) sin cuenta de Firebase.
Como no se pueden verificar tokens, en modo demo las llamadas **sin** token desde esta PC son del usuario demo, y las
llamadas **con** token (un usuario real, por ejemplo que entró con Google) se rechazan con 401, para que no vea las
heladeras de ejemplo del demo:

```bash
mvn spring-boot:run
```

Desde un celular físico el modo demo no sirve: sus llamadas no vienen de esta PC y se rechazan.

La app obtiene un ID token de Firebase después del registro o inicio de sesión y lo manda como `Authorization: Bearer <token>` en cada llamada. El servidor verifica firma, vencimiento y proyecto antes de atender el endpoint.

## Usuarios
Cada heladera es del usuario que la creó (su `uid` de Firebase). El dueño no viaja en el JSON: la app recibe lo mismo que antes.
- `GET /heladeras` devuelve solo las del usuario. La heladera de otro usuario responde **404**, como si no existiera
  (ver, editar, borrar o pedir sus lecturas).
- Un sensor encontrado en `POST /dispositivos/busqueda` solo lo puede vincular el usuario que hizo la búsqueda.
- Cada celular registrado para las push es del usuario que tiene la sesión abierta en él. Si en ese celular entra otro
  usuario, al abrir el Home pasa a recibir las alertas del nuevo.
- Las llamadas **sin** token desde esta PC son del **usuario demo** (el mock de los builds debug, que corre en el emulador).
  Las heladeras de ejemplo son suyas; un usuario nuevo de Firebase arranca sin heladeras.

La URL HTTP actual sirve solo para desarrollo local. Como el ID token es una credencial de acceso, al publicar el backend debe usarse HTTPS.

## Simulador de sensores
Abrí **http://localhost:8080** en el navegador. Hay un panel por heladera para mandar lecturas como si fueran
del sensor: mové la aguja (o escribí un valor) y tocá **Enviar lectura**, o usá los botones rápidos
(**En rango**, **Sobre el máximo**, **Desconectar sensor**). El registro de la derecha muestra qué hizo el bridge
con cada lectura (si mandó la push o por qué no). Es una página estática en `src/main/resources/static/index.html`.

El simulador hace de bridge: muestra las heladeras de **todos** los usuarios, cada una con el email de su dueño, y la
push de cada heladera le llega solo a los celulares de su dueño. Usa sus propios endpoints (`/simulador/...`), que
solo funcionan desde esta PC: desde otra máquina (un celular en la red) o detrás de un proxy responden **403**, aunque
se mande un token válido. No tiene login, así que hay que abrirlo como `localhost`, no con la IP de la PC.

## Endpoints
| Método | Ruta | Descripción |
|---|---|---|
| GET | /heladeras | Lista las del usuario |
| GET | /heladeras/{id} | Una heladera |
| GET | /heladeras/{id}/lecturas?limit=5 | Últimas lecturas (más nueva primero) |
| POST | /heladeras | Crea una heladera (con `numeroSerie` vincula un sensor encontrado) |
| PUT | /heladeras/{id} | Modifica nombre/límites/intervalo |
| PUT | /heladeras/{id}/parametros | Modifica límites e intervalo |
| PUT | /heladeras/{id}/temperatura | Simula lectura del sensor de una heladera del usuario |
| DELETE | /heladeras/{id} | Elimina la heladera y su historial |
| POST | /dispositivos/busqueda | Busca sensores nuevos (tarda ~3 s y siempre encuentra uno) |
| POST | /notificaciones/registro | Registra un celular (su `fid` de Firebase) para recibir las alertas del usuario |
| DELETE | /notificaciones/registro/{fid} | Da de baja un celular (la app lo llama al cerrar sesión) |
| GET | /notificaciones/estado | Si las push están activas y cuántos celulares tiene registrados el usuario |
| GET | /simulador/heladeras | Las heladeras de todos los usuarios, con su dueño (solo desde esta PC) |
| PUT | /simulador/heladeras/{id}/temperatura | Lectura del sensor de cualquier heladera (solo desde esta PC) |
| GET | /simulador/notificaciones | Si las push están activas y cuántos celulares hay en total (solo desde esta PC) |

## Push notifications (Firebase)
Cuando una lectura deja una heladera **en alerta** o **sin conexión**, el backend les avisa con
Firebase Cloud Messaging a los celulares registrados de su dueño (la app se registra sola al abrir el Home).
Avisa solo cuando cambia el estado: si ya estaba en alerta, una nueva lectura fuera de rango no vuelve a avisar.

Las push usan la misma cuenta de servicio configurada para Firebase Admin en la sección anterior.
La cuenta debe pertenecer al mismo proyecto que usa Android y `FIREBASE_PROJECT_ID` (por defecto
`coldsense-159a5`). No hace falta una segunda copia de las credenciales.

## Ejemplos

Para probar con `curl`, exportá antes un ID token vigente obtenido desde un usuario autenticado en Firebase.
Las llamadas sin token desde esta PC son del usuario demo (el dueño de las heladeras de ejemplo):

```bash
curl http://localhost:8080/heladeras \
  -H "Authorization: Bearer $FIREBASE_ID_TOKEN"
curl "http://localhost:8080/heladeras/1/lecturas?limit=5" \
  -H "Authorization: Bearer $FIREBASE_ID_TOKEN"

curl -X POST http://localhost:8080/heladeras \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer $FIREBASE_ID_TOKEN" \
  -d '{"nombre":"Heladera Bar","temperaturaMinima":2.0,"temperaturaMaxima":6.0}'

# Agregar un sensor como en la app: buscar y crear la heladera con su número de serie
# (las dos llamadas tienen que ser del mismo usuario; acá, el demo)
curl -X POST http://localhost:8080/dispositivos/busqueda
curl -X POST http://localhost:8080/heladeras \
  -H "Content-Type: application/json" \
  -d '{"nombre":"Heladera Bar","temperaturaMinima":2.0,"temperaturaMaxima":6.0,"numeroSerie":"CS-4F2A"}'

curl -X PUT http://localhost:8080/heladeras/1/parametros \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer $FIREBASE_ID_TOKEN" \
  -d '{"temperaturaMinima":2,"temperaturaMaxima":8,"intervaloLecturaMinutos":10}'

# Poner una heladera en alerta como el simulador, sea de quien sea (manda la push a su dueño)
curl -X PUT http://localhost:8080/simulador/heladeras/1/temperatura \
  -H "Content-Type: application/json" \
  -d '{"temperatura": 9.5}'

# Simular desconexión de una heladera tuya (manda la push)
curl -X PUT http://localhost:8080/heladeras/1/temperatura \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer $FIREBASE_ID_TOKEN" \
  -d '{"temperatura": null}'

curl -X DELETE http://localhost:8080/heladeras/5 \
  -H "Authorization: Bearer $FIREBASE_ID_TOKEN"
```
