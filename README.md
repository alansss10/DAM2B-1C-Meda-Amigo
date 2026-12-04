# Contactes — Pràctica 1C

**Alumne/a:** Alan Meda Amigo
**Mòdul:** 0489 Programació Multimèdia i Dispositius Mòbils (DAM2B)

## Descripció

**Contactes** és una agenda per a Android que carrega 10 contactes de
`https://jsonplaceholder.typicode.com/users` en un fil de segon pla i, si no hi ha
xarxa, de la còpia local `assets/contactes.json` (amb un avís taronja).

- **Llista** (`MainActivity`): cercador que filtra pel nom, la ciutat o el correu
  a cada tecla, botó «Actualitza», barra de progrés, favorits i una notificació
  amb el nombre de contactes carregats (el permís es demana després de carregar).
- **Fitxa** (`ContacteDetallActivity`): foto (avatar baixat de la xarxa o foto de
  la galeria), dades del contacte, favorit i sis botons que obren altres apps amb
  Intents implícits: Trucar, Escriu, Mapa, Web, Alarma i Galeria.

Les dades es comparteixen entre pantalles amb un `object` (`ContactesRepository`)
i l'Intent cap a la fitxa només porta l'id del contacte (`EXTRA_ID`).

L'app està traduïda al català, al castellà i a l'anglès, i té tema clar i nocturn.

## Estructura

| Fitxer | Responsabilitat |
|---|---|
| `Contacte.kt` | Model (`data class`), valors calculats i `desDeJson()` |
| `ContactesRepository.kt` | Dades compartides: llista, cerca, favorits i fotos |
| `ContactesService.kt` | HTTP, còpia local, parseig del JSON i baixada d'imatges |
| `ContacteAdapter.kt` | Adapter i ViewHolder del `RecyclerView` |
| `MainActivity.kt` | Llista, cercador, càrrega en segon pla i permís de notificacions |
| `ContacteDetallActivity.kt` | Fitxa i els sis Intents implícits |
| `Notificacions.kt` | Canal i notificació de «contactes carregats» |
| `Finestres.kt` | Edge-to-edge i insets (del projecte base) |
| `res/layout/item_contacte.xml` | Fila de la llista |
| `res/layout/activity_detall.xml` | Fitxa del contacte |

## Com executar-la

1. Android Studio → **File → Open** → aquesta carpeta (la que conté `settings.gradle.kts`).
2. Espera el **Gradle Sync**.
3. Tria un emulador (recomanat API 35) o un mòbil i prem **Run ▶**.

Per provar les dades locals: desactiva la xarxa de l'emulador i prem «Actualitza».

## Proves fetes

| # | Prova | Resultat esperat |
|---|---|---|
| 1 | Obrir l'app amb connexió | 10 contactes i el títol |
| 2 | Prémer «Actualitza» | Es torna a carregar la llista |
| 3 | Dades locals + cerca «Barcelona» | Marta Ferrer, Anna Sala i Clara Vidal |
| 4 | Cerca sense resultats | «Cap contacte coincideix amb la cerca» |
| 5 | Marcar un favorit | Es manté en tornar de la fitxa |
| 6–7 | Obrir una fila i tornar | Fitxa amb les dades; favorit conservat |
| 8–12 | Trucar, Escriu, Mapa, Web, Alarma | S'obre l'app corresponent |
| 13 | Galeria | La foto es mostra i s'hi manté durant la sessió |
| 14 | Sense xarxa + «Actualitza» | Dades locals i avís taronja |
| 15 | Denegar el permís de notificacions | Toast d'avís, l'app continua sense notificació |

També s'han comprovat els tres idiomes, el tema nocturn i l'edge-to-edge en API 35.
Els resultats detallats i les captures són a [`informe/informe-prac1c.pdf`](informe/informe-prac1c.pdf).
