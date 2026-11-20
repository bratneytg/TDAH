# Chispa ✨

App Android que te da **4 ideas de negocio al día** y te avisa con una notificación cada vez que hay una nueva.

| Hora  | Tipo de idea |
|-------|--------------|
| 09:00 | App o servicio web |
| 14:00 | App o servicio web |
| 19:00 | App o servicio web |
| 22:00 | Naturaleza diversa (servicio local, producto físico, evento, contenido…) |

Cada idea incluye: qué es, el problema real que resuelve, cómo gana dinero, un primer paso concreto para validarla esta semana, el esfuerzo estimado y un ángulo extra para diferenciarte.

## Funciones

- **Hoy**: las 4 ideas del día (las que aún no han llegado aparecen bloqueadas con la hora) y los días anteriores.
- **Guardar**: botón en cada idea y también en la propia notificación (acción «Guardar idea»).
- **Guardadas**: tu lista de ideas favoritas.
- **Notificaciones** a las 9:00, 14:00, 19:00 y 22:00 con alarmas exactas; se reprograman solas al reiniciar el móvil o cambiar la hora/zona horaria.
- **Ajustes**: estado de permisos, horario, ayuda con la optimización de batería y botón de notificación de prueba.
- Tema claro y oscuro automático.

## Instalar en el móvil

1. En el móvil, abre la pestaña **Releases** de este repositorio y descarga `Chispa.apk` de la release «Chispa · última versión».
2. Ábrelo y, si Android lo pide, permite instalar apps desde esa fuente.
3. Abre Chispa y acepta el permiso de notificaciones.

El APK se compila solo con GitHub Actions en cada cambio en `main` (también puedes descargarlo desde la pestaña **Actions** → último workflow → *Artifacts*).
Todas las versiones usan la misma clave de firma incluida en `keystore/`, así que se pueden instalar unas encima de otras sin perder tus ideas guardadas.

## Compilar en local

Necesitas Android Studio (o JDK 17 + Android SDK 35):

```bash
./gradlew assembleRelease
# APK en app/build/outputs/apk/release/app-release.apk
```

## Cómo funciona por dentro

- `IdeaBank.kt`: banco de ideas escritas a mano (42 de app/web y 30 diversas). Se reparten como una baraja: no se repite ninguna hasta agotarlas todas. **Para añadir tus propias ideas basta con añadir más `Seed(...)` a las listas.**
- `IdeaStore.kt`: guarda ideas y favoritas (SharedPreferences + JSON).
- `AlarmScheduler.kt` / `IdeaReceiver.kt` / `IdeaEngine.kt`: alarmas exactas, creación de la idea de cada hueco y notificación.
- `Notifier.kt`: canal y notificaciones (con botón «Guardar idea»).
- `ui/`: interfaz con Jetpack Compose y Material 3.

Las ideas se generan **en el propio móvil, sin internet ni claves de API**. Si más adelante quieres ideas generadas por una IA en tiempo real, solo habría que cambiar `IdeaStore.ensure` para pedirlas a un servicio.

## Notas

- La clave de firma de `keystore/` es de uso personal y está en el repositorio a propósito (para poder actualizar la app). No sirve para publicar en Google Play.
- En algunos móviles (Xiaomi, Huawei, Samsung, Oppo…) conviene quitar a Chispa de la optimización de batería para que las alarmas no se retrasen (hay un acceso directo en *Ajustes*).
