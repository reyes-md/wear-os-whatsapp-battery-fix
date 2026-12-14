# WhatsApp draining your Wear OS watch battery? Here's a fix

**Wear OS WhatsApp battery fix:** a tiny app that **automatically force-stops WhatsApp on your watch as soon as you leave it**, so it stops draining the battery in the background. No root needed.

Tested on **Samsung Galaxy Watch Ultra** (One UI 8 Watch, Wear OS 6). It should work on other Galaxy Watch models (Watch4, 5, 6, 7, 8) and other Wear OS watches; see [Compatibility](#compatibility).

> Unofficial personal project. Not affiliated with WhatsApp or Meta.
>
> 🇪🇸 [Versión en español más abajo](#en-español).

**[⬇ Download the latest APK](../../releases/latest)**

## The problem: WhatsApp battery drain on Galaxy Watch / Wear OS

On a Galaxy Watch Ultra, the WhatsApp watch app was the **#1 battery drain: 28% of all battery use** over 10 hours, even though it was only opened for a few seconds. According to `dumpsys batterystats`:

- 50 minutes of CPU wakelocks, from 56 background sync jobs (WorkManager)
- 32 MB downloaded over Wi-Fi
- 632 wake-ups from the watch face's "unread messages" complication

**Restricting background usage doesn't work.** Android lifts the restriction every time you open the app, and Google push messages (FCM) keep waking it up anyway.

The only thing that really stops it is **Force stop**: a force-stopped app gets no push messages and runs no jobs until you open it again. But doing that by hand in Settings every time is slow, and a normal app can't force-stop another one without root.

## How it works

- **Auto-close:** an accessibility service detects when you leave WhatsApp for the watch face, the app list or tiles. It then opens WhatsApp's App info screen, taps **Force stop** and **OK**, and takes you back to where you were. The whole thing takes about a second.
- While it works, it covers the screen with the WhatsApp logo (loaded from the installed app). The cover blocks touches, so nothing reaches Settings by accident.
- **It doesn't interrupt you:** if you switch from WhatsApp to another app, or a heads-up notification shows up while you're in WhatsApp, it doesn't close it.
- **Screen off:** if the screen turns off while you're in WhatsApp, it closes it the next time the screen turns on.
- **Open WhatsApp with a button:** the app's launcher activity just opens WhatsApp. You can assign it to a watch button, for example double-press of the Home key.

**WhatsApp notifications keep working:** on Galaxy Watch they are mirrored from your phone by Galaxy Wearable, so they arrive even while the watch app is stopped.

### Privacy

- It doesn't read your messages or the content of other apps.
- When it isn't closing WhatsApp, it only gets notified of which app is on screen (`TYPE_WINDOW_STATE_CHANGED`).
- It only reads the content of WhatsApp's App info screen in Settings, and only while closing it.
- It only taps buttons whose text is exactly "Force stop"/"Detener" and "OK"/"Aceptar", and only confirms if the dialog is asking to force stop.
- It requests no permissions at all (no internet, nothing).

## Install

You need **wireless debugging (ADB over Wi-Fi)** turned on on the watch, and `adb` on your computer.

1. Download `cerrar-whatsapp.apk` from the [latest release](../../releases/latest).
2. Connect to the watch and install:

```bash
adb connect WATCH_IP:PORT
adb install -r cerrar-whatsapp.apk
```

3. Turn on the accessibility service, either on the watch (**Settings → Accessibility → Cerrar WhatsApp**) or with adb:

```bash
adb shell settings put secure enabled_accessibility_services ar.surface.cerrarwa/ar.surface.cerrarwa.Auto
adb shell settings put secure accessibility_enabled 1
```

That's it: leave WhatsApp and it closes by itself.

### Optional: open WhatsApp with a button

The app's icon is hidden from the app list. To assign it to a button, show it for a moment:

```bash
adb shell pm enable ar.surface.cerrarwa/ar.surface.cerrarwa.Lanzador
```

Then on the watch go to **Settings → Advanced features → Customize buttons** (the name may vary by model) and pick **Cerrar WhatsApp** for double-press. After that you can hide it again:

```bash
adb shell pm disable ar.surface.cerrarwa/ar.surface.cerrarwa.Lanzador
```

### Uninstall

```bash
adb uninstall ar.surface.cerrarwa
```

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

### ¿WhatsApp te gasta la batería del reloj? Acá hay un arreglo

Una app mínima para relojes **Wear OS** que **detiene WhatsApp del todo apenas salís de él**, para que deje de gastar batería en segundo plano. No necesita root. Probada en **Galaxy Watch Ultra**.

**[⬇ Descargar el APK](../../releases/latest)**

**El problema:** en un Galaxy Watch Ultra, WhatsApp era lo que más batería gastaba: **28% del consumo** en 10 horas, aunque se usó solo unos segundos. Restringir el segundo plano no sirve, porque Android levanta la restricción cada vez que abrís la app y Google lo sigue despertando con cada mensaje. Lo único que lo frena es **forzar la detención**, y esta app lo hace sola.

**Cómo funciona:**
- Cuando salís de WhatsApp a la carátula, al menú o a los tiles, abre la pantalla de WhatsApp en Ajustes, toca **Detener** y **Aceptar**, y te devuelve adonde estabas. Tarda alrededor de un segundo.
- Mientras tanto tapa la pantalla con el logo de WhatsApp, que bloquea los toques.
- No lo cierra si pasás a otra app, ni si llega una notificación emergente mientras lo usás.
- Las notificaciones siguen llegando, reflejadas desde el teléfono por Galaxy Wearable.
- No lee mensajes ni el contenido de otras apps, y no pide ningún permiso.

**Instalar:** con la depuración inalámbrica activada en el reloj, seguí los pasos de [Install](#install). El servicio también se activa desde el reloj, en **Ajustes → Accesibilidad → Cerrar WhatsApp**.

## License

MIT. See [LICENSE](LICENSE).
