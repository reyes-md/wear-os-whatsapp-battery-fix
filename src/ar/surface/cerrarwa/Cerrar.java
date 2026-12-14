package ar.surface.cerrarwa;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.widget.Toast;

/**
 * Doble toque de Inicio: abre WhatsApp (o lo trae al frente si ya estaba abierto).
 * El cierre lo hace solo el servicio Auto cuando salís de WhatsApp.
 */
public class Cerrar extends Activity {
    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        try {
            Intent abrir = getPackageManager().getLaunchIntentForPackage(Auto.OBJETIVO);
            if (abrir != null) {
                abrir.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(abrir);
            } else {
                Toast.makeText(this, "WhatsApp no está instalado", Toast.LENGTH_LONG).show();
            }
        } catch (Exception e) {
            Toast.makeText(this, "No se pudo abrir WhatsApp", Toast.LENGTH_LONG).show();
        }
        finish();
    }
}
