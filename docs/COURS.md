# Cours — Comprendre Express Travel : Kotlin, Android et Jetpack Compose

Ce cours explique **les langages et les techniques utilisés dans ton application**, avec des
exemples tirés de son propre code. Chaque notion renvoie au fichier où tu la trouveras
(chemins relatifs à `app/src/main/java/com/perso/expresstravel/`).

Conseil : garde ce cours ouvert à côté d'Android Studio. **Ctrl + clic** (ou Ctrl + B) sur un nom
dans le code mène à sa définition ; **Ctrl + Q** affiche sa documentation.

---

## Sommaire

1. [Vue d'ensemble : les langages du projet](#1-vue-densemble--les-langages-du-projet)
2. [L'architecture : qui fait quoi](#2-larchitecture--qui-fait-quoi)
3. [Kotlin, le langage](#3-kotlin-le-langage)
4. [Android : les briques de base](#4-android--les-briques-de-base)
5. [Jetpack Compose : dessiner l'interface](#5-jetpack-compose--dessiner-linterface)
6. [Dessin sur mesure : le design vintage](#6-dessin-sur-mesure--le-design-vintage)
7. [Coroutines : les tâches de fond des tambours](#7-coroutines--les-tâches-de-fond-des-tambours)
8. [Gradle : la fabrication de l'application](#8-gradle--la-fabrication-de-lapplication)
9. [XML : manifeste et ressources](#9-xml--manifeste-et-ressources)
10. [Les tests automatiques](#10-les-tests-automatiques)
11. [Suivre un geste de bout en bout](#11-suivre-un-geste-de-bout-en-bout)
12. [Exercices pratiques](#12-exercices-pratiques)
13. [Glossaire](#13-glossaire)

---

## 1. Vue d'ensemble : les langages du projet

| Langage / format | Où | À quoi il sert |
|---|---|---|
| **Kotlin** | tous les `.kt` | Le code de l'application : calculs, données, écrans |
| **Jetpack Compose** (Kotlin) | `ui/` | Une *bibliothèque* Kotlin pour décrire l'interface (ce n'est pas un autre langage) |
| **Gradle Kotlin DSL** | `*.gradle.kts` | La « recette » de fabrication de l'APK (aussi écrite en Kotlin) |
| **XML** | `AndroidManifest.xml`, `res/` | Carte d'identité de l'app, thème, nom, icônes |
| **Properties** | `gradle.properties` | Réglages clé=valeur de Gradle |
| **JSON** | dans le téléphone | Format texte des données enregistrées (`data/Stockage.kt`) |
| **SVG pathData** | `res/drawable/ic_*.xml` | Tracé vectoriel des icônes d'onglets |
| **Markdown** | `*.md` | Documentation (README, procédure de test, ce cours) |

**Kotlin** est un langage moderne créé par JetBrains (les auteurs d'Android Studio), langage
officiel d'Android depuis 2019. Il est compatible avec Java : le code peut utiliser n'importe quelle
bibliothèque Java (ex. `java.text.NumberFormat` dans `domain/Format.kt`).

---

## 2. L'architecture : qui fait quoi

L'application est découpée en **trois couches**. Chaque couche ne connaît que celles du dessous.

```
┌────────────────────────────────────────────────────────────────────┐
│ ui/  — L'INTERFACE (Jetpack Compose)                               │
│   MainActivity.kt      point d'entrée, cadre, onglets, compteur    │
│   EcranEstimation.kt   saisie + listing                            │
│   EcranReglages.kt     réglages                                    │
│   EcranHistorique.kt   archives                                    │
│   PanneauVehicule.kt   panneau véhicule (partagé)                  │
│   vintage/             les pièces du design (tambours, boutons…)   │
│   AppViewModel.kt      l'ÉTAT de l'app + les ACTIONS               │
├────────────────────────────────────────────────────────────────────┤
│ data/  — LA MÉMOIRE                                                │
│   Stockage.kt          enregistre / relit (SharedPreferences+JSON) │
├────────────────────────────────────────────────────────────────────┤
│ domain/  — LE MÉTIER (Kotlin pur, sans Android, testable seul)     │
│   Models.kt            les données (Vehicule, Deplacement…)        │
│   Bareme.kt            barème kilométrique des impôts              │
│   Calculateur.kt       LE calcul                                   │
│   Format.kt, Resume.kt mise en forme, texte partagé                │
└────────────────────────────────────────────────────────────────────┘
```

**Flux des données (toujours dans le même sens) :**

```
  doigt sur un tambour
        │  onSelection(valeur)
        ▼
  Écran  ──maj { it.copy(champ = valeur) }──►  AppViewModel
                                                   │ 1. nouvel état (deplacement)
                                                   │ 2. Stockage.ecrireBrouillon()
                                                   ▼
                                     resultat = Calculateur.calculer(…)  (automatique)
                                                   │
        ◄──────────── Compose redessine l'écran ───┘
  listing + compteur TOTAL à jour
```

On appelle ce principe **flux de données unidirectionnel** : l'écran *affiche* l'état et *signale*
les actions ; il ne modifie jamais les données directement. Avantage : un bug de montant se cherche
dans un seul fichier (`Calculateur.kt`), un bug de sauvegarde dans un seul autre (`Stockage.kt`).

Ce découpage s'appelle **MVVM** (Modèle – Vue – VueModèle) :
Modèle = `domain/` + `data/`, Vue = les écrans Compose, VueModèle = `AppViewModel`.

---

## 3. Kotlin, le langage

### 3.1 Variables : `val` et `var`

```kotlin
val personnes = 1 + nbSalaries   // val : valeur FIXE (ne peut plus changer)
var y = 0f                       // var : VARIABLE (peut changer)
y += 1.5f
```

Règle du projet : `val` partout où c'est possible. Le code est plus sûr : une valeur fixe ne peut
pas être modifiée par erreur.

### 3.2 Les types de base

| Type | Exemple dans le projet | Remarque |
|---|---|---|
| `Int` | `val cv: Int = 5` | nombre entier |
| `Long` | `val id: Long` (date en millisecondes) | grand entier |
| `Double` | `val kmAnnuels: Double = 15_000.0` | nombre à virgule ; `_` = lisibilité |
| `Float` | `0.8f` (dessins) | nombre à virgule moins précis, utilisé pour les pixels |
| `Boolean` | `val tempsDansPrixKm: Boolean = true` | vrai / faux |
| `String` | `val libelle: String = ""` | texte |
| `List<T>` | `List<Vehicule>` | liste (non modifiable) d'éléments de type T |

Kotlin **devine** souvent le type : `val jours = max(d.jours, 1)` est un `Int` sans qu'on l'écrive.

### 3.3 Le texte : gabarits `$` et `${}`

```kotlin
"$cv CV"                                   // → "5 CV"
"Option ${d.mode.court} – ${d.mode.libelle}" // → "Option A – Forfait aller/retour"
```
`$nom` insère une variable, `${expression}` insère un calcul. (→ `domain/Bareme.kt`, `domain/Resume.kt`)

### 3.4 La sécurité face à `null` (la grande force de Kotlin)

`null` signifie « pas de valeur ». Kotlin interdit `null` sauf si le type porte un **`?`** :

```kotlin
val coutKmPerso: Double? = null   // peut être null (pas de coût personnel)
val cv: Int = 5                   // ne peut JAMAIS être null
```

Les outils pour manipuler une valeur peut-être nulle :

| Opérateur | Sens | Exemple du projet |
|---|---|---|
| `a ?: b` (« Elvis ») | `a` si non nul, sinon `b` | `(coutKmPerso ?: coutKmBareme)` → `domain/Models.kt` |
| `a?.b` | appelle `b` seulement si `a` non nul (sinon null) | `prefs.getString(…)?.let { … }` → `data/Stockage.kt` |
| `a?.let { … }` | exécute le bloc seulement si `a` non nul | `r.prixKmHt?.let { appendLine(…) }` → `domain/Resume.kt` |
| `a!!` | « je garantis que ce n'est pas null » (plante sinon) | uniquement dans les tests |

Exemple en Compose : le tambour MON COÛT n'apparaît que si un coût personnel existe :
```kotlin
v.coutKmPerso?.let { perso ->          // → ui/PanneauVehicule.kt
    Emplacement("Mon coût", unite = "€/KM") { RouleauNombre(perso, …) }
}
```

### 3.5 `if` et `when` sont des expressions

En Kotlin, `if` et `when` **renvoient une valeur** :

```kotlin
val pas = if (pos.y < size.height / 3f) -1 else if (pos.y > size.height * 2 / 3f) 1 else 0

val base = when (type) {                      // → domain/Bareme.kt
    TypeVehicule.VOITURE -> { … }
    TypeVehicule.MOTO, TypeVehicule.CYCLOMOTEUR -> { … }
}
```
`when` remplace avantageusement les longues suites de `if`. Sur une `enum`, le compilateur
**vérifie que tous les cas sont traités** : ajouter un type de véhicule sans l'implémenter dans
`montantAnnuel` provoque une erreur de compilation, pas un bug caché.

### 3.6 Les fonctions

```kotlin
// Fonction classique
fun arrondirSup(montant: Double, pas: Double): Double {
    if (montant <= 0) return 0.0
    return ceil(montant / pas - 1e-9) * pas
}

// Fonction « à expression » : le = remplace { return … }
fun coutParKm(…): Double = if (kmAnnuels <= 0) 0.0 else montantAnnuel(…) / kmAnnuels

// Paramètre avec valeur par défaut
fun fmtEuro(v: Double, decimales: Int = 2): String = …
fmtEuro(12.5)       // → "12,50 €"
fmtEuro(0.45, 3)    // → "0,450 €"

// Arguments NOMMÉS : lisibles et sans risque d'inversion
Resultat(lignes = lignes, sousTotal = sousTotal, …)   // → domain/Calculateur.kt
```

### 3.7 Les collections et leurs opérations

Kotlin permet de transformer une liste en une ligne, sans boucle :

| Opération | Effet | Exemple du projet |
|---|---|---|
| `listOf(a, b)` | crée une liste | `listOf(3, 4, 5, 6, 7)` |
| `mapOf(k to v)` | crée un dictionnaire | `mapOf(3 to Ligne(…), …)` (barème) |
| `map { }` | transforme chaque élément | `(0 until n).map { r.vehicule(it) }` |
| `filterNot { }` | garde ce qui ne vérifie pas la condition | `historique.filterNot { it.id == e.id }` |
| `sumOf { }` | additionne | `lignes.sumOf { it.montant }` |
| `minBy { }` | l'élément le plus proche | `TauxTva.entries.minBy { abs(it.taux - r.tvaPct) }` |
| `firstOrNull { }` | le premier qui convient, ou null | `ZoneHebergement.entries.firstOrNull { it.prix == d.prixNuit }` |
| `forEach { }` | pour chaque élément | `r.lignes.forEach { appendLine(…) }` |
| `fold(0L) { acc, x -> }` | cumule | `[0,1,2,5,5,0]` → `12550` (`vintage/Rouleau.kt`) |
| `joinToString(" + ")` | assemble en texte | péages « 10,00 € + 15,00 € » |
| `0 until n` / `0..20` | intervalles d'entiers | `0..20` salariés, `(0..50 step 5)` surcoûts |

Dans ces blocs, **`it`** désigne l'élément courant ; on peut aussi le nommer : `{ v -> … }`.

### 3.8 Les classes

**`data class`** : une boîte à données. Kotlin génère automatiquement la comparaison,
l'affichage et surtout **`copy()`** :
```kotlin
data class Vehicule(val type: TypeVehicule = TypeVehicule.VOITURE, val cv: Int = 5, …)

val v2 = v.copy(cv = 7)      // nouveau véhicule identique, sauf la puissance
```
Toutes les données du projet sont **immuables** (`val`) : on ne modifie jamais, on crée une copie.
C'est ce qui permet à Compose de détecter les changements et de redessiner l'écran.

**`enum class`** : une liste fermée de valeurs, chacune avec ses propriétés :
```kotlin
enum class TauxTva(val taux: Double, val libelle: String, val detail: String) {
    FRANCHISE(0.0, "0 % FRANCHISE", "Franchise en base – …"),
    NORMAL(20.0, "20 % NEUF", "Neuf, locaux professionnels…"),
}
TauxTva.entries      // toutes les valeurs → alimente directement un tambour
TauxTva.NORMAL.name  // "NORMAL" → utilisé pour l'enregistrement JSON
```

**`object`** : un objet unique, utilisable sans le créer : `BaremeUrssaf.REPAS`,
`Calculateur.calculer(…)`, `Vintage.ivoire`.

**`companion object`** : ce qui appartient à la classe elle-même (comme `static` en Java) →
les conversions JSON de `data/Stockage.kt`.

**Propriétés calculées** (`get() =`) : recalculées à chaque lecture, rien n'est stocké :
```kotlin
val coutKmEffectif: Double
    get() = (coutKmPerso ?: coutKmBareme) * (1 + surcoutPct / 100)
```

**Héritage** (`:`) : `class MainActivity : ComponentActivity()` — MainActivity *est* une
activité Android et en reçoit tout le fonctionnement ; `override fun onCreate` remplace l'étape
de création.

**Visibilité** : `private` (ce fichier ou cette classe), `internal` (ce module), rien = public.

### 3.9 Les lambdas : des fonctions qu'on passe en paramètre

C'est **la** notion à maîtriser pour lire ce projet. Une lambda est un bloc de code `{ … }`
qu'on donne à une fonction, qui l'exécutera plus tard :

```kotlin
// Type d'une fonction : (paramètres) -> résultat
val onMaj: (Vehicule) -> Unit          // reçoit un Vehicule, ne renvoie rien (Unit)

// Le ViewModel reçoit une TRANSFORMATION des réglages :
fun majReglages(transform: (Reglages) -> Reglages) {
    reglages = transform(reglages)
}
// L'écran l'appelle ainsi (la lambda est écrite APRÈS les parenthèses) :
vm.majReglages { it.copy(margePct = 10.0) }
```

**Référence de fonction** `::` : passer une fonction existante sans l'appeler :
`maj = vm::majDeplacement` (→ `ui/MainActivity.kt`).

**Lambda avec récepteur** : à l'intérieur du bloc, `this` est un objet donné. C'est ce qui
permet d'écrire des « mini-langages » :
```kotlin
buildList { add(…); add(…) }        // this = la liste en construction
buildString { appendLine(…) }       // this = le texte en construction
NumberFormat…apply { minimumFractionDigits = 2 }   // this = le format

PapierListing {                      // this = une Imprimante → vintage/Listing.kt
    centre("*** EXPRESS TRAVEL ***", gras = true)
    ligne("TOTAL HT", montantListing(r.totalHt), gras = true)
}
```

### 3.10 Fonctions d'extension

Ajouter une fonction à un type existant, sans le modifier :
```kotlin
fun Modifier.rivets(marge: Dp = 9.dp, rayon: Dp = 4.dp): Modifier = …   // → vintage/Materiaux.kt
Modifier.acierBrosse().rivets()      // s'utilise comme une fonction d'origine
```
Tout le design vintage repose sur ce mécanisme.

### 3.11 Génériques `<T>`

Une fonction qui marche pour n'importe quel type :
```kotlin
fun <T> Rouleau(elements: List<T>, selection: T, onSelection: (T) -> Unit, libelle: (T) -> String, …)
```
Le même tambour sert pour des `Int` (salariés), des `TauxTva`, des `Energie`… : `libelle`
indique comment afficher chaque valeur.

### 3.12 Gérer les erreurs sans planter : `runCatching`

```kotlin
runCatching { reglagesDepuis(JSONObject(texte)) }.getOrNull()   // → data/Stockage.kt
```
Si la lecture échoue (fichier abîmé, ancien format), on obtient `null` au lieu d'un plantage,
puis `?: Reglages()` fournit des réglages par défaut.

---

## 4. Android : les briques de base

| Notion | Rôle | Dans le projet |
|---|---|---|
| **Activity** | un écran lancé par Android | `MainActivity` (une seule : Compose gère les onglets) |
| **Manifest** | carte d'identité de l'app | `AndroidManifest.xml` |
| **Ressources** `res/` | images, textes, thème, icônes | accessibles via la classe générée `R` : `R.drawable.ic_car` |
| **Context** | accès aux services du système | `LocalContext.current` pour lancer le partage |
| **Intent** | message à Android (« ouvre », « partage ») | `Intent(Intent.ACTION_SEND)` dans `partager()` |
| **SharedPreferences** | petit fichier clé→texte privé | `data/Stockage.kt` |
| **ViewModel** | état qui survit à la rotation | `AppViewModel` |
| **dp / sp** | unités indépendantes de l'écran | `48.dp` (taille), `11.sp` (texte, suit la taille de police du téléphone) |

**Cycle de vie** : quand le téléphone tourne ou change de thème, Android **détruit et recrée**
l'activité. Les données vivent donc dans le **ViewModel** (`by viewModels()` le conserve)
et dans le **stockage** (conservé même si l'app est fermée).

---

## 5. Jetpack Compose : dessiner l'interface

### 5.1 Le principe : décrire, pas construire

Une fonction **`@Composable`** *décrit* ce qu'il faut afficher en fonction des données :
```kotlin
@Composable
fun Gravure(texte: String) = Text(texte, style = Vintage.grave)
```
Quand une donnée lue change, Compose **rappelle** la fonction (*recomposition*) et met l'écran à
jour. On n'écrit jamais « change le texte de ce champ » : on change la donnée, l'écran suit.

Afficher ou non un élément = un simple `if` :
```kotlin
if (d.mode == ModeCalcul.KILOMETRIQUE) { ZoneBouton("Temps / km") { … } }
```

### 5.2 L'état : ce qui déclenche les mises à jour

| Outil | Usage | Exemple |
|---|---|---|
| `mutableStateOf(x)` | valeur observée | `var reglages by mutableStateOf(…)` (ViewModel) |
| `remember { }` | garder une valeur entre deux recompositions | `var confirmerRaz by remember { mutableStateOf(false) }` |
| `rememberSaveable { }` | idem + survit à la rotation | onglet actif (`MainActivity.kt`) |
| `derivedStateOf { }` | valeur calculée à partir d'autres états | `val resultat by derivedStateOf { Calculateur.calculer(…) }` |
| `by` | délégation : lire/écrire l'état comme une variable | `confirmerRaz = true` |

### 5.3 Mise en page

| Composant | Rôle | Exemple |
|---|---|---|
| `Column` | empile verticalement | contenu d'un `ModuleRack` |
| `Row` | aligne horizontalement | distance + bouton RAZ |
| `Box` | superpose | case du compteur mécanique |
| `FlowRow` (`Rangee`) | ligne qui passe à la ligne si trop étroite | emplacements de tambours |
| `LazyColumn` | liste longue, ne dessine que le visible | archives, et l'intérieur de chaque tambour |
| `Scaffold` | gabarit barre haute / contenu / barre basse | `Application()` |
| `Spacer` | espace vide (ou « ressort » avec `weight`) | `ZoneBouton` |

Réglages d'alignement : `Arrangement.spacedBy(12.dp)` (espacement), `Alignment.CenterVertically`,
`Modifier.weight(1f)` (partage de la place restante).

### 5.4 Le `Modifier` : l'ordre compte

Un `Modifier` est une **chaîne d'instructions appliquées dans l'ordre** :
```kotlin
Modifier
    .fillMaxWidth()                         // 1. toute la largeur
    .acierBrosse(rayon = 0.dp, graine = 11) // 2. peint l'acier
    .rivets(marge = 12.dp)                  // 3. pose les rivets
    .windowInsetsPadding(WindowInsets.statusBars) // 4. marge sous la barre d'état
    .height(58.dp)                          // 5. hauteur du contenu
```
Inverser `padding` et un fond change le résultat : un fond posé *avant* la marge couvre aussi la
marge ; posé *après*, il ne couvre que l'intérieur.

### 5.5 Les composants « slots » : passer de l'interface en paramètre

```kotlin
fun ModuleRack(titre: String, contenu: @Composable ColumnScope.() -> Unit)

ModuleRack("Trajet") {           // tout ce bloc est affiché DANS la plaque
    Emplacement("Distance aller", unite = "KM") { RouleauNombre(…) }
}
```
C'est le même principe que les lambdas (§3.9), appliqué à l'interface.

### 5.6 Composants « sans état »

`PanneauVehicule`, `Rouleau`, `BoutonOuiNon`… **reçoivent** leur valeur et une fonction de
modification ; ils ne stockent rien. C'est pourquoi le même `PanneauVehicule` peut être affiché
dans deux onglets en restant synchronisé : la donnée unique est dans le ViewModel.

---

## 6. Dessin sur mesure : le design vintage

Aucune image n'est utilisée pour l'acier, les rivets ou le papier : **tout est dessiné par le code**,
ce qui reste net sur tous les écrans et ne pèse rien.

### 6.1 Peindre derrière un élément

```kotlin
fun Modifier.chassis(): Modifier = drawWithCache {   // → vintage/Materiaux.kt
    // préparation (une seule fois par taille) : tracés, dégradés
    val g = Brush.verticalGradient(listOf(Vintage.fondClair, Vintage.fond, …))
    onDrawBehind {
        drawRect(g)                                   // dessin à chaque affichage
    }
}
```
- **Coordonnées** en pixels : `(0, 0)` en haut à gauche, `size.width`, `size.height`.
- **Primitives** : `drawRect`, `drawRoundRect`, `drawCircle`, `drawLine`, `drawPath`.
- **Brush** (pinceau) : couleur unie ou dégradé (`linearGradient`, `radialGradient`, `verticalGradient`).
- **alpha** : opacité, de 0 (invisible) à 1 (opaque) — `Color.Black.copy(alpha = 0.45f)`.

### 6.2 Les illusions d'optique

La lumière vient **toujours du haut-gauche** :
- **relief** (bouton) : clair en haut, sombre en bas, ombre portée en dessous → `relief()` ;
- **creux** (logement) : ombre intérieure en haut et à gauche, arête claire en bas → `encastre()` ;
- **gravure** (texte) : ombre *blanche* décalée vers le bas → `Vintage.grave` ;
- **rivet** : dégradé circulaire dont le point lumineux est décalé en haut à gauche → `dessinerRivet()`.

### 6.3 Le tambour en 3D

Dans `vintage/Rouleau.kt`, chaque cran est pivoté selon sa distance `d` au centre :
```kotlin
.graphicsLayer {
    rotationX = -d * 38f         // rotation autour de l'axe horizontal
    alpha = 1f - abs(d) * 0.35f  // les crans éloignés s'estompent
}
```
Un dégradé noir en haut et en bas complète l'illusion du cylindre.

### 6.4 Les animations

- `AnimatedContent` : les chiffres du compteur TOTAL glissent de bas en haut (`CompteurMecanique`).
- `animateColorAsState` : la couleur du bouton RAZ passe en douceur du rouge au vert.
- `rememberSnapFlingBehavior` : le tambour s'arrête pile sur un cran.

---

## 7. Coroutines : les tâches de fond des tambours

Une **coroutine** est une tâche qui s'exécute « en parallèle » sans bloquer l'écran.
Dans `Rouleau()` :
```kotlin
LaunchedEffect(etat) {                                     // démarre avec le tambour, s'arrête avec lui
    snapshotFlow { indexCentre() }                         // flux : « le cran central a changé »
        .distinctUntilChanged()
        .collect { haptique.performHapticFeedback(…) }    // → une vibration par cran
}
```
- `LaunchedEffect` : lance une coroutine liée à l'affichage d'un composant.
- `snapshotFlow` : transforme un état Compose en **flux** d'événements.
- `collect { }` : traite chaque événement du flux.
- `rememberCoroutineScope()` + `launch { }` : lancer une animation depuis un geste (toucher le haut
  d'un tambour → `animateScrollToItem`).

---

## 8. Gradle : la fabrication de l'application

**Gradle** compile le Kotlin, assemble les ressources et produit l'APK. Ses fichiers sont écrits
en **Kotlin DSL** (`.kts`) :

| Fichier | Contenu |
|---|---|
| `settings.gradle.kts` | dépôts de téléchargement, nom du projet, modules (`:app`) |
| `build.gradle.kts` (racine) | versions des outils : Android Gradle Plugin 9.5.2, Compose 2.4.21 |
| `app/build.gradle.kts` | identifiant, versions d'Android (min 26 = Android 8), **bibliothèques** |
| `gradle.properties` | mémoire de Gradle, options AndroidX |
| `gradle/wrapper/` + `gradlew` | « wrapper » : télécharge la bonne version de Gradle (9.9.2) |

Commandes utiles (terminal d'Android Studio) :
```bash
./gradlew testDebugUnitTest   # tests automatiques
./gradlew assembleDebug       # APK de test → app/build/outputs/apk/debug/
./gradlew assembleRelease     # APK de publication (nécessite une clé de signature)
```
Pour **publier une nouvelle version** : augmenter `versionCode` (et `versionName`) dans
`app/build.gradle.kts`.

---

## 9. XML : manifeste et ressources

**XML** décrit des données par des balises : `<balise attribut="valeur"> … </balise>`.
Les commentaires s'écrivent `<!-- … -->`.

| Fichier | Rôle |
|---|---|
| `AndroidManifest.xml` | nom, icône, thème, l'activité de démarrage, portrait, smartphones uniquement |
| `res/values/strings.xml` | nom de l'app (`@string/app_name`) |
| `res/values/themes.xml` | thème de démarrage (fond sombre, sans barre de titre) |
| `res/drawable/ic_*.xml` | icônes vectorielles des onglets (tracés `pathData`) |
| `res/mipmap-anydpi-v26/ic_launcher.xml` | icône **adaptative** : fond + premier plan |
| `res/drawable/ic_launcher_background.xml` | fond de l'icône (dégradé bleu) |
| `res/mipmap-*/ic_launcher.png` | icônes pour les anciens Android, une par densité d'écran |

Les dossiers suffixés (`-night`, `-v26`, `-xxhdpi`…) sont choisis **automatiquement** par Android
selon le téléphone (mode sombre, version d'Android, densité de pixels).

---

## 10. Les tests automatiques

Les tests sont dans `app/src/test/…` et utilisent **JUnit**. Ils vérifient le calcul sans téléphone,
en quelques secondes :
```kotlin
@Test
fun section3_optionA() {
    val r = Calculateur.calculer(defaut, d)
    assertEquals(595.0, r.totalHt, eps)   // échoue si le total HT n'est pas 595 (± eps)
}
```

| Fichier | Vérifie |
|---|---|
| `CalculateurTest.kt` | le moteur de calcul (options, arrondi, lecture des nombres) |
| `ProcedureTest.kt` | chaque valeur annoncée dans `PROCEDURE_TEST.md` |
| `BaremeOfficielTest.kt` | chaque formule du barème officiel des impôts |

**Méthode de travail recommandée** : avant de modifier un calcul, écrire le test avec le résultat
attendu (calculé à la main), le voir échouer, corriger le code, le voir passer.

Lancer dans Android Studio : flèche verte ▶ à gauche de `class CalculateurTest`.

---

## 11. Suivre un geste de bout en bout

**Tu fais tourner le tambour des dizaines de DISTANCE ALLER de 0 à 5 :**

1. **`vintage/Rouleau.kt` → `Rouleau()`** : la `LazyColumn` défile ; à chaque cran,
   `snapshotFlow` déclenche une vibration. À l'arrêt, la coroutine appelle `rappel(5)`.
2. **`vintage/Rouleau.kt` → `RouleauNombre()`** : reçoit le chiffre 5 pour la position des
   dizaines, recompose `[0,0,5,0]` → `50`, appelle `onValeur(50.0)`.
3. **`ui/EcranEstimation.kt`** : la lambda du tambour fait
   `maj { it.copy(distanceAllerKm = 50.0) }`.
4. **`ui/AppViewModel.kt` → `majDeplacement()`** : `deplacement` reçoit la copie modifiée,
   puis `Stockage.ecrireBrouillon()` l'enregistre.
5. **`derivedStateOf`** voit que `deplacement` a changé → recalcule
   **`domain/Calculateur.kt` → `calculer()`** : 50 km × 2 × 0,450 €/km = 45,00 €.
6. **Compose** redessine ce qui lit `resultat` : le **listing** (`ListingEstimation`) et le
   **compteur TOTAL** (`BandeauCompteur`), dont les chiffres roulent (`AnimatedContent`).
7. Tu fermes l'application : au prochain lancement, `Stockage.lireBrouillon()` restitue les 50 km.

---

## 12. Exercices pratiques

À faire sur une branche git (`git switch -c exercice`) pour pouvoir tout annuler
(`git switch main`). Après chaque exercice : `./gradlew testDebugUnitTest`, puis **Run ▶**.

1. **Changer une valeur par défaut** — Dans `domain/Models.kt`, passer `tauxHoraireConducteur`
   de 35.0 à 40.0. Désinstaller/réinstaller l'app (les réglages enregistrés sont prioritaires)
   et vérifier dans RÉGLAGES.
2. **Ajouter un taux de TVA** — Ajouter `DOM_REDUIT(2.1, "2,1 % DOM", "Taux réduit DOM")` dans
   l'`enum class TauxTva`. Il apparaît tout seul dans les tambours (grâce à `TauxTva.entries`).
3. **Ajouter une ligne au listing** — Dans `ListingEstimation()`, après « TEMPS DE ROUTE », ajouter
   `ligne("NB PERSONNES", "${1 + d.nbSalaries}")`.
4. **Changer une couleur** — Dans `vintage/Materiaux.kt`, remplacer `bandeVerte` par une teinte
   bleutée (ex. `Color(0xFFD5E3EB)`) : tout le papier listing change.
5. **Écrire un test** — Dans `CalculateurTest.kt`, tester qu'un trajet de 100 km avec 2 salariés,
   1 h de route, taux 35 €/h et 30 €/h donne un temps de route total de 35 + 2 × 30 = 95 € (aller)
   × 2 (retour) = 190 €.
6. **Lire le code avec le débogueur** — Poser un point d'arrêt (clic dans la marge) dans
   `Calculateur.calculer`, lancer l'app en mode **Debug** (🐞), tourner un tambour : observer les
   variables `nbAr`, `kmTotal`, `vehicule` dans le panneau *Variables*.

---

## 13. Glossaire

| Terme | Définition |
|---|---|
| **APK** | fichier d'installation d'une application Android |
| **Composable** | fonction `@Composable` qui décrit une partie de l'interface |
| **Recomposition** | nouvel appel d'une fonction Composable quand l'état qu'elle lit change |
| **État (state)** | donnée observée par Compose (`mutableStateOf`) |
| **ViewModel** | objet qui garde l'état et les actions, et survit à la rotation |
| **Immuable** | qui ne change pas après création (`val`, `data class` + `copy()`) |
| **Lambda** | bloc de code `{ … }` passé comme une valeur |
| **Récepteur** | objet désigné par `this` dans une lambda (`buildList`, `PapierListing`) |
| **Extension** | fonction ajoutée à un type existant (`Modifier.rivets()`) |
| **Null-safety** | interdiction de `null` sauf avec `?` ; opérateurs `?.`, `?:`, `?.let` |
| **Coroutine** | tâche de fond légère (`LaunchedEffect`, `launch`) |
| **Flow** | flux d'événements que l'on collecte (`snapshotFlow … collect`) |
| **Modifier** | chaîne de réglages d'un composant : taille, marge, fond, clic… |
| **dp / sp** | unités de taille / de texte indépendantes de la densité de l'écran |
| **JSON** | format texte de données structurées `{"cle": valeur}` |
| **SharedPreferences** | stockage clé → texte privé de l'application |
| **Gradle** | outil de fabrication (compilation, dépendances, APK) |
| **Dépendance** | bibliothèque externe déclarée dans `app/build.gradle.kts` |
| **BOM** | liste de versions compatibles (Compose BOM) |
| **Manifest** | `AndroidManifest.xml`, carte d'identité de l'application |
| **Ressource** | fichier de `res/` (texte, image, thème), accessible par `R.…` ou `@…` |
| **Intent** | message à Android pour lancer une action (ex. partage) |
| **Test unitaire** | petit programme qui vérifie automatiquement un résultat (JUnit) |
| **MVVM** | architecture Modèle – Vue – VueModèle |

---

*Pour aller plus loin :* [kotlinlang.org/docs](https://kotlinlang.org/docs/home.html) (Kotlin, avec
un bac à sable en ligne) · [developer.android.com/develop/ui/compose](https://developer.android.com/develop/ui/compose)
(Jetpack Compose) · le parcours gratuit *Android Basics with Compose* de Google.
