package cat.institut.dam.contactes

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.widget.doAfterTextChanged
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView

/**
 * MainActivity — la llista de contactes.
 *
 * Carrega els contactes (de la xarxa o, si no n'hi ha, de la còpia local),
 * els desa a [ContactesRepository], els mostra en un RecyclerView que es pot
 * filtrar amb el cercador i obre la fitxa en prémer una fila.
 */
class MainActivity : AppCompatActivity() {

    companion object {
        /** Codi de la petició de permís de notificacions. */
        private const val REQUEST_NOTIFICACIONS = 100
    }

    private lateinit var etCerca: EditText
    private lateinit var btnActualitza: Button
    private lateinit var pbCarga: ProgressBar
    private lateinit var txtBuit: TextView
    private lateinit var txtAvis: TextView
    private lateinit var rvContactes: RecyclerView

    private lateinit var adapter: ContacteAdapter

    /** Cua de missatges del fil principal: per tornar-hi des del fil de segon pla. */
    private val filPrincipal = Handler(Looper.getMainLooper())

    /** Evita llançar dues càrregues alhora si es prem «Actualitza» repetidament. */
    private var carregant = false

    /** Contactes de l'última càrrega, per notificar-los quan arribi el permís. */
    private var contactesPerNotificar = 0

    /** El permís només es demana una vegada per sessió (no a cada «Actualitza»). */
    private var permisDemanat = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        Finestres.aplica(this, findViewById<View>(R.id.arrel))

        etCerca = findViewById(R.id.etCerca)
        btnActualitza = findViewById(R.id.btnActualitza)
        pbCarga = findViewById(R.id.pbCarga)
        txtBuit = findViewById(R.id.txtBuit)
        txtAvis = findViewById(R.id.txtAvis)
        rvContactes = findViewById(R.id.rvContactes)

        // TODO 1: l'adapter decideix com es pinta cada fila; la Activity, què
        // passa en prémer-la o en marcar el favorit.
        adapter = ContacteAdapter(
            onContacteClick = { contacte -> obreDetall(contacte) },
            onFavoritClick = { contacte -> ContactesRepository.alternaFavorit(contacte.id) }
        )
        rvContactes.layoutManager = LinearLayoutManager(this)
        rvContactes.adapter = adapter

        // TODO 2: es torna a filtrar a cada tecla.
        etCerca.doAfterTextChanged { mostraLlista() }

        // TODO 3: torna a carregar els contactes.
        btnActualitza.setOnClickListener { carrega() }

        // TODO 4: el permís es demana a carrega(), quan les dades ja hi són.
        carrega()
    }

    override fun onResume() {
        super.onResume()
        // En tornar de la fitxa el favorit pot haver canviat: es repinta.
        mostraLlista()
    }

    /**
     * TODO 5: carrega els contactes en un fil de segon pla.
     *
     * Primer prova la xarxa; si falla, llegeix `assets/contactes.json` i
     * avisa l'usuari amb `txtAvis`. El resultat torna al fil principal amb
     * el Handler, que és l'únic que pot tocar la interfície.
     */
    private fun carrega() {
        if (carregant) return
        carregant = true
        pbCarga.visibility = View.VISIBLE
        btnActualitza.isEnabled = false
        txtBuit.visibility = View.GONE

        val context = applicationContext
        Thread {
            var dadesLocals = false
            val contactes: List<Contacte>? = try {
                ContactesService.desDeXarxa()
            } catch (e: Exception) {
                dadesLocals = true
                try {
                    ContactesService.desDeRecurs(context)
                } catch (e2: Exception) {
                    null
                }
            }

            filPrincipal.post {
                if (isFinishing || isDestroyed) return@post
                mostraResultat(contactes, dadesLocals)
            }
        }.start()
    }

    /** S'executa al fil principal quan la càrrega ha acabat. */
    private fun mostraResultat(contactes: List<Contacte>?, dadesLocals: Boolean) {
        carregant = false
        pbCarga.visibility = View.GONE
        btnActualitza.isEnabled = true

        if (contactes == null) {
            txtAvis.visibility = View.GONE
            Toast.makeText(this, R.string.error_carrega, Toast.LENGTH_LONG).show()
            mostraLlista()
            return
        }

        ContactesRepository.actualitza(contactes)
        if (dadesLocals) {
            txtAvis.setText(R.string.avis_dades_locals)
            txtAvis.visibility = View.VISIBLE
        } else {
            txtAvis.visibility = View.GONE
        }
        mostraLlista()
        notificaCarrega(contactes.size)
    }

    /**
     * Mostra la llista filtrada pel text del cercador i, si queda buida,
     * el missatge que toca.
     */
    private fun mostraLlista() {
        val text = etCerca.text?.toString().orEmpty()
        val filtrats = ContactesRepository.cerca(text)
        adapter.actualitza(filtrats)

        if (filtrats.isEmpty() && !carregant) {
            txtBuit.setText(if (text.isBlank()) R.string.txt_buit else R.string.txt_buit_cerca)
            txtBuit.visibility = View.VISIBLE
        } else {
            txtBuit.visibility = View.GONE
        }
    }

    /** Obre la fitxa: l'Intent només transporta l'id del contacte. */
    private fun obreDetall(contacte: Contacte) {
        val intent = Intent(this, ContacteDetallActivity::class.java)
        intent.putExtra(ContacteDetallActivity.EXTRA_ID, contacte.id)
        startActivity(intent)
    }

    /**
     * Després de carregar: si ja hi ha permís es notifica; si no, es demana
     * (una sola vegada) i es notificarà a onRequestPermissionsResult().
     */
    private fun notificaCarrega(quantitat: Int) {
        contactesPerNotificar = quantitat
        if (tePermisNotificacions()) {
            Notificacions.mostraContactesCarregats(this, quantitat)
        } else if (!permisDemanat) {
            permisDemanat = true
            demanaPermisNotificacions()
        }
    }

    private fun tePermisNotificacions(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED

    /**
     * A partir d'Android 13 (API 33) cal demanar permís en temps d'execució
     * per poder mostrar notificacions. En versions anteriors el permís no
     * existeix i no cal demanar-lo.
     */
    private fun demanaPermisNotificacions() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        val permissio = Manifest.permission.POST_NOTIFICATIONS
        if (ContextCompat.checkSelfPermission(this, permissio) == PackageManager.PERMISSION_GRANTED) {
            return
        }
        requestPermissions(arrayOf(permissio), REQUEST_NOTIFICACIONS)
    }

    /**
     * Resposta de l'usuari a la petició de permís: si el concedeix es mostra
     * la notificació; si el denega, se l'avisa amb un Toast i l'app continua.
     */
    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == REQUEST_NOTIFICACIONS) {
            val concedit = grantResults.isNotEmpty() &&
                grantResults[0] == PackageManager.PERMISSION_GRANTED
            if (concedit) {
                Notificacions.mostraContactesCarregats(this, contactesPerNotificar)
            } else {
                // TODO 6: un permís denegat no és un error: només s'avisa.
                Toast.makeText(this, R.string.permis_denegada, Toast.LENGTH_LONG).show()
            }
        }
    }
}
