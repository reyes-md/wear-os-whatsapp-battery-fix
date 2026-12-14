# Wear OS WhatsApp battery fix

**Is WhatsApp draining your Wear OS watch battery?** This tiny app **force-stops WhatsApp automatically as soon as you leave it**, so it can't keep running in the background. No root needed.

> Unofficial project. Not affiliated with WhatsApp or Meta. · **[Español más abajo](#en-español)**

**[⬇ Download the APK](../../releases/latest)**

## Why

The WhatsApp watch app keeps syncing in the background even when you barely use it, and it can easily become one of the biggest battery drains on the watch. Restricting its background usage doesn't help much: the restriction is lifted every time you open the app, and push messages keep waking it up.

**Force stop** is what really stops it: a force-stopped app does nothing until you open it again. This app does that for you, automatically.

## How it works

<img src="docs/closing-screen.png" alt="The WhatsApp logo on a black screen" width="160" align="right">

- Use WhatsApp as usual.
- When you leave it, the WhatsApp logo shows for about a second while the app force-stops it in Settings, then you're back where you were.
- Notifications keep arriving from your phone.
- It doesn't close WhatsApp if you just switch to another app or get a notification while using it.
- The app has no icon or screens. It just works in the background.

## Install

1. **Install the APK on your watch** with your preferred method: for example [Wear Installer 2](https://play.google.com/store/apps/details?id=org.freepoc.wearinstaller2) or [Bugjaeger](https://play.google.com/store/apps/details?id=eu.sisik.hackendebug) from your phone, or `adb install` from a computer.
2. **Turn on the service** on the watch: **Settings → Accessibility → Installed apps → Close WhatsApp**.

<p align="center">
  <img src="docs/accessibility-steps.png" alt="Settings → Accessibility → Installed apps → Close WhatsApp" width="640">
</p>

That's it. To uninstall: **Settings → Apps → Close WhatsApp → Uninstall**.

## Privacy

It uses an accessibility service only to see which app is on screen and to tap **Force stop** and **OK** on WhatsApp's App info screen. It doesn't read your messages, doesn't access other apps' content and requests no permissions (not even internet).

<details>
<summary>Accessibility service details</summary>

| Setting | Why |
|---|---|
| `typeWindowStateChanged` events | To know when you leave WhatsApp. |
| `typeWindowContentChanged` events (only while closing) | To follow the Settings screen until WhatsApp is stopped. |
| `canRetrieveWindowContent` | To find the Force stop and OK buttons. Only Settings is read. |
| `flagRetrieveInteractiveWindows` | To check whether WhatsApp is still on screen. |
| Accessibility overlay | The logo screen; it also blocks accidental taps. |
| `BACK` / `HOME` actions | To return you to where you were. |

Turning the service on only changes the system's list of enabled accessibility services.
</details>

## Compatibility

Tested on a Samsung Galaxy Watch (One UI 8 Watch / Wear OS 6). It should work on other Wear OS watches. It finds the buttons by their text, in English and Spanish; other languages may need their texts added in [`Auto.java`](src/ar/surface/cerrarwa/Auto.java). Issues and pull requests are welcome.

## Build

```bash
sudo apt install openjdk-17-jdk-headless android-sdk-platform-23 aapt zipalign apksigner dalvik-exchange
./build.sh
```

---

## En español

**¿WhatsApp te gasta la batería del reloj Wear OS?** Esta app mínima **detiene WhatsApp automáticamente apenas salís de él**, para que no siga funcionando en segundo plano. No necesita root.

**[⬇ Descargar el APK](../../releases/latest)**

### Por qué

La app de WhatsApp del reloj sigue sincronizando en segundo plano aunque casi no la uses, y puede ser de lo que más batería gasta. Restringir el segundo plano no alcanza: la restricción se levanta cada vez que abrís la app, y los mensajes la siguen despertando. Lo que de verdad la frena es **forzar la detención**, y esta app lo hace sola.

### Cómo funciona

- Usás WhatsApp normalmente.
- Cuando salís, aparece el logo de WhatsApp alrededor de un segundo mientras la app lo detiene en Ajustes, y volvés adonde estabas.
- Las notificaciones siguen llegando desde el teléfono.
- No lo cierra si pasás a otra app o te llega una notificación mientras lo usás.
- La app no tiene ícono ni pantallas: trabaja sola.

### Instalación

1. **Instalá el APK en el reloj** con el método que prefieras: por ejemplo Wear Installer 2 o Bugjaeger desde el teléfono, o `adb install` desde una computadora.
2. **Activá el servicio** en el reloj: **Ajustes → Accesibilidad → Apps instaladas → Close WhatsApp**.

Para desinstalarla: **Ajustes → Aplicaciones → Close WhatsApp → Desinstalar**.

### Privacidad

Usa un servicio de accesibilidad solo para saber qué app está en pantalla y tocar **Detener** y **Aceptar** en la pantalla de WhatsApp de Ajustes. No lee tus mensajes, no accede al contenido de otras apps y no pide ningún permiso (ni siquiera internet).

## License

MIT. See [LICENSE](LICENSE).
