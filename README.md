# Gratte

Appli Android (Kotlin + Jetpack Compose) pour guitaristes. Tout marche hors ligne, sauf la recherche Ultimate Guitar et le clip YouTube.

- **Accordeur** : micro + détection YIN (±2 cents), corde détectée automatiquement, 21 accordages
  dans un menu par familles (classiques, metal jusqu'au Drop A, open tunings, 7 cordes), mode chromatique, diapason réglable, notes de référence.
- **Métronome** : 30–250 BPM, timing calé à l'échantillon, mesures 2/4 à 12/8, subdivisions, accent,
  tap tempo, entraînement progressif (+2 BPM toutes les 4 mesures).
- **Accords** : 12 fondamentales × 17 types, plusieurs positions (ouvertes + barrés), diagrammes, écoute au toucher.
- **Morceaux** : 65 morceaux — tablatures (domaine public), grilles d'accords (metal, nu metal, rock, pop, film),
  exercices metal originaux (Drop D, galop, downpicking, syncopes), fiche « À travailler » et accordage par morceau,
  transposition, défilement auto, taille du texte, favoris, morceaux perso
  (coller une tab ou des accords, format `[G]paroles` accepté).
  Bouton « Écouter l'original » sous l'artiste : le clip YouTube se lance dans un lecteur calé en bas de la page
  (vidéo suivante si ce n'est pas la bonne, ou ouverture dans YouTube). Dépend du format des résultats YouTube (`Youtube.kt`).
- **Onglet « Internet »** : les morceaux les plus joués d'Ultimate Guitar sans rien chercher, par catégorie
  (populaires, metal, nu metal, heavy, rock, débutant, films et jeux…), 50 par page jusqu'à 1 000.
- **Rythmiques en flèches** : bas/haut, accents en gras, coups étouffés, palm mute, pauses, avec le comptage
  « 1 et 2 et » et un bouton pour l'écouter. Récupérées depuis Ultimate Guitar quand le site en a,
  et conseillées pour plusieurs morceaux intégrés.
- **Recherche Ultimate Guitar intégrée** : les résultats s'affichent dans la liste, la partition s'ouvre dans le lecteur
  de l'appli (accords cliquables, transposition, diagrammes) et peut être enregistrée hors ligne. Chargement à la demande,
  rien n'est embarqué dans l'APK. Dépend du format des pages du site (`Online.kt`) : à ajuster s'il change.

## Construire

```bash
export JAVA_HOME=/home/aurelio/android-dev/jdk
./gradlew testDebugUnitTest   # vérifie accords, transposition, détection de hauteur
./gradlew assembleRelease     # APK : app/build/outputs/apk/release/app-release.apk
```
