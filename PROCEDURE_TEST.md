# Procédure de test manuelle — Express Travel (Android)

À dérouler sur le téléphone après chaque version (Android Studio → **Run ▶**).
Cocher `[x]` ce qui est conforme, noter sous la ligne ce qui ne l'est pas (saisie → obtenu / attendu).

Les montants attendus sont ceux du moteur de calcul vérifié par les tests automatiques
(`./gradlew testDebugUnitTest`) : s'ils diffèrent à l'écran, le problème vient de l'affichage
ou des tambours, pas du calcul.

**Avant de commencer — Réglages par défaut** (onglet RÉGLAGES) :
Véhicule : Voiture · 5 CV ·
Thermique · 15 000 km · « mon propre coût » sur NON ·
taux 35,00 €/h (vous) et 30,00 €/h (salarié) · repas 21,40 € · nuit 56,80 € (barème URSSAF) · TVA 0 % ·
imprévus 0 % · gestion 0 % · arrondi 1 €.
Puis onglet ESTIMATION → bouton **RAZ** (à côté de DISTANCE ALLER) → « Remettre à zéro ».

---

## 1. Tambours (saisie)

- [ ] Faire tourner un tambour chiffre : il s'arrête net sur un cran, petite vibration à chaque cran
- [ ] Toucher le haut d'un tambour → recule d'un cran ; le bas → avance d'un cran
- [ ] Tambour des unités de 9 → 0 : il continue sans butée (tambour sans fin)
- [ ] Décimales sur tambours ivoire à chiffres rouges, séparées par une virgule
- [ ] Tambours de liste (TVA, fréquence) : butée en haut et en bas, texte lisible en entier
- [ ] Faire défiler la page en glissant **hors** des tambours : la page défile normalement
- [ ] Le compteur TOTAL en bas « roule » quand le total change
- [ ] Plaque TOTAL HT / TTC fixée par 4 rivets aux coins, les compteurs ne les recouvrent pas

## 2. Barème fiscal (module VÉHICULE de l'onglet RÉGLAGES)

- [ ] Onglet ESTIMATION, module VÉHICULE : résumé seul, sans tambour — `VOITURE 5 CV · THERMIQUE · 0,450 €/KM`
      et la mention « Véhicule modifiable dans l'onglet RÉGLAGES » ; il suit les changements faits dans Réglages

- [ ] 5 CV, 15 000 km, Thermique → coût retenu `0,450` €/km
- [ ] Énergie **Électrique** → `0,540` (majoration +20 %) ; remettre Thermique
- [ ] 5 CV, **4 000 km** → `0,636` ; remettre 15 000 km
- [ ] 7 CV et plus → `0,495` ; remettre 5 CV
- [ ] TYPE et PUISSANCE FISCALE sur la même ligne, PUISSANCE FISCALE jusqu'au bord droit ; intitulés du barème des impôts, lisibles en entier :
      `3 CV et moins`, `4 CV` … `7 CV et plus` ; motos `1 ou 2 CV`, `3, 4 ou 5 CV`, `plus de 5 CV` ; cyclo `50 cm³ ou moins`
- [ ] Type **CYCLO** → puissance `50 cm³ ou moins`, coût `0,198` (15 000 km) ; remettre VOITURE
- [ ] Bouton **PROPRE COÛT** centré dans le panneau, sous CARBURANT / KILOMÉTRAGE ;
      titre « PROPRE COÛT » sur 2 lignes (« PROPRE » / « COÛT ») **à gauche du bouton**, centré sur sa hauteur,
      à 19 dp du bouton (juste hors du halo), jamais écrit lettre par lettre ;
      **NON rouge** par défaut, pas de tambour MON COÛT
- [ ] Appui → **OUI vert**, le tambour MON COÛT apparaît dessous avec `0,450`, modifiable ;
      nouvel appui → **NON rouge**, le tambour disparaît, retour au barème
- [ ] Pendant l'appui, le bouton s'enfonce, s'assombrit et le texte change de teinte
- [ ] KILOMÉTRAGE ANNUEL : bloc de tambours de la même largeur que CARBURANT / ÉNERGIE, même hauteur que les autres
- [ ] Pas de tambour SURCOÛT dans le véhicule ; la gravure du bas renvoie au tableau TRAJET
- [ ] Onglet ESTIMATION, TRAJET : tambour **SURCOÛT CHARGE / REMORQUE** sous TEMPS ALLER ;
      à 0 % → gravure `Coût au km retenu : 0,450 €/km (barème).` ;
      **10 %** → gravure `Coût au km retenu : 0,495 €/km (barème 0,450 €/km + surcoût 10 %)` ;
      avec PROPRE COÛT sur OUI (Réglages), « barème » devient « propre coût » ;
      distance `0100` → véhicule `99,00` ; RAZ → surcoût revient à 0 %

## 2 bis. RAZ, boutons lumineux, forfaits URSSAF

- [ ] Bouton **RAZ** rouge lumineux à droite de DISTANCE ALLER, centré sur le milieu du tambour, exactement
      à la verticale du bouton TEMPS / KM (option B), même taille ; il passe au **vert**
      tant que le doigt est dessus ; relâché → confirmation ; « Annuler » ne change rien ;
      « Remettre à zéro » → distance, temps, péage à 0 ; le véhicule (Réglages) est conservé
- [ ] TRAJET : tambours DISTANCE ALLER et TEMPS ALLER de la même longueur que PÉAGE ALLER
      (roues élargies, hauteur inchangée) ; bords gauche et droit alignés
- [ ] « Nouvelle estimation » (bas de page) → même confirmation
- [ ] Après RAZ : prix d'un repas `021,40`, prix d'une nuit `056,80`, forfait nuit `PROVINCE · 56,80`
- [ ] PARKING / JOUR : 3 chiffres + 2 décimales, aligné sous PRIX D'UNE NUIT
- [ ] Forfait nuit **PARIS 92-93-94** → prix d'une nuit `076,60` ; modifier le prix à la main → `AUTRE PRIX`

## 3. Option A — Forfait aller/retour

Saisie : distance `0100` km · péage `010,00` € · temps `01 H 30` ·
salariés `1` · jours `2` · nuits `1` · repas/jour `2` · repas `015,00` · nuit `080,00` ·
parking `005,00` · TVA `20 % NEUF`.

- [ ] Véhicule `90,00` (200 km × 0,450)
- [ ] Temps de route `105,00` (3 h × 35) ; salarié `90,00` (3 h × 30)
- [ ] Péages `20,00` ; stationnement `10,00` ; repas `120,00` ; hébergement `160,00`
- [ ] **Total HT `595,00`** · TVA `119,00` · **TTC `714,00`**
- [ ] Compteurs du bas : `00595,00` (HT) et `00714,00` (TTC)
- [ ] TVA `0 % FRANCHISE` → seul le HT s'affiche ; le listing indique
      « TVA NON APPLICABLE, ART. 293 B DU CGI »

## 4. Option B — Forfait kilométrique

Nouvelle estimation, touche **B · KM** : distance `0100` · temps `01 H 00` · le reste à 0.

- [ ] Bouton **TEMPS / KM** à droite de MAJORATION, centré sur le tambour, titre à sa gauche (même écart que PROPRE COÛT) ; sur **OUI vert** → listing `TARIF KM HT 0,800 €/KM` ; total HT `160,00`
- [ ] Appui → **NON rouge** → `0,450 €/KM` ; total HT `90,00`

## 5. Option C — Lissage chantier long

Nouvelle estimation, touche **C · CHANTIER** : distance `0050` · temps `00 H 00` ·
durée `012` jours · fréquence **RETOUR CHAQUE WEEK-END** · prix d'une nuit `080,00`.

- [ ] Gravure : `3 aller(s)/retour(s) · 9 nuit(s)`
- [ ] Véhicule `135,00` ; hébergement `720,00` ; **total HT `855,00`**
- [ ] Listing : `PAR JOUR DE CHANTIER 71,25 € HT`
- [ ] Fréquence **RETOUR CHAQUE SOIR**, durée `010` → 10 A/R, 0 nuit, total `450,00`, par jour `45,00`
- [ ] Fréquence **UN SEUL ALLER/RETOUR**, durée `012` → 1 A/R, 11 nuits

## 6. Imprévus, frais de gestion, arrondi

RÉGLAGES : imprévus `10` %, gestion `10` %, arrondi `5 €`.
Option A, distance `0050`, temps `00 H 00`, tout le reste à 0, TVA 0 %.

- [ ] Véhicule `45,00` · imprévus `4,50` · frais de gestion `4,95` · arrondi `0,55`
- [ ] **Total HT `55,00`**
- [ ] Remettre imprévus 0, gestion 0, arrondi 1 €

## 7. Listing, archives, partage

- [ ] Le listing sort de la fente : papier zébré vert, trous d'entraînement, bas déchiré
- [ ] Ruban Dymo : taper un nom de client → majuscules, apparaît dans le listing (CLIENT)
- [ ] **Enregistrer** → bascule sur ARCHIVES, le ticket affiche date, client, option, totaux
- [ ] **Ouvrir** → recharge la saisie dans ESTIMATION
- [ ] **Partager** → menu de partage Android, le texte contient le détail et le total
- [ ] **Suppr.** → confirmation, puis le ticket disparaît
- [ ] Bouton Enregistrer grisé tant que la distance est à 0
- [ ] Sous le listing, grille de 4 boutons de même largeur : **ENREGISTRER** · **PARTAGER** /
      **MODE EMPLOI** · **NOUVELLE ESTIMATION**
- [ ] **Mode emploi** → fenêtre plein écran : plaque MODE D'EMPLOI + FERMER en haut, listing qui défile
      (ce que calcule chaque tableau, ses formules et un exemple chiffré : option de calcul, véhicule,
      trajet, équipe, séjour / chantier, frais sur place, réglages du devis, TVA, résultat), FERMER en bas
- [ ] Zébrage vert régulier jusqu'en bas, y compris sur les paragraphes de plusieurs lignes ;
      aucune ligne de texte à cheval sur une bande
- [ ] FERMER (haut ou bas) ou geste retour → retour à l'estimation, au même endroit de la page
- [ ] Listing d'estimation et tickets des archives : zébrage identique à avant

## 8. Interface et persistance

- [ ] Écran de lancement sombre (pas de flash blanc)
- [ ] Portrait uniquement : tourner le téléphone ne fait pas pivoter l'app
- [ ] Onglets : le bouton actif est enfoncé, voyant ambre allumé
- [ ] Quitter puis rouvrir l'app → réglages et saisie en cours conservés
- [ ] Petit écran (≤ 6,1") : les emplacements passent à la ligne, rien n'est coupé
- [ ] Fluidité des tambours dans RÉGLAGES (page la plus chargée)

---

**Version testée :** ______ **Date :** ______ **Appareil :** S23 Ultra / Android __
