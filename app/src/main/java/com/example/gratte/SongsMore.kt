package com.example.gratte

/**
 * Deuxième fournée : metal / nu metal, rock, et morceaux choisis pour progresser.
 * Les grilles suivent les relevés de Hooktheory (hooktheory.com/theorytab), adaptées aux formes
 * les plus jouées à la guitare (capo ou accordage indiqués). Pas de paroles : elles sont protégées.
 * Les exercices « metal » sont des riffs originaux écrits pour l'appli.
 */
object MoreSongs {
    private const val ONLINE = "> Les riffs et solos exacts : touche le globe en haut pour ouvrir la tab complète en ligne."

    val songs: List<Song> = listOf(
        // ------------------------------ Nu metal ------------------------------
        Song("intheend", "In the End", "Linkin Park", Song.Kind.GRID, 2, "Ebm", bpm = 105,
            tuning = "½ ton plus bas", genre = "Metal", focus = "Enchaînements Em-D-C, parfait pour débuter", body = """
# Intro (piano)
| Em | D6 | Cmaj7 | D6 |
# Couplet (x2)
| Em | D | C | D |
# Refrain
| Em | G | D | C D |
| Em | G | D | C B |
> Formes écrites en Mi mineur : avec la guitare accordée ½ ton plus bas (réglage dans l'accordeur), ça sonne comme le disque.
> Sur les refrains, passe en power chords (E5, G5, D5, C5) et joue tout vers le bas.
$ONLINE
""".trim()),

        Song("numb", "Numb", "Linkin Park", Song.Kind.GRID, 2, "F#m", capo = 2, bpm = 110,
            genre = "Metal", focus = "Couleurs d'accords : maj7, 6, sus4", body = """
# Intro
| Em | C | G | D |
# Couplet (x2)
| Em | Cmaj7 | G | D |
# Pré-refrain (x2)
| Cmaj7 | D6 | Em | G |
# Refrain (x2)
| Em | Cmaj7 C6 | G Gsus4 | D6 |
> En concert, la même grille en power chords suffit : Em = E5, C = C5, G = G5, D = D5.
$ONLINE
""".trim()),

        Song("whativedone", "What I've Done", "Linkin Park", Song.Kind.GRID, 1, "Gm", capo = 3, bpm = 120,
            genre = "Metal", focus = "Main droite : croches régulières", body = """
# Intro, couplet et refrain
| Em | G | D | Am |
# Pré-refrain
| C | D |
> Une seule boucle de quatre accords pour presque tout le morceau : idéal pour travailler la régularité au métronome.
$ONLINE
""".trim()),

        Song("shadowday", "Shadow of the Day", "Linkin Park", Song.Kind.GRID, 2, "B", capo = 4, bpm = 76,
            genre = "Metal", focus = "Main droite : arpèges lents", body = """
# Refrain
| G | Am7 | Em | C |
| G | Am7 | Em | C |
| G | D | Em | C |
| D | G | Am7 | Em | C |
> Ballade : arpège chaque accord (basse, puis les trois cordes aiguës) en laissant tout sonner.
""".trim()),

        Song("bringme", "Bring Me to Life", "Evanescence", Song.Kind.GRID, 2, "Em", bpm = 95,
            genre = "Metal", focus = "Power chords et nuances", body = """
# Couplet
| Em | Am/E | Em | Am/E |
# Refrain
| Em | G | D |
| Em | G | D |
| Em |
# Sortie de refrain
| C | D | Em |
| C | D | Em |
| F#m | G | Bm |
> Couplet calme (arpèges), refrain plein pot : c'est le contraste qui fait le morceau.
$ONLINE
""".trim()),

        Song("myimmortal", "My Immortal", "Evanescence", Song.Kind.GRID, 2, "A", bpm = 80,
            genre = "Metal", focus = "Main gauche : premier barré (C#m)", body = """
# Couplet
| A | C#m | A | C#m |
| A | C#m | A | C#m |
> Deux accords seulement : le bon morceau pour apprivoiser le barré en case 4.
""".trim()),

        Song("lastresort", "Last Resort", "Papa Roach", Song.Kind.GRID, 2, "Em", bpm = 90,
            genre = "Metal", focus = "Power chords, déplacements rapides", body = """
# Intro
| E5 | D5 | C5 | B5 D5 |
# Refrain
| E5 | D5 | C5 | D6 D7sus4 D5 |
| E5 | D5 | C5 | D6 D7sus4 D5 |
> Les accords sont dans l'ordre ; la durée de chacun s'apprend à l'écoute du morceau.
$ONLINE
""".trim()),

        Song("nevertoolate", "Never Too Late", "Three Days Grace", Song.Kind.GRID, 1, "Dm", bpm = 100,
            genre = "Metal", focus = "Changements d'accords ouverts", body = """
# Refrain
| Dm | Bb | Am | C |
| Dm | Bb | Am | C |
| Dm | Bb | Am | C |
| Bb | Dm | Am | C |
> Bb est un barré : remplace-le par Bb5 (x 1 3 3 x x) au début.
""".trim()),

        Song("aerials", "Aerials", "System of a Down", Song.Kind.GRID, 2, "Cm", capo = 3, bpm = 100,
            genre = "Metal", focus = "Main gauche : accords mineurs", body = """
# Intro
| Am | Em | C | Dm |
# Pré-refrain et refrain
| F | Am | F | Am |
| F | Am | F |
""".trim()),

        Song("lonelyday", "Lonely Day", "System of a Down", Song.Kind.GRID, 3, "G#m", capo = 4, bpm = 72, sig = "6/8",
            genre = "Metal", focus = "Main droite : arpèges en 6/8", body = """
# Couplet (x4)
| Em | F#m7b5/C | G | B7 |
# Refrain
| Em | C | G | B7 |
# Pont (x2)
| Cmaj7 | B7 | D | Em |
| Cmaj7 | B7 |
> F#m7b5/C : garde la basse de Do (case 3, corde de La) sous l'accord.
""".trim()),

        // ------------------------------ Metal ------------------------------
        Song("nem", "Nothing Else Matters", "Metallica", Song.Kind.GRID, 2, "Em", bpm = 46, sig = "6/8",
            genre = "Metal", focus = "Main droite : arpèges aux doigts", body = """
# Intro (arpèges sur cordes à vide)
| Em | Am | Bm | C | D | Em |
# Couplet
| Em | D | Cadd9 |
| Em | D | Cadd9 |
| Em | D | Cadd9 |
| G | B7 | Em |
# Pré-refrain
| C | A | D |
| C | A | D |
| C | A | D |
| Em |
> L'intro tient sur les cordes à vide de Mi, Sol, Si et Mi : idéal pour la précision des doigts.
$ONLINE
""".trim()),

        Song("fadetoblack", "Fade to Black", "Metallica", Song.Kind.GRID, 3, "Am", bpm = 116,
            genre = "Metal", focus = "Arpèges et accords sus2", body = """
# Intro
| Bm | D | Bm | A |
# Couplet
| Am | C | G | Em |
# Refrain
| Asus2 Am | C | Asus2 Am | D Em |
| C G/B | Asus2 Am | C | Asus2 Am |
| G F#m | Em |
# Final
| Bm | A | G | A |
$ONLINE
""".trim()),

        Song("sweetchild", "Sweet Child O' Mine", "Guns N' Roses", Song.Kind.GRID, 2, "Db", bpm = 125,
            tuning = "½ ton plus bas", genre = "Metal", focus = "Rythmique rock en accords ouverts", body = """
# Couplet
| D | D | C | C |
| G | G | D | D |
# Refrain
| A | C | D | D |
| A | C | D | D |
> Formes écrites un demi-ton au-dessus : guitare accordée ½ ton plus bas, comme le groupe.
> Le riff d'intro est un exercice de main gauche réputé : cherche-le en ligne quand les accords tournent.
$ONLINE
""".trim()),

        // ------------------------------ Rock ------------------------------
        Song("boulevard", "Boulevard of Broken Dreams", "Green Day", Song.Kind.GRID, 1, "Fm", capo = 1, bpm = 84,
            genre = "Rock", focus = "Main droite : croches étouffées", body = """
# Couplet et pré-refrain
| Em | G | D | A |
# Refrain
| C | G | D | Em |
| C | G | D | Em |
| C | G | D | Em |
| C | G | B5 |
> Étouffe légèrement les cordes avec la paume sur le couplet, relâche sur le refrain.
""".trim()),

        Song("behindblue", "Behind Blue Eyes", "The Who (repris par Limp Bizkit)", Song.Kind.GRID, 2, "Em", bpm = 120,
            genre = "Rock", focus = "Main gauche : enchaînements variés", body = """
# Couplet
| Em | G | D | Cadd9 | A |
# Refrain
| Cadd9 | D | G Gsus4 | G |
| Cadd9 | D | E | E |
| Bm | C | Am7 | C |
| D | Dsus4 D | A |
> La reprise de Limp Bizkit garde la même grille de couplet.
""".trim()),

        Song("thechain", "The Chain", "Fleetwood Mac", Song.Kind.GRID, 2, "Em", bpm = 152,
            genre = "Rock", focus = "Main droite : picking, accords à 4 sons", body = """
# Couplet
| E7 | A7 | D6 | C6 | Em |
# Refrain
| Am7 | Em | C | D |
# Final (la célèbre ligne de basse)
| Am | C C/B | Em | Em |
> Sur le disque, Lindsey Buckingham joue en open double drop D (D A D G B D) en picking. Cette grille se joue en accordage standard.
$ONLINE
""".trim()),

        Song("testdrive", "Test Drive (Dragons)", "John Powell", Song.Kind.GRID, 2, "D", bpm = 130,
            genre = "Film", focus = "Main gauche : barrés Bm et F#m", body = """
# Intro
| D |
# Thème (x2)
| Bm | G | A | D F#m/C# |
# Envolée
| Bm | F#m | A | E | G | E |
> Les arrangements guitare aux doigts se jouent souvent avec un capo en case 2 (formes en Do).
$ONLINE
""".trim()),

        // ------------------------------ Exercices (riffs originaux) ------------------------------
        Song("ex-dropd", "Chug en Drop D", "Exercice metal", Song.Kind.EXERCISE, 1, "Dm", bpm = 90,
            tuning = "Drop D", genre = "Metal", focus = "Palm mute et power chords à un doigt", body = """
# Riff (corde grave en Ré)
${Tab.of("""
E0 E0 E0 E0 E3+A3+D3 - E0 E0 | E0 E0 E5+A5+D5 - E3+A3+D3 - E0 - |
E0 E0 E0 E0 E3+A3+D3 - E0 E0 | E0 E0 E6+A6+D6 E5+A5+D5 E3+A3+D3 - E0 - |
""", low = "D")}
> Notes à vide : paume posée sur les cordes près du chevalet (palm mute). Accords : un seul doigt couché sur les 3 cordes graves.
> Commence à 80 BPM en croches, puis passe en doubles croches.
""".trim()),

        Song("ex-gallop", "Galop (rythme heavy metal)", "Exercice metal", Song.Kind.EXERCISE, 2, "Em", bpm = 100,
            genre = "Metal", focus = "Main droite : galop croche + 2 doubles", body = """
# Le galop : « ta - ta-ta », bas - bas-haut
${Tab.of("""
E0 - E0 E0 E0 - E0 E0 E0 - E0 E0 E0 - E0 E0 | E3+A5 - E3+A5 E3+A5 E3+A5 - E3+A5 E3+A5 E5+A7 - E5+A7 E5+A7 E5+A7 - E5+A7 E5+A7 |
E0 - E0 E0 E0 - E0 E0 E0 - E0 E0 E0 - E0 E0 | E7+A9 - E7+A9 E7+A9 E5+A7 - E5+A7 E5+A7 E3+A5 - E3+A5 E3+A5 E2+A4 - E2+A4 E2+A4 |
""")}
> Chaque groupe « X - X X » dure un temps : une croche puis deux doubles croches.
> Active les subdivisions « Doubles » dans le métronome pour caler le galop.
""".trim()),

        Song("ex-downpick", "Endurance en coups vers le bas", "Exercice metal", Song.Kind.EXERCISE, 2, "Em", bpm = 140,
            genre = "Metal", focus = "Main droite : downpicking", body = """
# Uniquement des coups vers le bas
${Tab.of("""
E0 E0 E0 E0 E0 E0 E0 E0 | E0 E0 E0 E0 E3+A5 - E5+A7 - |
E0 E0 E0 E0 E0 E0 E0 E0 | E0 E0 E0 E0 E7+A9 - E5+A7 - |
""")}
> Petits mouvements du poignet, pas du bras. Active « Entraînement progressif » dans le métronome et tiens le plus longtemps possible.
""".trim()),

        Song("ex-power", "Power chords : se déplacer", "Exercice", Song.Kind.EXERCISE, 1, "E", bpm = 80,
            genre = "Metal", focus = "Main gauche : power chords sur 2 cordes", body = """
# Forme sur la corde de Mi, puis sur la corde de La
${Tab.of("""
E0+A2+D2 - E3+A5+D5 - E5+A7+D7 - E3+A5+D5 - | A0+D2+G2 - A3+D5+G5 - A5+D7+G7 - A3+D5+G5 - |
""")}
# Les mêmes en grille
| E5 | G5 | A5 | G5 |
| A5 | C5 | D5 | C5 |
> Index sur la fondamentale, annulaire (et auriculaire) deux cases plus loin. La forme ne change jamais : seule la case bouge.
""".trim()),

        Song("ex-numetal", "Riff syncopé (nu metal)", "Exercice metal", Song.Kind.EXERCISE, 2, "Dm", bpm = 95,
            tuning = "Drop D", genre = "Metal", focus = "Main droite : syncopes et silences", body = """
# Riff (corde grave en Ré)
${Tab.of("""
E0 - - E0 - - E0 - E3+A3+D3 - E0 - E1 - E0 - | E0 - - E0 - - E0 - E5+A5+D5 - E3+A3+D3 - E1+A1+D1 - - - |
""", low = "D")}
> Chaque tiret est un silence d'une double croche : coupe le son avec la main gauche ou la paume.
> Compte à voix haute « 1 e et a 2 e et a… » avant de jouer avec le métronome en doubles.
""".trim()),

        Song("ex-rythmes", "Rythmiques de base", "Exercice", Song.Kind.EXERCISE, 1, "G", bpm = 70,
            focus = "Main droite : les 5 rythmiques à connaître", body = """
# Grille d'entraînement
| G | Em | C | D |
# Les rythmiques, de la plus simple à la plus riche
> 1. B . B . B . B .   quatre noires vers le bas
> 2. B H B H B H B H   croches : le poignet va et vient sans s'arrêter
> 3. B . B H . H B H   la rythmique « passe-partout » pop et folk
> 4. B . B H . H B .   variante plus posée pour les ballades
> 5. B x B H x H B H   x = coup étouffé (la paume frappe les cordes)
> B = vers le bas, H = vers le haut, « . » = la main bouge sans toucher les cordes.
""".trim()),

        Song("ex-minute", "Changements d'accords en 1 minute", "Exercice", Song.Kind.EXERCISE, 1, "C", bpm = 60,
            focus = "Main gauche : vitesse des changements", body = """
# Paires à travailler
| Em | C |
| G | D |
| C | G |
| Am | E |
| D | A |
| C | F |
> Pendant une minute, passe d'un accord à l'autre en grattant une fois chaque accord. Note ton score et essaie de le battre le lendemain.
> Au-dessus de 30 changements par minute, la paire est acquise : passe à la suivante.
""".trim()),
    )
}
