# WhatsApp draining your Wear OS watch battery? Here's a fix

**Wear OS WhatsApp battery fix:** a tiny app that **automatically force-stops WhatsApp on your watch as soon as you leave it**, so it stops draining the battery in the background. No root needed.

Tested on **Samsung Galaxy Watch Ultra** (One UI 8 Watch, Wear OS 6). It should work on other Galaxy Watch models (Watch4 to Watch8) and other Wear OS watches; see [Compatibility](#compatibility).

> Unofficial personal project. Not affiliated with WhatsApp or Meta.
>
> **[Versión en español más abajo](#en-español)**

**[⬇ Download the latest APK](../../releases/latest)**

<p align="center">
  <img src="docs/battery-usage.svg" alt="Battery used by app: WhatsApp 13.7 mAh (28%), Google Play services 4.0 mAh, system 1.6 mAh, every other app under 0.3 mAh" width="720">
</p>

## The problem: WhatsApp battery drain on Galaxy Watch / Wear OS

On a Galaxy Watch Ultra, the WhatsApp watch app was the **#1 battery drain: 28% of all battery use** over 10 hours, even though it was only opened for about 10 seconds. According to `dumpsys batterystats`:

- 50 minutes of CPU wakelocks, from 56 background sync jobs (WorkManager)
- 32 MB downloaded over Wi-Fi
- 632 wake-ups from the watch face's "unread messages" complication

**Restricting background usage doesn't work.** Android lifts the restriction every time you open the app, and Google push messages (FCM) keep waking it up anyway.

The only thing that really stops it is **Force stop**: a force-stopped app gets no push messages and runs no jobs until you open it again. But doing that by hand in Settings every time is slow, and a normal app can't force-stop another one without root.

## How it works

<img src="docs/closing-screen.png" alt="The closing screen: the WhatsApp logo on black" width="200" align="right">

1. You use WhatsApp as usual.
2. When you leave it (to the watch face, the app list or tiles), the **WhatsApp logo shows on a black screen for about a second**.
3. During that second the app opens WhatsApp's App info screen behind the logo, taps **Force stop** and **OK**, and takes you back to where you were.
4. WhatsApp is now stopped: **no background battery drain** until you open it again.

Good to know:

- **WhatsApp notifications keep working.** On Galaxy Watch they're mirrored from your phone by Galaxy Wearable, so they arrive even while the watch app is stopped.
- **It doesn't interrupt you.** If you switch from WhatsApp to another app, or a heads-up notification shows up while you're in WhatsApp, it doesn't close it.
- **Screen off:** if the screen turns off while you're in WhatsApp, it closes it the next time the screen turns on.
- **Next time you open WhatsApp** it starts from scratch, so it takes a moment longer to open.
- The logo screen **blocks touches**, so nothing reaches Settings by accident.
- The app has **no icon and no screens**: there's nothing to open. It just works in the background.

## Install

### 1. Turn on wireless debugging on the watch

On the watch: **Settings → About watch → Software → tap "Software version" 5 times** to unlock Developer options. Then **Settings → Developer options → turn on ADB debugging and Wireless debugging**. Note the IP address and port it shows.

### 2. Install the APK (pick one)

**Option A: phone only, no computer**

1. On your Android phone, install **[Bugjaeger](https://play.google.com/store/apps/details?id=eu.sisik.hackendebug)** or **[Wear Installer 2](https://play.google.com/store/apps/details?id=org.freepoc.wearinstaller2)** from Google Play.
2. Download `cerrar-whatsapp.apk` from the [latest release](../../releases/latest) on your phone.
3. Use that app to connect to the watch (IP and port from step 1) and install the APK.

**Option B: from a computer with `adb`**

1. Download `cerrar-whatsapp.apk` from the [latest release](../../releases/latest).
2. Run:

```bash
adb connect WATCH_IP:PORT
adb install -r cerrar-whatsapp.apk
```

### 3. Turn on the accessibility service

On the watch: **Settings → Accessibility → Installed apps → Close WhatsApp → turn on**, and accept the warning. (With `adb`, see [System settings it changes](#system-settings-it-changes).)

<p align="center">
  <img src="docs/accessibility-steps.png" alt="Settings, then Accessibility, then Installed apps, then Close WhatsApp (watch in Spanish)" width="720">
  <br><sub>Settings → Accessibility → Installed apps → Close WhatsApp (screenshots from a watch set to Spanish)</sub>
</p>

That's it. You can turn wireless debugging off again.

### Optional: open WhatsApp with a button

The app can also open WhatsApp from a watch button (for example, double-press of the Home key). Its icon is hidden, so show it for a moment:

```bash
adb shell pm enable ar.surface.cerrarwa/ar.surface.cerrarwa.Lanzador
```

Then on the watch go to **Settings → Advanced features → Customize buttons** (the name may vary by model) and pick **Close WhatsApp** for double-press. Then hide the icon again:

```bash
adb shell pm disable ar.surface.cerrarwa/ar.surface.cerrarwa.Lanzador
```

## Uninstall

On the watch: **Settings → Apps → Close WhatsApp → Uninstall**. Since the app has no icon, that's the only place it shows up. Or with adb: `adb uninstall ar.surface.cerrarwa`.

## Privacy

- It doesn't read your messages or the content of other apps.
- When it isn't closing WhatsApp, it only gets notified of which app is on screen.
- It only reads the content of WhatsApp's App info screen in Settings, and only while closing it.
- It only taps buttons whose text is exactly "Force stop"/"Detener" and "OK"/"Aceptar", and only confirms if the dialog is asking to force stop.
- It requests no permissions at all (no internet, nothing).

## Accessibility service details

Everything the app does goes through one accessibility service, `Auto` ([`Auto.java`](src/ar/surface/cerrarwa/Auto.java), config in [`accesibilidad.xml`](res/xml/accesibilidad.xml)):

| Setting | Value | Why |
|---|---|---|
| Event types (idle) | `typeWindowStateChanged` only | To know which app is on screen. No other events while idle, so it barely uses battery. |
| Event types (while closing) | adds `typeWindowContentChanged` | Switched on at runtime with `setServiceInfo()` only while it's closing WhatsApp, to follow the Settings screen as it scrolls and the dialog appears. Switched off right after. |
| `canRetrieveWindowContent` | `true` | To find the "Force stop" and "OK" buttons on WhatsApp's App info screen. Its code only reads windows from the Settings app. |
| `flagRetrieveInteractiveWindows` | on | To check whether WhatsApp is still on screen (for example under a notification) before closing it. It only looks at each window's package name. |
| `packageNames` | not set (all apps) | Needed to tell "left WhatsApp for the watch face" apart from "switched to another app". It only uses the package name of the app on screen. |
| Feedback type | `feedbackGeneric` | It doesn't speak or vibrate. |
| Overlay | `TYPE_ACCESSIBILITY_OVERLAY` | The black screen with the WhatsApp logo. Accessibility services can draw it without the "display over other apps" permission. It blocks touches. |
| Global actions | `BACK`, `HOME` | To leave Settings and go back to where you were. |

### System settings it changes

Turning the service on (from the watch's Accessibility menu or with adb) changes only these two settings:

| Setting | Value |
|---|---|
| `secure enabled_accessibility_services` | `ar.surface.cerrarwa/ar.surface.cerrarwa.Auto` |
| `secure accessibility_enabled` | `1` |

To turn it on with adb:

```bash
adb shell settings put secure enabled_accessibility_services ar.surface.cerrarwa/ar.surface.cerrarwa.Auto
adb shell settings put secure accessibility_enabled 1
```

> ⚠️ `settings put` **replaces** the list of enabled accessibility services. If you already use another one (TalkBack, for example), turn this one on from the watch's Accessibility menu instead.

The app itself never changes any system setting. To turn it off, use **Settings → Accessibility** on the watch.

## Compatibility

- Tested: **Galaxy Watch Ultra (SM-L705F), One UI 8 Watch / Android 16, Spanish UI**.
- It finds the buttons by their text. It knows English ("Force stop", "OK") and Spanish ("Detener", "Aceptar"). For other languages or other watch brands you may need to add the texts to `DETENER` and `ACEPTAR` in [`Auto.java`](src/ar/surface/cerrarwa/Auto.java). Pull requests are welcome.
- If it works (or doesn't) on your watch, please open an issue with your model and language.

## Build from source

No Gradle or Android Studio needed, just the Android tools from the Debian/Ubuntu repositories:

```bash
sudo apt install openjdk-17-jdk-headless android-sdk-platform-23 aapt zipalign apksigner dalvik-exchange
./build.sh
```

It produces `cerrar-whatsapp.apk`. The first run creates a local signing key, `firma.keystore`, which is never committed.

## Limitations

- It depends on the text and layout of the watch's Settings screen; a system update could change them.
- While you're using WhatsApp, it drains battery as usual. This only stops the drain while you're not using it.

---

## En español

### ¿WhatsApp te gasta la batería del reloj Wear OS? Acá hay un arreglo

Una app mínima que **detiene WhatsApp en el reloj apenas salís de él**, para que deje de gastar batería en segundo plano. No necesita root. Probada en **Samsung Galaxy Watch Ultra** (One UI 8 Watch, Wear OS 6); debería funcionar en otros Galaxy Watch (del Watch4 al Watch8) y otros relojes Wear OS.

> Proyecto personal, no oficial. Sin relación con WhatsApp ni con Meta.

**[⬇ Descargar el APK](../../releases/latest)**

### El problema

En un Galaxy Watch Ultra, WhatsApp era lo que más batería gastaba: **28% del consumo total** en 10 horas, aunque se abrió solo unos 10 segundos (ver el gráfico de arriba). Según `dumpsys batterystats`:

- 50 minutos de procesador despierto, por 56 tareas de sincronización en segundo plano
- 32 MB descargados por Wi-Fi
- 632 arranques por la complicación de "mensajes sin leer" de la carátula

**Restringir el segundo plano no sirve:** Android levanta la restricción cada vez que abrís la app, y Google lo sigue despertando con cada mensaje. Lo único que lo frena es **forzar la detención**: una app detenida no recibe mensajes push ni corre tareas hasta que la abrís. Hacerlo a mano cada vez es lento, y una app normal no puede detener a otra sin root.

### Cómo funciona

1. Usás WhatsApp normalmente.
2. Cuando salís (a la carátula, al menú de apps o a los tiles), aparece **el logo de WhatsApp sobre fondo negro durante alrededor de un segundo**.
3. En ese segundo, detrás del logo, la app abre la pantalla de WhatsApp en Ajustes, toca **Detener** y **Aceptar**, y te devuelve adonde estabas.
4. WhatsApp queda detenido: **no gasta batería en segundo plano** hasta que lo vuelvas a abrir.

Para tener en cuenta:

- **Las notificaciones de WhatsApp siguen llegando:** en Galaxy Watch las refleja el teléfono con Galaxy Wearable, aunque la app del reloj esté detenida.
- **No te interrumpe:** si pasás de WhatsApp a otra app, o te llega una notificación emergente mientras lo usás, no lo cierra.
- **Pantalla apagada:** si se apaga estando en WhatsApp, lo cierra la próxima vez que prendas la pantalla.
- **La próxima vez que abras WhatsApp** arranca de cero, así que tarda un poco más en abrir.
- La pantalla del logo **bloquea los toques**, así que nada llega a Ajustes por accidente.
- La app **no tiene ícono ni pantallas**: no hay nada que abrir, trabaja sola.

### Instalación

**1. Activá la depuración inalámbrica en el reloj.** En el reloj: **Ajustes → Acerca del reloj → Software → tocá 5 veces "Versión de software"** para desbloquear las Opciones de desarrollador. Después **Ajustes → Opciones de desarrollador → activá Depuración ADB y Depuración inalámbrica**, y anotá la IP y el puerto que aparecen.

**2. Instalá el APK** (elegí una opción):

- **Opción A, solo con el teléfono:** instalá **[Bugjaeger](https://play.google.com/store/apps/details?id=eu.sisik.hackendebug)** o **[Wear Installer 2](https://play.google.com/store/apps/details?id=org.freepoc.wearinstaller2)** desde Google Play, bajá `cerrar-whatsapp.apk` desde la [última versión](../../releases/latest) en el teléfono, y con esa app conectate al reloj (IP y puerto del paso 1) e instalá el APK.
- **Opción B, con una computadora con `adb`:** bajá el APK y corré:

  ```bash
  adb connect IP_DEL_RELOJ:PUERTO
  adb install -r cerrar-whatsapp.apk
  ```

**3. Activá el servicio de accesibilidad.** En el reloj: **Ajustes → Accesibilidad → Apps instaladas → Close WhatsApp → activar**, y aceptá el aviso.

<p align="center"><img src="docs/accessibility-steps.png" alt="Ajustes, Accesibilidad, Apps instaladas, Close WhatsApp" width="720"></p>

Listo. Ya podés apagar la depuración inalámbrica.

**Opcional, abrir WhatsApp con un botón:** la app también puede abrir WhatsApp desde un botón del reloj (por ejemplo, la doble pulsación de Inicio). Los pasos están en [Optional: open WhatsApp with a button](#optional-open-whatsapp-with-a-button).

### Desinstalar

En el reloj: **Ajustes → Aplicaciones → Close WhatsApp → Desinstalar**. Como no tiene ícono, es el único lugar donde aparece.

### Privacidad

- No lee tus mensajes ni el contenido de otras apps.
- Cuando no está cerrando WhatsApp, solo se entera de qué app está en pantalla.
- Solo lee la pantalla de WhatsApp en Ajustes, y solo mientras lo cierra.
- Solo toca botones que dicen exactamente "Detener"/"Force stop" y "Aceptar"/"OK", y confirma solo si la ventana pregunta por forzar el cierre.
- No pide ningún permiso (ni internet ni nada).

### Detalle del servicio de accesibilidad

| Ajuste | Valor | Para qué |
|---|---|---|
| Eventos (en reposo) | solo `typeWindowStateChanged` | Para saber qué app está en pantalla. En reposo no recibe nada más, así que casi no gasta batería. |
| Eventos (mientras cierra) | suma `typeWindowContentChanged` | Se activa con `setServiceInfo()` solo mientras cierra WhatsApp, para seguir la pantalla de Ajustes mientras baja y aparece la confirmación. Se desactiva enseguida. |
| `canRetrieveWindowContent` | `true` | Para encontrar los botones "Detener" y "Aceptar" en la pantalla de WhatsApp. Su código solo lee ventanas de la app Ajustes. |
| `flagRetrieveInteractiveWindows` | activado | Para comprobar si WhatsApp sigue en pantalla (por ejemplo, debajo de una notificación) antes de cerrarlo. Solo mira el nombre de paquete de cada ventana. |
| `packageNames` | sin definir (todas las apps) | Para distinguir "saliste de WhatsApp a la carátula" de "pasaste a otra app". Solo usa el nombre de paquete de la app en pantalla. |
| Tipo de respuesta | `feedbackGeneric` | No habla ni vibra. |
| Capa encima de la pantalla | `TYPE_ACCESSIBILITY_OVERLAY` | La pantalla negra con el logo. Los servicios de accesibilidad la pueden mostrar sin el permiso de "mostrar sobre otras apps". Bloquea los toques. |
| Acciones globales | `BACK`, `HOME` | Para salir de Ajustes y volver adonde estabas. |

**Ajustes del sistema que cambia:** activar el servicio (desde el menú de Accesibilidad del reloj o con adb) cambia solo `secure enabled_accessibility_services` (a `ar.surface.cerrarwa/ar.surface.cerrarwa.Auto`) y `secure accessibility_enabled` (a `1`). Los comandos de adb están en [System settings it changes](#system-settings-it-changes). Ojo: `settings put` **reemplaza** la lista de servicios de accesibilidad; si ya usás otro (por ejemplo TalkBack), activalo desde el menú del reloj. La app en sí nunca cambia ningún ajuste del sistema.

### Compatibilidad y limitaciones

- Probada en **Galaxy Watch Ultra (SM-L705F), One UI 8 Watch / Android 16, en español**.
- Busca los botones por su texto: reconoce español ("Detener", "Aceptar") e inglés ("Force stop", "OK"). En otros idiomas o marcas puede hacer falta agregar los textos en `DETENER` y `ACEPTAR`, en [`Auto.java`](src/ar/surface/cerrarwa/Auto.java).
- Depende de cómo se ve la pantalla de Ajustes del reloj; una actualización del sistema la puede cambiar.
- Mientras usás WhatsApp, gasta igual que siempre: esto solo evita el gasto cuando no lo usás.
- Si te funciona (o no) en tu reloj, abrí un *issue* con tu modelo e idioma.

## License

MIT. See [LICENSE](LICENSE).
