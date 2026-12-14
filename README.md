# Cerrar WhatsApp (Wear OS)

Una app mínima para relojes **Wear OS** que **cierra WhatsApp del todo apenas salís de él**, para que deje de gastar batería en segundo plano.

> Proyecto personal, no oficial. No tiene relación con WhatsApp ni con Meta.

## El problema

En un Galaxy Watch Ultra (One UI 8 Watch, Wear OS 6), la app de WhatsApp para el reloj era lo que más batería gastaba: **28% de todo el consumo** en 10 horas, aunque se usó solo unos segundos. Según `dumpsys batterystats`:

- 50 minutos de procesador despierto, con tareas de sincronización que se repitieron 56 veces
- 32 MB descargados por Wi-Fi
- 632 arranques del servicio de la complicación de "mensajes sin leer" de la carátula

Restringir el segundo plano (`appops RUN_ANY_IN_BACKGROUND ignore` + bucket `restricted`) no alcanza: Android levanta la restricción cada vez que abrís la app, y los mensajes push de Google lo siguen despertando.

Lo único que lo frena de verdad es **forzar la detención**: una app detenida no recibe push ni corre tareas hasta que la abrís de nuevo. Pero hacerlo a mano en Ajustes es lento, y ninguna app normal puede detener a otra sin root.

## Cómo lo resuelve

- **Cierre automático:** un servicio de accesibilidad detecta cuándo salís de WhatsApp hacia la carátula, el menú de apps o los tiles. Ahí abre la pantalla de WhatsApp en Ajustes, toca **Detener** y **Aceptar**, y te devuelve adonde estabas.
- Mientras lo hace, tapa la pantalla con el logo de WhatsApp, que toma de la app instalada. Ese logo bloquea los toques, así que nada llega a Ajustes por accidente.
- **No interrumpe:** si pasás de WhatsApp a otra app, o si llega una notificación emergente mientras lo usás, no lo cierra.
- **Pantalla apagada:** si la pantalla se apaga estando en WhatsApp, lo cierra la próxima vez que la prendas.
- **Abrir WhatsApp:** la actividad `Cerrar` solo abre WhatsApp. Está pensada para asignarla a un botón, por ejemplo a la doble pulsación del botón Inicio.

### Privacidad

- El servicio no lee mensajes ni el contenido de otras apps.
- Fuera del momento del cierre, solo recibe avisos de qué app está en pantalla (`TYPE_WINDOW_STATE_CHANGED`).
- Solo lee el contenido de la pantalla de WhatsApp en Ajustes, y solo durante el cierre.
- Solo toca botones cuyo texto sea exactamente "Detener"/"Force stop" y "Aceptar"/"OK", y confirma solo si la ventana pregunta por forzar el cierre.
- No pide permisos de internet ni de nada más.

## Requisitos

- Reloj Wear OS con depuración inalámbrica (ADB por Wi-Fi). Probado en **Galaxy Watch Ultra (SM-L705F), One UI 8 Watch / Android 16, en español**.
- Busca los botones por su texto. Reconoce los textos en español ("Detener", "Aceptar") y en inglés ("Force stop", "OK"). En otros idiomas o en otras marcas de reloj puede hacer falta agregar los textos en `DETENER` y `ACEPTAR`, en `Auto.java`.
- Para compilar: Linux (Debian/Ubuntu) con las herramientas de Android de los repositorios. No hace falta Gradle ni Android Studio.

## Compilar

```bash
sudo apt install openjdk-17-jdk-headless android-sdk-platform-23 aapt zipalign apksigner dalvik-exchange
./build.sh
```

Genera `cerrar-whatsapp.apk`. La primera vez crea una clave de firma local, `firma.keystore`, que no se sube al repositorio.

## Instalar y activar

Con el reloj conectado por ADB inalámbrico (`adb connect IP:PUERTO`):

```bash
adb install -r cerrar-whatsapp.apk

# Activar el servicio de accesibilidad
adb shell settings put secure enabled_accessibility_services ar.surface.cerrarwa/ar.surface.cerrarwa.Auto
adb shell settings put secure accessibility_enabled 1
```

También se puede activar desde el reloj: **Ajustes → Accesibilidad → Cerrar WhatsApp**.

### Asignar "abrir WhatsApp" a un botón (opcional)

El ícono de la app está oculto en el menú. Para asignarla a un botón, mostralo un momento:

```bash
adb shell pm enable ar.surface.cerrarwa/ar.surface.cerrarwa.Lanzador
```

Después, en el reloj: **Ajustes → Funciones avanzadas → Personalizar botones** (el nombre puede variar según el modelo), elegí la doble pulsación y la app **Cerrar WhatsApp**. Una vez asignado, lo podés volver a ocultar:

```bash
adb shell pm disable ar.surface.cerrarwa/ar.surface.cerrarwa.Lanzador
```

## Desinstalar

```bash
adb uninstall ar.surface.cerrarwa
```

## Limitaciones

- Depende de los textos y de la estructura de la pantalla de Ajustes del reloj. Una actualización del sistema puede cambiarlos.
- Mientras lo usás, WhatsApp gasta igual que siempre: esto solo evita el gasto cuando no lo estás usando.
- Las notificaciones de WhatsApp siguen llegando, reflejadas desde el teléfono por Galaxy Wearable. Lo que no hay mientras está cerrado es sincronización propia del reloj.

## Licencia

MIT. Ver [LICENSE](LICENSE).
