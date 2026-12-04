package cat.institut.dam.contactes

import android.net.Uri

/**
 * ContactesRepository — les dades compartides entre pantalles.
 *
 * És un `object` (singleton): n'hi ha una sola instància per a tota
 * l'aplicació. La llista (MainActivity) hi desa els contactes carregats i la
 * fitxa (ContacteDetallActivity) hi busca el contacte a partir de l'id que
 * rep per l'Intent. Així totes dues pantalles veuen sempre les mateixes dades.
 *
 * Les dades viuen en memòria: es perden quan el sistema tanca l'app.
 * Només s'hi accedeix des del fil principal.
 */
object ContactesRepository {

    private val contactes = mutableListOf<Contacte>()

    /** Ids dels contactes favorits. Un Set no admet duplicats. */
    private val favorits = mutableSetOf<Int>()

    /** Foto triada per l'usuari a la galeria, per id de contacte. */
    private val fotos = mutableMapOf<Int, Uri>()

    /** Còpia de només lectura de la llista de contactes carregats. */
    val llista: List<Contacte>
        get() = contactes.toList()

    /** Substitueix la llista sencera (després de cada càrrega). */
    fun actualitza(novs: List<Contacte>) {
        contactes.clear()
        contactes.addAll(novs)
    }

    /** El contacte amb aquest id, o null si no hi és. */
    fun contacte(id: Int): Contacte? = contactes.firstOrNull { it.id == id }

    fun esFavorit(id: Int): Boolean = id in favorits

    /** Marca o desmarca el favorit i torna el nou estat. */
    fun alternaFavorit(id: Int): Boolean {
        if (!favorits.remove(id)) favorits.add(id)
        return esFavorit(id)
    }

    /**
     * Filtra la llista pel nom, la ciutat o el correu (sense distingir
     * majúscules). Amb el text buit torna tots els contactes.
     */
    fun cerca(texte: String): List<Contacte> {
        val consulta = texte.trim()
        if (consulta.isEmpty()) return llista
        return contactes.filter { contacte ->
            contacte.nom.contains(consulta, ignoreCase = true) ||
                contacte.ciutat.contains(consulta, ignoreCase = true) ||
                contacte.email.contains(consulta, ignoreCase = true)
        }
    }

    fun desaFoto(id: Int, uri: Uri) {
        fotos[id] = uri
    }

    fun foto(id: Int): Uri? = fotos[id]
}
