package ar.surface.cerrarwa;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.AccessibilityServiceInfo;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.ApplicationInfo;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;
import android.provider.Settings;
import android.util.DisplayMetrics;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import android.view.accessibility.AccessibilityWindowInfo;
import android.widget.FrameLayout;
import java.util.List;

/**
 * Cierra WhatsApp del todo (Ajustes → Detener → Aceptar) tapando la pantalla con su logo.
 * Se dispara solo, apenas salís de WhatsApp hacia la carátula, el menú de apps o los tiles.
 * (El doble toque de Inicio, actividad Cerrar, solo abre WhatsApp.)
 */
public class Auto extends AccessibilityService {
    static final String OBJETIVO = "com.whatsapp";
    private static final String SISTEMA = "com.samsung.android.wearable.sysui";
    private static final String AJUSTES = "com.google.android.apps.wearable.settings";
    private static final long VENTANA_MS = 10000;
    private static final long GRACIA_MS = 100;   // primera mirada tras salir de WhatsApp
    private static final long REINTENTO_MS = 100; // si WhatsApp todavía figura en pantalla, volver a mirar
    private static final int REINTENTOS = 5;      // hasta ~0,6 s en total
    private static final long PAUSA_MS = 90;
    private static final String[] DETENER = {"Detener", "Forzar detención", "Force stop", "Stop"};
    private static final String[] ACEPTAR = {"Aceptar", "OK", "Detener", "Force stop"};
    private static final String[] DIALOGO = {"forzar", "force", "detener"};

    private static volatile Auto instancia;
    private static volatile long armadoHasta = 0;
    private static volatile int etapa = 2; // 0: buscar Detener, 1: confirmar, 2: inactivo
    private static volatile int scrolls = 0;
    private static volatile long ultimaAccion = 0;
    private static volatile long vistoDeshabilitado = 0;
    private static volatile boolean volverAtras = false; // auto: volver adonde estabas; manual: carátula

    private boolean enWhatsApp = false;   // WhatsApp fue la última app en pantalla
    private boolean pendiente = false;    // salió de WhatsApp con la pantalla apagada
    private int intentos = 0;            // miradas hechas desde que salió de WhatsApp

    private final Handler h = new Handler(Looper.getMainLooper());
    private FrameLayout tapa;
    private final Runnable vencer = new Runnable() { public void run() { ocultar(); modoReposo(); etapa = 2; } };
    private final Runnable reintentar = new Runnable() { public void run() { revisar(); } };
    private final Runnable cierreAuto = new Runnable() { public void run() { intentarCierreAuto(); } };

    private final BroadcastReceiver pantalla = new BroadcastReceiver() {
        @Override
        public void onReceive(Context c, Intent i) {
            if (Intent.ACTION_SCREEN_ON.equals(i.getAction()) && pendiente) {
                intentos = 0;
                h.removeCallbacks(cierreAuto);
                h.postDelayed(cierreAuto, 1200);
            }
        }
    };

    @Override
    protected void onServiceConnected() {
        instancia = this;
        IntentFilter f = new IntentFilter(Intent.ACTION_SCREEN_ON);
        registerReceiver(pantalla, f);
        modoReposo();
    }

    @Override
    public void onDestroy() {
        instancia = null;
        try { unregisterReceiver(pantalla); } catch (Exception e) { }
        ocultar();
        super.onDestroy();
    }

    // ---------- modos del servicio (qué eventos recibe) ----------

    private void modoReposo() { tipos(AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED); }

    private void modoCierre() {
        tipos(AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED | AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED);
    }

    private void tipos(int t) {
        try {
            AccessibilityServiceInfo i = getServiceInfo();
            if (i != null && i.eventTypes != t) { i.eventTypes = t; setServiceInfo(i); }
        } catch (Exception e) { }
    }

    // ---------- inicio del cierre ----------

    /** Lo llama Cerrar (doble toque) antes de abrir Ajustes. */
    static void armar() {
        volverAtras = false;
        preparar();
        final Auto a = instancia;
        if (a != null) a.h.post(new Runnable() { public void run() { a.modoCierre(); a.mostrar(); } });
    }

    private static void preparar() {
        etapa = 0; scrolls = 0; ultimaAccion = 0; vistoDeshabilitado = 0;
        armadoHasta = System.currentTimeMillis() + VENTANA_MS;
    }

    private boolean detenido() {
        try {
            ApplicationInfo ai = getPackageManager().getApplicationInfo(OBJETIVO, 0);
            return (ai.flags & ApplicationInfo.FLAG_STOPPED) != 0;
        } catch (Exception e) {
            return true;
        }
    }

    /** true si alguna ventana de app en pantalla es de WhatsApp. */
    private boolean whatsAppEnPantalla() {
        try {
            List<AccessibilityWindowInfo> ws = getWindows();
            if (ws == null) return false;
            for (AccessibilityWindowInfo w : ws) {
                if (w.getType() != AccessibilityWindowInfo.TYPE_APPLICATION) continue;
                AccessibilityNodeInfo r = w.getRoot();
                if (r != null && OBJETIVO.contentEquals(r.getPackageName() == null ? "" : r.getPackageName())) return true;
            }
        } catch (Exception e) { }
        return false;
    }

    private void intentarCierreAuto() {
        if (etapa != 2) return; // ya hay un cierre en curso
        PowerManager pm = (PowerManager) getSystemService(POWER_SERVICE);
        if (pm != null && !pm.isInteractive()) { pendiente = true; return; } // se hace al prender la pantalla
        pendiente = false;
        if (detenido()) return;
        if (whatsAppEnPantalla()) {
            // Puede ser la animación de salida todavía en curso: volver a mirar en un momento.
            if (++intentos <= REINTENTOS) { h.removeCallbacks(cierreAuto); h.postDelayed(cierreAuto, REINTENTO_MS); }
            else enWhatsApp = true; // de verdad seguís en WhatsApp (p. ej. una notificación encima)
            return;
        }
        AccessibilityNodeInfo r = getRootInActiveWindow();
        CharSequence pkg = r == null ? null : r.getPackageName();
        if (pkg != null && !SISTEMA.contentEquals(pkg)) return; // estás usando otra app: no interrumpir
        volverAtras = true;
        preparar();
        modoCierre();
        mostrar();
        Intent i = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + OBJETIVO));
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK | Intent.FLAG_ACTIVITY_NO_ANIMATION);
        try { startActivity(i); } catch (Exception e) { ocultar(); modoReposo(); etapa = 2; }
    }

    // ---------- tapa con el logo ----------

    /** Ícono de WhatsApp en la mayor resolución disponible. */
    private Drawable icono() {
        try {
            ApplicationInfo ai = getPackageManager().getApplicationInfo(OBJETIVO, 0);
            if (ai.icon != 0) {
                return getPackageManager().getResourcesForApplication(ai)
                        .getDrawableForDensity(ai.icon, DisplayMetrics.DENSITY_XXXHIGH, null);
            }
            return getPackageManager().getApplicationIcon(ai);
        } catch (Exception e) {
            return null;
        }
    }

    private void mostrar() {
        if (tapa == null) {
            tapa = new FrameLayout(this);
            tapa.setBackgroundColor(Color.BLACK);
            tapa.setClickable(true); // absorbe los toques: nada llega a la pantalla de Ajustes de abajo
            final Drawable d = icono();
            if (d != null) {
                // Se dibuja directo al tamaño final (sin reescalar un bitmap) para que el vector quede nítido.
                View iv = new View(this) {
                    @Override
                    protected void onDraw(Canvas c) {
                        d.setBounds(0, 0, getWidth(), getHeight());
                        d.draw(c);
                    }
                };
                int lado = (int) (Math.min(getResources().getDisplayMetrics().widthPixels,
                        getResources().getDisplayMetrics().heightPixels) * (121f / 480f)); // mismo tamaño que el ícono en la lista de apps
                tapa.addView(iv, new FrameLayout.LayoutParams(lado, lado, Gravity.CENTER));
            }
            WindowManager.LayoutParams p = new WindowManager.LayoutParams(
                    WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT,
                    WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                            | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                    PixelFormat.OPAQUE);
            try {
                ((WindowManager) getSystemService(WINDOW_SERVICE)).addView(tapa, p);
            } catch (Exception e) {
                tapa = null;
                return;
            }
        }
        h.removeCallbacks(vencer);
        h.postDelayed(vencer, VENTANA_MS);
    }

    private void ocultar() {
        h.removeCallbacks(vencer);
        if (tapa != null) {
            try { ((WindowManager) getSystemService(WINDOW_SERVICE)).removeView(tapa); } catch (Exception e) { }
            tapa = null;
        }
    }

    private void terminar() {
        armadoHasta = 0; etapa = 2; enWhatsApp = false;
        h.removeCallbacks(reintentar);
        modoReposo();
        if (volverAtras) {
            salirDeAjustes(3); // cierra Ajustes y vuelve adonde estabas
        } else {
            performGlobalAction(GLOBAL_ACTION_HOME);
            h.postDelayed(new Runnable() { public void run() { ocultar(); } }, 350);
        }
    }

    /** Toca Atrás hasta que Ajustes deje de estar en pantalla (máximo n veces) y recién ahí saca el logo. */
    private void salirDeAjustes(final int n) {
        performGlobalAction(GLOBAL_ACTION_BACK);
        h.postDelayed(new Runnable() { public void run() {
            AccessibilityNodeInfo r = getRootInActiveWindow();
            boolean sigue = r != null && r.getPackageName() != null && AJUSTES.contentEquals(r.getPackageName());
            if (sigue && n > 1) salirDeAjustes(n - 1);
            else if (sigue) { performGlobalAction(GLOBAL_ACTION_HOME); h.postDelayed(new Runnable() { public void run() { ocultar(); } }, 350); }
            else ocultar();
        }}, 300);
    }

    // ---------- eventos ----------

    @Override
    public void onAccessibilityEvent(AccessibilityEvent e) {
        if (etapa != 2) { revisar(); return; }
        if (e == null || e.getEventType() != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return;
        CharSequence p = e.getPackageName();
        if (p == null) return;
        String pkg = p.toString();
        if (OBJETIVO.equals(pkg)) {
            enWhatsApp = true;
            pendiente = false;
            h.removeCallbacks(cierreAuto);
        } else if (SISTEMA.equals(pkg)) {
            if (enWhatsApp) {
                enWhatsApp = false;
                intentos = 0;
                h.removeCallbacks(cierreAuto);
                h.postDelayed(cierreAuto, GRACIA_MS);
            }
        } else if (!AJUSTES.equals(pkg) && !getPackageName().equals(pkg)) {
            // pasaste a otra app: no cerrar
            enWhatsApp = false;
            pendiente = false;
            h.removeCallbacks(cierreAuto);
        }
    }

    private void revisar() {
        long ahora = System.currentTimeMillis();
        if (ahora > armadoHasta || etapa == 2) return;
        long falta = PAUSA_MS - (ahora - ultimaAccion);
        if (falta > 0) { // en vez de descartar el evento, revisar apenas termine la pausa
            h.removeCallbacks(reintentar);
            h.postDelayed(reintentar, falta);
            return;
        }
        AccessibilityNodeInfo raiz = getRootInActiveWindow();
        if (raiz == null || raiz.getPackageName() == null || !AJUSTES.contentEquals(raiz.getPackageName())) return;

        if (etapa == 1) {
            if (!contiene(raiz, DIALOGO)) return;
            AccessibilityNodeInfo ok = buscarExacto(raiz, ACEPTAR, true);
            if (ok != null && clic(ok)) terminar();
            return;
        }

        AccessibilityNodeInfo det = buscarExacto(raiz, DETENER, false);
        if (det != null) {
            AccessibilityNodeInfo b = clicable(det);
            if (b == null || !b.isEnabled()) {
                // Puede estar desactivado un instante mientras carga: esperar antes de darlo por cerrado.
                if (vistoDeshabilitado == 0) vistoDeshabilitado = ahora;
                if (ahora - vistoDeshabilitado >= 600) terminar();
                else { h.removeCallbacks(reintentar); h.postDelayed(reintentar, 150); }
            } else if (b.performAction(AccessibilityNodeInfo.ACTION_CLICK)) {
                etapa = 1; ultimaAccion = ahora;
                h.postDelayed(reintentar, PAUSA_MS + 60);
            }
            return;
        }
        if (scrolls < 12) {
            AccessibilityNodeInfo s = desplazable(raiz);
            if (s != null && s.performAction(AccessibilityNodeInfo.ACTION_SCROLL_FORWARD)) {
                scrolls++; ultimaAccion = ahora;
                h.postDelayed(reintentar, PAUSA_MS + 60);
            }
        }
    }

    // ---------- utilidades ----------

    private static String texto(AccessibilityNodeInfo n) {
        CharSequence c = n.getText();
        if (c == null) c = n.getContentDescription();
        return c == null ? null : c.toString().trim();
    }

    /** Busca un nodo cuyo texto sea exactamente uno de los dados, en ese orden de preferencia. */
    private static AccessibilityNodeInfo buscarExacto(AccessibilityNodeInfo raiz, String[] textos, boolean soloClicables) {
        for (String t : textos) {
            List<AccessibilityNodeInfo> l = raiz.findAccessibilityNodeInfosByText(t);
            if (l == null) continue;
            for (AccessibilityNodeInfo n : l) {
                String x = texto(n);
                if (x != null && x.equalsIgnoreCase(t)) {
                    if (!soloClicables || clicable(n) != null) return n;
                }
            }
        }
        return null;
    }

    private static boolean contiene(AccessibilityNodeInfo n, String[] partes) {
        if (n == null) return false;
        String x = texto(n);
        if (x != null) {
            String l = x.toLowerCase();
            for (String p : partes) if (l.contains(p) && !l.equals(p)) return true;
        }
        for (int i = 0; i < n.getChildCount(); i++) if (contiene(n.getChild(i), partes)) return true;
        return false;
    }

    private static AccessibilityNodeInfo clicable(AccessibilityNodeInfo n) {
        for (int i = 0; n != null && i < 4; i++, n = n.getParent()) if (n.isClickable()) return n;
        return null;
    }

    private static boolean clic(AccessibilityNodeInfo n) {
        AccessibilityNodeInfo c = clicable(n);
        return c != null && c.performAction(AccessibilityNodeInfo.ACTION_CLICK);
    }

    private static AccessibilityNodeInfo desplazable(AccessibilityNodeInfo n) {
        if (n == null) return null;
        if (n.isScrollable()) return n;
        for (int i = 0; i < n.getChildCount(); i++) {
            AccessibilityNodeInfo r = desplazable(n.getChild(i));
            if (r != null) return r;
        }
        return null;
    }

    @Override
    public void onInterrupt() { }
}
