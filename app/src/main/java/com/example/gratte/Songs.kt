package com.example.gratte

/**
 * Bibliothèque intégrée.
 *  - Tablatures complètes : œuvres du domaine public / traditionnelles et exercices.
 *  - Grilles d'accords : progressions de morceaux connus (sans paroles), à jouer avec la grille.
 * Pour tout le reste, l'appli propose une recherche en ligne et l'ajout de ses propres morceaux.
 *
 * Format du texte :
 *   # Section          → titre de section
 *   | G | D | Am |     → grille (chaque accord est cliquable et transposable)
 *   > texte            → conseil / remarque
 *   e|---  B|---  …    → lignes de tablature
 */
data class Song(
    val id: String,
    val title: String,
    val artist: String,
    val kind: Kind,
    val level: Int,
    val key: String = "",
    val capo: Int = 0,
    val bpm: Int = 0,
    val sig: String = "4/4",
    val body: String,
    val user: Boolean = false,
    /** Accordage à utiliser (vide = standard). */
    val tuning: String = "",
    /** « Metal », « Rock »… pour le filtre. */
    val genre: String = "",
    /** Ce que le morceau fait travailler. */
    val focus: String = "",
    /** Adresse de la page d'origine pour un morceau importé du web. */
    val source: String = "",
    /** Rythmiques de grattage (flèches). */
    val strums: List<Strum> = emptyList(),
) {
    enum class Kind(val label: String) { TAB("Tablature"), GRID("Grille d'accords"), EXERCISE("Exercice") }
}

/** Mini-langage de tablature : "E0+e7 B0 G0 | e5 -" → 6 lignes bien alignées. */
object Tab {
    private val ORDER = listOf('e', 'B', 'G', 'D', 'A', 'E')

    /** low = nom affiché pour la 6e corde (« D » en Drop D). */
    fun of(src: String, low: String = "E"): String =
        src.trim().lines().filter { it.isNotBlank() }.joinToString("\n\n") { system(it, low) }

    private fun system(line: String, low: String): String {
        val rows = ORDER.map { StringBuilder((if (it == 'E') low else it.toString()) + "|-") }
        for (tok in line.trim().split(Regex("\\s+"))) {
            if (tok == "|") { rows.forEach { it.append("|-") }; continue }
            val notes = if (tok == "-") emptyMap() else tok.split('+').associate { it[0] to it.substring(1) }
            val w = (notes.values.maxOfOrNull { it.length } ?: 1)
            ORDER.forEachIndexed { i, s ->
                val n = notes[s]
                rows[i].append(n?.padEnd(w, '-') ?: "-".repeat(w)).append("-")
            }
        }
        return rows.joinToString("\n") { sb -> sb.toString().trimEnd('-').let { if (it.endsWith("|")) it else "$it-" } }
    }

    fun pattern(chords: List<String>, shapes: Map<String, String>, perLine: Int): String =
        chords.chunked(perLine).joinToString("\n") { line -> line.joinToString(" | ") { shapes.getValue(it) } + " |" }
}

object Library {
    private val rising = mapOf(
        "Am" to "A0 D2 G2 B1 G2 D2", "C" to "A3 D2 G0 B1 G0 D2", "D" to "D0 G2 B3 e2 B3 G2",
        "F" to "D3 G2 B1 e1 B1 G2", "E" to "E0 A2 D2 G1 D2 A2",
    )
    private val shuffle = mapOf(
        "A" to "A0+D2 A0+D2 A0+D4 A0+D4 A0+D2 A0+D2 A0+D4 A0+D4",
        "D" to "D0+G2 D0+G2 D0+G4 D0+G4 D0+G2 D0+G2 D0+G4 D0+G4",
        "E" to "E0+A2 E0+A2 E0+A4 E0+A4 E0+A2 E0+A2 E0+A4 E0+A4",
    )
    private val blues12 = listOf("A", "A", "A", "A", "D", "D", "A", "A", "E", "D", "A", "E")

    val songs: List<Song> by lazy { (base + MoreSongs.songs).map { s -> Strums.BUILTIN[s.id]?.let { s.copy(strums = it) } ?: s } }

    private val base: List<Song> = listOf(
        // ------------------------------ Tablatures ------------------------------
        Song("romance", "Romance anonyme (Jeux interdits)", "Traditionnel", Song.Kind.TAB, 2, "Em", bpm = 80, sig = "3/4", focus = "Main droite : arpèges, indépendance du pouce", body = """
# Partie A, mesures 1 à 8
> Arpège en triolets : la mélodie sur la corde de Mi aigu, puis Si et Sol à vide. Pouce sur les basses.
${Tab.of("""
E0+e7 B0 G0 e7 B0 G0 e7 B0 G0 | e7 B0 G0 e5 B0 G0 e3 B0 G0 | e3 B0 G0 e2 B0 G0 e0 B0 G0 | e0 B0 G0 e3 B0 G0 e7 B0 G0 |
E0+e12 B0 G0 e12 B0 G0 e12 B0 G0 | e12 B0 G0 e10 B0 G0 e8 B0 G0 | A0+e8 B1 G2 e7 B1 G2 e5 B1 G2 | A0+e5 B1 G2 e7 B1 G2 e8 B1 G2 |
""")}
# Partie A, mesures 9 à 16
${Tab.of("""
A2+e7 B0 G2 e8 B0 G2 e7 B0 G2 | A2+e11 B0 G2 e8 B0 G2 e7 B0 G2 | E0+e7 B0 G0 e5 B0 G0 e3 B0 G0 | e3 B0 G0 e2 B0 G0 e0 B0 G0 |
A2+e2 B0 G2 e2 B0 G2 e2 B0 G2 | A2+e2 B0 G2 e3 B0 G2 e2 B0 G2 | E0+e0 B0 G0 e0 B0 G0 e0 B0 G0 |
""")}
# Harmonie
| Em | Em | Em | Em |
| Em | Em | Am | Am |
| B7 | B7 | Em | Em |
| B7 | B7 | Em |
> Arrangement simplifié des 16 premières mesures. Joue lentement : chaque note doit sonner.
""".trim()),

        Song("greensleeves", "Greensleeves", "Traditionnel anglais", Song.Kind.TAB, 2, "Am", bpm = 90, sig = "3/4", body = """
# Couplet
${Tab.of("""
G2 | B1 - B3 | e0 e1 e0 | B3 - B0 | G0 G2 B0 | B1 - G2 |
G2 G1 G2 | B0 - G1 | D2 - G2 | B1 - B3 | e0 e1 e0 | B3 - B0 |
G0 G2 B0 | B1 B0 G2 | G1 D4 G1 | G2 - - |
""")}
# Refrain
${Tab.of("""
e3 - - | e3 e2 e0 | B3 - B0 | G0 G2 B0 | B1 - G2 | G2 G1 G2 |
B0 - G1 | D2 - - | e3 - - | e3 e2 e0 | B3 - B0 | G0 G2 B0 |
B1 B0 G2 | G1 D4 G1 | G2 - - |
""")}
# Accords d'accompagnement
| Am | C | G | Em | Am | E | Am | E |
| C | G | Em | Am | E | Am |
> Un tiret = la note précédente continue de sonner.
""".trim()),

        Song("rising", "House of the Rising Sun", "Traditionnel américain", Song.Kind.TAB, 2, "Am", bpm = 76, sig = "6/8", focus = "Main droite : arpèges aux doigts", body = """
# Grille
| Am | C | D | F |
| Am | C | E | E |
| Am | C | D | F |
| Am | E | Am | E |
# Arpèges (une mesure par accord)
> Pouce sur la basse, puis index-majeur-annulaire. Six croches par mesure.
${Tab.of(Tab.pattern(listOf("Am", "C", "D", "F", "Am", "C", "E", "E", "Am", "C", "D", "F", "Am", "E", "Am", "E"), rising, 2))}
""".trim()),

        Song("lune", "Au clair de la lune", "Comptine traditionnelle", Song.Kind.TAB, 1, "C", bpm = 90, body = """
# Mélodie
${Tab.of("""
B1 B1 B1 B3 | e0 - B3 - | B1 e0 B3 B3 | B1 - - - |
B1 B1 B1 B3 | e0 - B3 - | B1 e0 B3 B3 | B1 - - - |
B3 B3 B3 B3 | G2 - G2 - | B3 B1 B0 G2 | G0 - - - |
B1 B1 B1 B3 | e0 - B3 - | B1 e0 B3 B3 | B1 - - - |
""")}
# Accompagnement
| C | G | C G | C |
| C | G | C G | C |
| G | D | G | G |
| C | G | C G | C |
> Parfait premier morceau : seulement deux cordes et trois cases.
""".trim()),

        Song("jacques", "Frère Jacques", "Comptine traditionnelle", Song.Kind.TAB, 1, "C", bpm = 100, body = """
# Mélodie
${Tab.of("""
B1 B3 e0 B1 | B1 B3 e0 B1 | e0 e1 e3 - | e0 e1 e3 - |
e3 e5 e3 e1 e0 B1 | e3 e5 e3 e1 e0 B1 | B1 G0 B1 - | B1 G0 B1 - |
""")}
> Se chante en canon : un deuxième guitariste démarre quand le premier attaque la mesure 3.
""".trim()),

        Song("joie", "Ode à la joie", "Ludwig van Beethoven", Song.Kind.TAB, 1, "C", bpm = 100, body = """
# Mélodie
${Tab.of("""
e0 e0 e1 e3 | e3 e1 e0 B3 | B1 B1 B3 e0 | e0 - B3 B3 |
e0 e0 e1 e3 | e3 e1 e0 B3 | B1 B1 B3 e0 | B3 - B1 B1 |
B3 B3 e0 B1 | B3 e0 e1 e0 B1 | B3 e0 e1 e0 B3 | B1 B3 G0 - |
e0 e0 e1 e3 | e3 e1 e0 B3 | B1 B1 B3 e0 | B3 - B1 B1 |
""")}
# Accompagnement
| C | G | C | G |
| C | G | C | G C |
| G | C | G | C G |
| C | G | C | G C |
""".trim()),

        Song("jingle", "Vive le vent (Jingle Bells)", "James Lord Pierpont", Song.Kind.TAB, 1, "C", bpm = 120, body = """
# Refrain
${Tab.of("""
e0 e0 e0 - | e0 e0 e0 - | e0 e3 B1 B3 | e0 - - - |
e1 e1 e1 e1 | e1 e0 e0 e0 | e0 B3 B3 e0 | B3 - e3 - |
e0 e0 e0 - | e0 e0 e0 - | e0 e3 B1 B3 | e0 - - - |
e1 e1 e1 e1 | e1 e0 e0 e0 | e3 e3 e1 B3 | B1 - - - |
""")}
# Accompagnement
| C | C | C | C |
| F | C | D7 | G7 |
| C | C | C | C |
| F | C | G7 | C |
""".trim()),

        Song("anniv", "Joyeux anniversaire", "Mildred et Patty Hill", Song.Kind.TAB, 1, "C", bpm = 100, sig = "3/4", body = """
# Mélodie
${Tab.of("""
G0 G0 | G2 G0 B1 | B0 - G0 G0 | G2 G0 B3 | B1 - G0 G0 |
e3 e0 B1 | B0 G2 e1 e1 | e0 B1 B3 | B1 - - |
""")}
# Accompagnement
| C | G | G | C |
| C F | C | G | C |
""".trim()),

        Song("grace", "Amazing Grace", "Traditionnel (John Newton)", Song.Kind.TAB, 1, "G", bpm = 80, sig = "3/4", body = """
# Mélodie
${Tab.of("""
D0 | G0 - B0 G0 | B0 - G2 | G0 - D2 | D0 - D0 |
G0 - B0 G0 | B0 - G2 | B3 - - | B3 - B0 |
B3 - B0 B3 | B0 - G0 | D0 - D2 | G0 - D2 | D0 - D0 |
G0 - B0 G0 | B0 - G2 | G0 - - |
""")}
# Accompagnement
| G | G | C | G |
| G | Em | D | D7 |
| G | G7 | C | G |
| Em | D | G |
""".trim()),

        Song("saints", "When the Saints Go Marching In", "Traditionnel (gospel)", Song.Kind.TAB, 1, "C", bpm = 110, body = """
# Mélodie
${Tab.of("""
B1 e0 e1 | e3 - - - | - B1 e0 e1 | e3 - - - | - B1 e0 e1 | e3 - e0 - | B1 - e0 - | B3 - - - |
- e0 e0 B3 | B1 - - B1 | e0 - e3 - | e3 e1 - - | - e0 e1 e3 | e0 - B1 - | B3 - B1 - |
""")}
# Accompagnement
| C | C | C | G |
| C | C7 F | C G | C |
""".trim()),

        Song("shuffle", "Blues shuffle en La", "Exercice", Song.Kind.EXERCISE, 2, "A", bpm = 90, body = """
# Grille de blues (12 mesures)
| A | A | A | A |
| D | D | A | A |
| E | D | A | E |
# Rythmique en power chords
> Deux notes à la fois, croches « swing » (longue-courte). Étouffe légèrement avec la paume.
${Tab.of(Tab.pattern(blues12, shuffle, 2))}
""".trim()),

        Song("penta", "Gamme pentatonique de La mineur", "Exercice", Song.Kind.EXERCISE, 1, "Am", bpm = 70, body = """
# Position 1 (case 5), montée puis descente
${Tab.of("""
E5 E8 A5 A7 D5 D7 G5 G7 B5 B8 e5 e8 |
e8 e5 B8 B5 G7 G5 D7 D5 A7 A5 E8 E5 |
""")}
> Index case 5, auriculaire case 8 (annulaire case 7). La base de 90 % des solos rock et blues.
> Avec le métronome : commence à 60, une note par clic, puis passe aux croches.
""".trim()),

        Song("majeur", "Gamme de Do majeur", "Exercice", Song.Kind.EXERCISE, 1, "C", bpm = 70, body = """
# Première position
${Tab.of("""
A3 D0 D2 D3 G0 G2 B0 B1 |
B1 B0 G2 G0 D3 D2 D0 A3 |
""")}
> Do Ré Mi Fa Sol La Si Do : nomme chaque note à voix haute en la jouant.
""".trim()),

        Song("araignee", "L'araignée (échauffement)", "Exercice", Song.Kind.EXERCISE, 1, bpm = 60, body = """
# Chromatique 1-2-3-4
${Tab.of("""
E1 E2 E3 E4 A1 A2 A3 A4 D1 D2 D3 D4 | G1 G2 G3 G4 B1 B2 B3 B4 e1 e2 e3 e4 |
e5 e4 e3 e2 B5 B4 B3 B2 G5 G4 G3 G2 | D5 D4 D3 D2 A5 A4 A3 A2 E5 E4 E3 E2 |
""")}
> Un doigt par case. Garde les doigts près des cordes et monte le tempo de 5 BPM quand c'est propre.
""".trim()),

        // ------------------------------ Grilles ------------------------------
        Song("knockin", "Knockin' on Heaven's Door", "Bob Dylan", Song.Kind.GRID, 1, "G", bpm = 68, focus = "Changements d'accords ouverts", genre = "Rock", body = """
# Couplet et refrain
| G | D | Am | Am |
| G | D | C | C |
> Rythmique : B - B H - H B H (B = vers le bas, H = vers le haut).
""".trim()),
        Song("wonderwall", "Wonderwall", "Oasis", Song.Kind.GRID, 2, "F#m", capo = 2, bpm = 87, focus = "Main droite : grattage en doubles croches", body = """
# Couplet (x4)
| Em7 | G | Dsus4 | A7sus4 |
# Pré-refrain
| Cadd9 | Dsus4 | Em7 | Em7 |
| Cadd9 | Dsus4 | Em7 | Em7 |
| Cadd9 | Dsus4 | A7sus4 | A7sus4 |
# Refrain (x3)
| Cadd9 | Em7 | G | Em7 |
> Annulaire et auriculaire restent sur les cases 3 des cordes de Si et de Mi aigu pendant tout le morceau.
""".trim()),
        Song("letitbe", "Let It Be", "The Beatles", Song.Kind.GRID, 1, "C", bpm = 72, genre = "Rock", body = """
# Couplet
| C | G | Am | F |
| C | G | F | C |
# Refrain
| Am | G | F | C |
| C | G | F | C |
""".trim()),
        Song("standbyme", "Stand By Me", "Ben E. King", Song.Kind.GRID, 1, "A", bpm = 118, body = """
# Tout le morceau
| A | A | F#m | F#m |
| D | E | A | A |
> La ligne de basse est aussi célèbre que les accords : essaie de la jouer sur la corde de La.
""".trim()),
        Song("zombie", "Zombie", "The Cranberries", Song.Kind.GRID, 1, "Em", bpm = 84, focus = "Main droite : rythmique puissante", body = """
# Tout le morceau
| Em | C | G | D/F# |
> Rythmique puissante : B - B - B H B H.
""".trim()),
        Song("horse", "A Horse with No Name", "America", Song.Kind.GRID, 1, "Em", bpm = 122, focus = "Main droite : rythmique folk régulière", body = """
# Tout le morceau
| Em | D6add9/F# | Em | D6add9/F# |
> Deux accords seulement : l'index et le majeur sautent ensemble d'une forme à l'autre.
""".trim()),
        Song("alabama", "Sweet Home Alabama", "Lynyrd Skynyrd", Song.Kind.GRID, 1, "D", bpm = 98, body = """
# Tout le morceau
| D | Cadd9 | G | G |
""".trim()),
        Song("hallelujah", "Hallelujah", "Leonard Cohen", Song.Kind.GRID, 2, "C", bpm = 56, sig = "6/8", body = """
# Couplet
| C | Am | C | Am |
| F | G | C | G |
| C | F | G | Am |
| F | G | E7 | Am |
# Refrain
| F | F | Am | Am |
| F | F | C G | C |
""".trim()),
        Song("riptide", "Riptide", "Vance Joy", Song.Kind.GRID, 1, "C#m", capo = 1, bpm = 102, body = """
# Couplet et refrain
| Am | G | C | C |
# Fin du refrain
| Am | G | C | F |
> À l'origine au ukulélé : garde une rythmique vive et légère.
""".trim()),
        Song("hotel", "Hotel California", "Eagles", Song.Kind.GRID, 3, "Bm", bpm = 74, focus = "Main gauche : barrés et accords mineurs", genre = "Rock", body = """
# Couplet
| Bm | F# | A | E |
| G | D | Em | F# |
# Refrain
| G | D | F# | Bm |
| G | D | Em | F# |
""".trim()),
        Song("wywh", "Wish You Were Here", "Pink Floyd", Song.Kind.GRID, 2, "G", bpm = 60, genre = "Rock", body = """
# Intro
| Em7 | G | Em7 | G |
| Em7 | A7sus4 | Em7 | A7sus4 | G |
# Couplet
| C | D/F# | Am | G |
| D/F# | C | Am | G |
""".trim()),
        Song("perfect", "Perfect", "Ed Sheeran", Song.Kind.GRID, 1, "Ab", capo = 1, bpm = 63, sig = "6/8", body = """
# Couplet
| G | Em | C | D |
# Pré-refrain
| Em | C | G | D |
| Em | C | D | D |
""".trim()),
        Song("nowoman", "No Woman, No Cry", "Bob Marley", Song.Kind.GRID, 1, "C", bpm = 78, body = """
# Tout le morceau
| C | G | Am | F |
| C | F | C | G |
> Reggae : la guitare joue sur les contretemps (« skank »), un coup sec vers le bas.
""".trim()),
        Song("getlucky", "Get Lucky", "Daft Punk", Song.Kind.GRID, 2, "Bm", bpm = 116, focus = "Main droite : funk en doubles croches", body = """
# Tout le morceau
| Bm | D | F#m | E |
> Funk : rythmique en doubles croches, la main droite ne s'arrête jamais.
""".trim()),
        Song("creep", "Creep", "Radiohead", Song.Kind.GRID, 2, "G", bpm = 92, focus = "Main gauche : barrés", genre = "Rock", body = """
# Tout le morceau
| G | B | C | Cm |
""".trim()),
        Song("teenspirit", "Smells Like Teen Spirit", "Nirvana", Song.Kind.GRID, 2, "F", bpm = 117, genre = "Rock", focus = "Power chords et étouffements", body = """
# Riff (power chords)
| F5 Bb5 | Ab5 Db5 |
""".trim()),
        Song("someone", "Someone Like You", "Adele", Song.Kind.GRID, 2, "A", capo = 2, bpm = 67, body = """
# Couplet
| G | Bm | Em | C |
# Refrain
| D | Em | C | G |
| D | Em | C | C |
> Au piano à l'origine : en arpèges, ça sonne très bien.
""".trim()),
        Song("imagine", "Imagine", "John Lennon", Song.Kind.GRID, 1, "C", bpm = 75, body = """
# Couplet
| C | Cmaj7 | F | F |
| C | Cmaj7 | F | F |
# Pont
| F | Am | Dm | F |
| G | G | G7 | G7 |
# Refrain
| F | G | C | E7 |
| F | G | C | E7 |
""".trim()),
        Song("hittheroad", "Hit the Road Jack", "Ray Charles", Song.Kind.GRID, 1, "Am", bpm = 172, body = """
# Tout le morceau
| Am | G | F | E |
""".trim()),
        Song("browneyed", "Brown Eyed Girl", "Van Morrison", Song.Kind.GRID, 1, "G", bpm = 150, genre = "Rock", body = """
# Couplet
| G | C | G | D |
# Refrain
| C | D | G | Em |
| C | D | G | D |
""".trim()),
        Song("twist", "Twist and Shout", "The Isley Brothers", Song.Kind.GRID, 1, "D", bpm = 124, body = """
# Tout le morceau
| D G | A G |
""".trim()),
        Song("bamba", "La Bamba", "Traditionnel mexicain", Song.Kind.GRID, 1, "C", bpm = 150, body = """
# Tout le morceau
| C F | G F |
""".trim()),
        Song("lion", "Le lion est mort ce soir", "Solomon Linda / Henri Salvador", Song.Kind.GRID, 1, "C", bpm = 120, body = """
# Tout le morceau
| C | F | C | G |
""".trim()),
        Song("heyjoe", "Hey Joe", "The Jimi Hendrix Experience", Song.Kind.GRID, 2, "E", bpm = 84, genre = "Rock", body = """
# Tout le morceau
| C G | D A | E | E |
> Le cycle des quintes à l'envers : chaque accord est une quinte en dessous du suivant.
""".trim()),
        Song("bellaciao", "Bella Ciao", "Chant traditionnel italien", Song.Kind.GRID, 1, "Am", bpm = 110, body = """
# Couplet
| Am | Am | Am | Am |
| Dm | Am | E | Am |
""".trim()),
        Song("pachelbel", "Canon en ré", "Johann Pachelbel", Song.Kind.GRID, 2, "D", bpm = 60, body = """
# La progression la plus copiée de la pop
| D | A | Bm | F#m |
| G | D | G | A |
""".trim()),
        Song("blues12", "Blues en 12 mesures", "Grille standard", Song.Kind.GRID, 1, "E", bpm = 100, genre = "Rock", body = """
# En Mi
| E7 | E7 | E7 | E7 |
| A7 | A7 | E7 | E7 |
| B7 | A7 | E7 | B7 |
> Transpose avec les boutons ± pour la jouer dans n'importe quelle tonalité.
""".trim()),
    )
}
