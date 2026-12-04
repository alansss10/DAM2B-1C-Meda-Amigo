package cat.institut.dam.contactes

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat

/**
 * Notificacions — el canal i l'avís de «contactes carregats».
 */
object Notificacions {

    private const val CANAL = "contactes_carregats"
    private const val ID_NOTIFICACIO = 1

    /**
     * Crea el canal (Android 8 o superior). Es pot cridar més d'una vegada:
     * si ja existeix, el sistema en conserva la configuració.
     */
    private fun creaCanal(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val canal = NotificationChannel(
            CANAL,
            context.getString(R.string.canal_notificacions),
            NotificationManager.IMPORTANCE_DEFAULT
        )
        context.getSystemService(NotificationManager::class.java)
            .createNotificationChannel(canal)
    }

    /** True si l'app pot mostrar notificacions ara mateix. */
    fun permeses(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            return false
        }
        return NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    /**
     * Mostra la notificació amb el nombre de contactes carregats. Si l'usuari
     * no ha donat permís no fa res: l'app continua funcionant igual.
     */
    @SuppressLint("MissingPermission") // el permís es comprova a permeses()
    fun mostraContactesCarregats(context: Context, quantitat: Int) {
        if (!permeses(context)) return
        creaCanal(context)

        // En tocar la notificació es torna a la llista.
        val obreApp = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context, 0, obreApp, PendingIntent.FLAG_IMMUTABLE
        )

        val notificacio = NotificationCompat.Builder(context, CANAL)
            .setSmallIcon(R.drawable.ic_notificacio)
            .setContentTitle(context.getString(R.string.notificacio_titol))
            .setContentText(context.getString(R.string.notificacio_text, quantitat))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(ID_NOTIFICACIO, notificacio)
        } catch (e: SecurityException) {
            // El permís s'ha retirat just ara: simplement no es notifica.
        }
    }
}
