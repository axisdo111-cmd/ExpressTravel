# Express Travel — Android

Estimation des **frais de déplacement** pour établir des devis « au plus juste »,
destinée aux **auto-entrepreneurs** (artisans, dépanneurs, prestataires…).

- Kotlin + Jetpack Compose, **smartphone uniquement**, **portrait**, 100 % **hors ligne**
- Optimisée pour Samsung Galaxy S23 Ultra et les écrans plus petits (≥ 360 dp)
- Design **vintage** : plaques d'acier brossé rivetées, rack encastré, saisie par **tambours rotatifs**,
  boutons-poussoirs lumineux, résultat imprimé sur **papier listing**, total sur compteur mécanique

## Fonctionnalités

| Domaine | Détail |
|---|---|
| **Options de calcul** | **A** forfait aller/retour · **B** forfait kilométrique (tarif HT au km, temps de route inclus ou non) · **C** lissage chantier long (retour chaque soir / chaque week-end / un seul A/R, coût lissé par jour) |
| **Véhicule** | Voiture, moto, cyclomoteur · puissance fiscale · thermique / électrique · kilométrage annuel · coût au km personnel (bouton OUI/NON) — réglé dans l'onglet Réglages, résumé dans l'Estimation |
| **Barème fiscal** | Barème kilométrique officiel (BOFiP BOI-BAREME-000001, arrêté du 27/03/2023, en vigueur pour la déclaration 2026) : usure, carburant, assurance, entretien, pneus · majoration +20 % électrique |
| **Trajet** | Distance aller, temps de route (h/min), péage aller, surcoût charge / remorque (propre au déplacement), bouton **RAZ** |
| **Équipe** | Salariés accompagnants, taux horaires (vous / salarié), majoration du temps (heures sup., nuit, week-end) |
| **Frais sur place** | Repas, hébergement (par personne), stationnement · valeurs par défaut **URSSAF 2026 grand déplacement** : repas 21,40 €, nuit 56,80 € (province) / 76,60 € (Paris, 92, 93, 94) |
| **Devis** | Imprévus %, frais de gestion %, arrondi du HT au supérieur (1 / 5 / 10 €) |
| **TVA** | 0 % franchise (mention art. 293 B du CGI) · 5,5 % rénovation énergétique · 8,5 % DOM · 10 % rénovation · 20 % neuf · taux libre 0–20 % |
| **Résultat** | Listing détaillé ligne par ligne, total HT/TTC, partage texte (mail, SMS, WhatsApp…), archives (ouvrir, partager, supprimer) |

Les réglages, la saisie en cours et les archives sont conservés sur le téléphone (aucune donnée envoyée).

## Apprendre / comprendre le code

- [`docs/COURS.md`](docs/COURS.md) : cours sur Kotlin, Jetpack Compose, Gradle et XML, illustré par le code
  de l'application (architecture, parcours d'un geste de bout en bout, exercices, glossaire).
- Chaque fichier source commence par un en-tête **RÔLE / MÉTHODE / DÉBOGAGE** ; chaque classe et fonction
  est documentée, et les lignes qui utilisent une notion Kotlin ou Compose sont commentées.

## Structure

```
app/src/main/java/com/perso/expresstravel
├── domain/                  ── calculs en Kotlin pur (aucune dépendance Android, testables seuls)
│   ├── Bareme.kt            barème kilométrique fiscal (voitures, motos, cyclomoteurs)
│   ├── Models.kt            Vehicule, Reglages, Deplacement, Resultat, options A/B/C, TVA, arrondi,
│   │                        forfaits URSSAF (BaremeUrssaf, ZoneHebergement)
│   ├── Calculateur.kt       moteur : km, temps, péages, repas, nuits, imprévus, marge, arrondi, TVA
│   ├── Format.kt            formats français (€, km, heures)
│   └── Resume.kt            texte partagé
├── data/Stockage.kt         réglages, brouillon et archives (SharedPreferences + JSON, migrations)
└── ui/
    ├── MainActivity.kt      plaque titre, compteur TOTAL riveté, commutateur d'onglets, partage
    ├── AppViewModel.kt      état de l'application
    ├── EcranEstimation.kt   saisie (modules de rack) + listing
    ├── EcranHistorique.kt   archives (tickets de listing)
    ├── EcranReglages.kt     véhicule, taux horaires, valeurs par défaut, devis
    ├── PanneauVehicule.kt   sous-plaque véhicule (partagée Estimation / Réglages)
    └── vintage/             ── composants du design
        ├── Materiaux.kt     palette, acier brossé, châssis, rivets, encastrement, relief
        ├── Rouleau.kt       tambours rotatifs (chiffres, entiers, listes), aimantation + haptique
        ├── Commandes.kt     module de rack, emplacements, touches A/B/C, boutons lumineux OUI/NON et RAZ,
        │                    ruban Dymo, compteur mécanique
        └── Listing.kt       papier listing (bandes vertes, picots, pointillés, bas déchiré)

app/src/test/java/com/perso/expresstravel/domain
├── BaremeOfficielTest.kt    chaque formule du barème officiel, dans ses 3 tranches
├── CalculateurTest.kt       moteur de calcul (options, arrondi, saisie)
└── ProcedureTest.kt         valeurs attendues de PROCEDURE_TEST.md
```

**Déboguer un montant** : tout passe par `Calculateur.calculer(reglages, deplacement)`.

## Mises à jour annuelles

| Quoi | Où | Source |
|---|---|---|
| Barème kilométrique | `domain/Bareme.kt` (tables `voitures`, `motos`, `cyclomoteur`) + `BaremeOfficielTest.kt` | [BOFiP BOI-BAREME-000001](https://bofip.impots.gouv.fr/bofip/2185-PGP.html) |
| Forfaits repas / hébergement | `domain/Models.kt` → `BaremeUrssaf` | [Urssaf – frais professionnels](https://www.urssaf.fr/accueil/outils-documentation/taux-baremes/frais-professionnels.html) |

## Compiler / tester

Prérequis : Android Studio (JDK intégré `jbr`), Android SDK 37, minSdk 26.

```bash
./gradlew testDebugUnitTest    # tests automatiques du calcul
./gradlew assembleDebug        # APK : app/build/outputs/apk/debug/app-debug.apk
```

Sous Linux, si `java` du système n'est pas compatible :
`JAVA_HOME=/opt/android-studio/jbr ./gradlew testDebugUnitTest`

**Tester sur le téléphone** : Android Studio → choisir l'appareil → **Run ▶**,
puis dérouler la procédure manuelle [`PROCEDURE_TEST.md`](PROCEDURE_TEST.md).

## Icône

- `ExpressTravel.jpeg` : image d'origine du logo
- `ExpressTravel-logo.png` : logo détouré (sans marge blanche, coins arrondis transparents)
- Icône **adaptative** (`res/mipmap-anydpi-v26/ic_launcher.xml`) : premier plan `drawable-nodpi/ic_launcher_foreground.png`
  (logo sur 64 dp dans une toile de 108 dp) + fond `drawable/ic_launcher_background.xml` (dégradé bleu du logo) ;
  la forme (squircle Samsung, cercle…) est appliquée par le téléphone, sans pastille blanche.

## Fichiers non versionnés

Voir `.gitignore` : dossiers de compilation (`build/`, `.gradle/`, `.kotlin/`), configuration
locale (`local.properties`, `.idea/`), APK/AAB et **clés de signature** (`*.jks`, `*.keystore`,
`keystore.properties`) — à conserver en lieu sûr, hors du dépôt.
# ExpressTravel
