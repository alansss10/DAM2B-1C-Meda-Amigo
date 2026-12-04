package cat.institut.dam.contactes

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import org.json.JSONArray
import java.net.HttpURLConnection
import java.net.URL

/**
 * ContactesService — d'on surten les dades.
 *
 * Totes les funcions que fan xarxa (`desDeXarxa`, `baixaImatge`) són
 * bloquejants: s'han de cridar SEMPRE des d'un fil de segon pla, mai des del
 * fil principal.
 */
object ContactesService {

    const val URL_CONTACTES = "https://jsonplaceholder.typicode.com/users"

    /** Fitxer amb la còpia local, dins de app/src/main/assets/. */
    private const val FITXER_LOCAL = "contactes.json"

    /** Espera màxima (ms) per connectar i per rebre dades. */
    private const val TEMPS_MAXIM = 8000

    /**
     * Fa la petició HTTP GET i torna la llista de contactes.
     * Llança una excepció si no hi ha xarxa o el servidor no respon 200.
     */
    fun desDeXarxa(): List<Contacte> {
        val connexio = URL(URL_CONTACTES).openConnection() as HttpURLConnection
        try {
            connexio.requestMethod = "GET"
            connexio.connectTimeout = TEMPS_MAXIM
            connexio.readTimeout = TEMPS_MAXIM
            connexio.setRequestProperty("Accept", "application/json")

            if (connexio.responseCode != HttpURLConnection.HTTP_OK) {
                throw IllegalStateException("El servidor ha respost amb ${connexio.responseCode}")
            }

            val text = connexio.inputStream.bufferedReader().use { it.readText() }
            return parseja(text)
        } finally {
            connexio.disconnect()
        }
    }

    /** Llegeix la còpia local `assets/contactes.json`. */
    fun desDeRecurs(context: Context): List<Contacte> {
        val text = context.assets.open(FITXER_LOCAL).bufferedReader().use { it.readText() }
        return parseja(text)
    }

    /** Converteix el text JSON (un array d'objectes) en una llista de contactes. */
    fun parseja(text: String): List<Contacte> {
        val array = JSONArray(text)
        val contactes = mutableListOf<Contacte>()
        for (i in 0 until array.length()) {
            contactes.add(Contacte.desDeJson(array.getJSONObject(i)))
        }
        return contactes
    }

    /** Baixa una imatge i la torna com a Bitmap, o null si alguna cosa falla. */
    fun baixaImatge(url: String): Bitmap? {
        var connexio: HttpURLConnection? = null
        return try {
            connexio = URL(url).openConnection() as HttpURLConnection
            connexio.connectTimeout = TEMPS_MAXIM
            connexio.readTimeout = TEMPS_MAXIM
            if (connexio.responseCode != HttpURLConnection.HTTP_OK) {
                null
            } else {
                connexio.inputStream.use { BitmapFactory.decodeStream(it) }
            }
        } catch (e: Exception) {
            null
        } finally {
            connexio?.disconnect()
        }
    }
}
