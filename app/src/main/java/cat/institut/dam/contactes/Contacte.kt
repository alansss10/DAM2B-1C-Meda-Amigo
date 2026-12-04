package cat.institut.dam.contactes

import android.net.Uri
import org.json.JSONObject

/**
 * Contacte — el model de dades de l'aplicació.
 *
 * És una `data class`: el compilador genera el constructor, `equals`,
 * `hashCode`, `toString` i `copy()`. Cada propietat correspon a un camp del
 * JSON que torna el servidor (o el fitxer local `assets/contactes.json`).
 */
data class Contacte(
    val id: Int,
    val nom: String,
    val username: String,
    val email: String,
    val telefon: String,
    val web: String,
    val carrer: String,
    val ciutat: String,
    val codiPostal: String,
    val latitud: Double,
    val longitud: Double
) {

    /** Inicials de fins a dues paraules del nom: «Marta Ferrer» → «MF». */
    val inicials: String
        get() = nom.split(" ")
            .filter { it.isNotBlank() }
            .take(2)
            .joinToString("") { it.first().uppercase() }

    /** Carrer, ciutat i codi postal en una sola línia (sense camps buits). */
    val adreçaCompleta: String
        get() = listOf(carrer, ciutat, codiPostal)
            .filter { it.isNotBlank() }
            .joinToString(", ")

    /** Adreça de la imatge de l'avatar del contacte. */
    val urlAvatar: String
        get() = "https://i.pravatar.cc/300?u=${Uri.encode(username)}"

    companion object {

        /**
         * Converteix un objecte del JSON en un [Contacte].
         *
         * Els camps obligatoris (id i nom) es llegeixen amb `getXxx`, que
         * llança una excepció si no hi són; la resta amb `optXxx`, que torna
         * un valor per defecte. Les coordenades arriben com a text ("41.38")
         * i es converteixen a Double.
         */
        fun desDeJson(json: JSONObject): Contacte {
            val adreça = json.getJSONObject("address")
            val geo = adreça.getJSONObject("geo")
            return Contacte(
                id = json.getInt("id"),
                nom = json.getString("name"),
                username = json.optString("username"),
                email = json.optString("email"),
                telefon = json.optString("phone"),
                web = json.optString("website"),
                carrer = adreça.optString("street"),
                ciutat = adreça.optString("city"),
                codiPostal = adreça.optString("zipcode"),
                latitud = geo.optString("lat").toDoubleOrNull() ?: 0.0,
                longitud = geo.optString("lng").toDoubleOrNull() ?: 0.0
            )
        }
    }
}
