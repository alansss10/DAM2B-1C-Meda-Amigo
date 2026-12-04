package cat.institut.dam.contactes

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.AlarmClock
import android.view.View
import android.widget.Button
import android.widget.CheckBox
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

/**
 * ContacteDetallActivity — la fitxa d'un contacte.
 *
 * Rep només l'id per l'Intent (EXTRA_ID) i busca la resta de dades a
 * [ContactesRepository]. Els sis botons obren altres aplicacions del sistema
 * amb Intents implícits.
 */
class ContacteDetallActivity : AppCompatActivity() {

    companion object {
        /** Clau de l'extra amb l'id del contacte. */
        const val EXTRA_ID = "cat.institut.dam.contactes.EXTRA_ID"

        /** Codi de la petició al selector de fotos. */
        private const val REQUEST_FOTO = 200

        /** Hora de l'alarma: les 9:00. */
        private const val HORA_ALARMA = 9
        private const val MINUTS_ALARMA = 0
    }

    private val filPrincipal = Handler(Looper.getMainLooper())

    private lateinit var contacte: Contacte
    private lateinit var ivFoto: ImageView

    /** True quan es veu una foto triada per l'usuari (no s'ha de trepitjar). */
    private var fotoPropiaVisible = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_detall)
        Finestres.aplica(this, findViewById<View>(R.id.arrel))

        val id = intent.getIntExtra(EXTRA_ID, -1)
        val trobat = ContactesRepository.contacte(id)
        if (trobat == null) {
            // Pot passar si el sistema ha tancat l'app i el repositori és buit.
            Toast.makeText(this, R.string.error_contacte, Toast.LENGTH_LONG).show()
            finish()
            return
        }
        contacte = trobat

        ivFoto = findViewById(R.id.ivFoto)
        ivFoto.clipToOutline = true // retalla la foto amb el cercle del fons

        mostraDades()
        mostraFoto()
        configuraBotons()
    }

    private fun mostraDades() {
        findViewById<TextView>(R.id.tvNom).text = contacte.nom
        findViewById<TextView>(R.id.tvEmail).text = contacte.email
        findViewById<TextView>(R.id.tvTelefon).text = contacte.telefon
        findViewById<TextView>(R.id.tvAdreca).text = contacte.adreçaCompleta
        findViewById<TextView>(R.id.tvWeb).text = contacte.web

        val chkFavorit = findViewById<CheckBox>(R.id.chkFavorit)
        chkFavorit.isChecked = ContactesRepository.esFavorit(contacte.id)
        chkFavorit.setOnCheckedChangeListener { _, marcat ->
            if (marcat != ContactesRepository.esFavorit(contacte.id)) {
                ContactesRepository.alternaFavorit(contacte.id)
            }
        }
    }

    /**
     * Si l'usuari ha triat una foto, es mostra aquesta. Si no, es posa el
     * dibuix per defecte i es baixa l'avatar en un fil de segon pla.
     */
    private fun mostraFoto() {
        val fotoPropia = ContactesRepository.foto(contacte.id)
        if (fotoPropia != null && posaFoto(fotoPropia)) {
            fotoPropiaVisible = true
            return
        }

        ivFoto.setImageResource(R.drawable.ic_contacte)
        val url = contacte.urlAvatar
        Thread {
            val bitmap = ContactesService.baixaImatge(url)
            filPrincipal.post {
                // Si mentrestant s'ha triat una foto de la galeria, no la trepitgem.
                if (bitmap != null && !isDestroyed && !fotoPropiaVisible) {
                    ivFoto.setImageBitmap(bitmap)
                }
            }
        }.start()
    }

    /** Mostra una foto de la galeria. Torna false si ja no es pot llegir. */
    private fun posaFoto(uri: Uri): Boolean = try {
        ivFoto.setImageURI(uri)
        ivFoto.drawable != null
    } catch (e: SecurityException) {
        false
    }

    private fun configuraBotons() {
        findViewById<Button>(R.id.btnTrucar).setOnClickListener {
            obre(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${contacte.telefon}")))
        }

        findViewById<Button>(R.id.btnCorreu).setOnClickListener {
            obre(Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:${contacte.email}")))
        }

        findViewById<Button>(R.id.btnMapa).setOnClickListener {
            val etiqueta = Uri.encode(contacte.nom)
            val posicio = "${contacte.latitud},${contacte.longitud}"
            obre(Intent(Intent.ACTION_VIEW, Uri.parse("geo:$posicio?q=$posicio($etiqueta)")))
        }

        findViewById<Button>(R.id.btnWeb).setOnClickListener {
            // El servidor torna «hildegard.org»: sense esquema, ACTION_VIEW no sap què obrir.
            var web = contacte.web
            if (!web.startsWith("http")) web = "https://$web"
            obre(Intent(Intent.ACTION_VIEW, Uri.parse(web)))
        }

        findViewById<Button>(R.id.btnAlarma).setOnClickListener {
            val alarma = Intent(AlarmClock.ACTION_SET_ALARM).apply {
                putExtra(AlarmClock.EXTRA_HOUR, HORA_ALARMA)
                putExtra(AlarmClock.EXTRA_MINUTES, MINUTS_ALARMA)
                putExtra(AlarmClock.EXTRA_MESSAGE, getString(R.string.alarma_missatge, contacte.nom))
            }
            obre(alarma)
        }

        findViewById<Button>(R.id.btnGaleria).setOnClickListener { triaFoto() }
    }

    /**
     * Llança un Intent implícit. Si cap app no el pot atendre, Android llança
     * ActivityNotFoundException: s'avisa l'usuari en lloc de petar.
     */
    private fun obre(intent: Intent) {
        try {
            startActivity(intent)
        } catch (e: ActivityNotFoundException) {
            Toast.makeText(this, R.string.error_app_no_disponible, Toast.LENGTH_LONG).show()
        } catch (e: SecurityException) {
            // Alguna app de rellotge exigeix un permís que no tenim.
            Toast.makeText(this, R.string.error_app_no_disponible, Toast.LENGTH_LONG).show()
        }
    }

    /** Obre el selector de documents del sistema per triar una imatge. */
    @Suppress("DEPRECATION")
    private fun triaFoto() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "image/*"
            addFlags(
                Intent.FLAG_GRANT_READ_URI_PERMISSION or
                    Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION
            )
        }
        try {
            startActivityForResult(intent, REQUEST_FOTO)
        } catch (e: ActivityNotFoundException) {
            Toast.makeText(this, R.string.error_app_no_disponible, Toast.LENGTH_LONG).show()
        }
    }

    /** Arriba la foto triada: és una URI content://, no un fitxer. */
    @Suppress("DEPRECATION", "OVERRIDE_DEPRECATION")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != REQUEST_FOTO || resultCode != Activity.RESULT_OK) return
        val uri = data?.data ?: return
        try {
            contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        } catch (e: SecurityException) {
            // Alguns selectors no concedeixen un permís persistent.
        }
        ContactesRepository.desaFoto(contacte.id, uri)
        fotoPropiaVisible = posaFoto(uri)
        if (!fotoPropiaVisible) ivFoto.setImageResource(R.drawable.ic_contacte)
    }
}
