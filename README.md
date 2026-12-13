# Briques en Piste

Jeu Android de course en 2D et en vue de côté. Choisis un pilote, assemble un véhicule en briques et prends le départ à la Base Lunaire.

![Départ sur la Base Lunaire](docs/course-1.7.png)

[Télécharger le ZIP de la version 1.7](releases/Briques-en-Piste-1.7.zip) et extraire l’APK si le téléchargement direct bloque.

## Installer le jeu

Télécharge [l’APK](releases/briques-en-piste.apk) sur un appareil sous Android 6.0 ou version ultérieure et ouvre-le pour l’installer. Si Android demande l’autorisation d’installer depuis la source du téléchargement, accorde-la le temps de l’installation. Le jeu fonctionne hors ligne, en mode paysage.

## Jouer

Dans le garage, choisis ton moteur et tes roues, puis un **Réglage**. Sport équilibre les performances. Sprint donne le départ le plus vif. Cascade augmente la hauteur des sauts et rend les levées plus sensibles. Stable renforce le freinage et amortit les mouvements. La vitesse et l’accélération de base progressent avec les circuits, jusqu’à +12 % sur le dernier.

1. Appuie sur **Prêt** pour quitter l’écran de lancement musical et entendre le moteur démarrer. Dans les menus, utilise les flèches ou le **Catalogue** pour parcourir les 18 pilotes et les 24 châssis. Chaque pilote garde son casque, son haut, son bas et sa couleur. Le bouton **Son** coupe ou réactive la musique et les bruitages.
2. La course occupe tout l’écran. Maintiens les boutons ronds **Accélérer** ou **Freiner** en bas à droite. En descente, la gravité fait avancer le véhicule. Une forte accélération peut soulever légèrement les roues avant.
3. En bas à gauche, **Avant** et **Arrière** soulèvent les roues correspondantes. Quand tu roules au sol, la hauteur et la durée de la levée font monter le bonus. Relâche le bouton pour reposer les roues et le valider. Un retournement met fin à la course. Les pièces et les bonus déjà validés restent dans ton portefeuille.
4. Prends de l’élan sur les tremplins bleus. La vitesse au décollage détermine la portée du saut. Les roues retrouvent leur motricité au contact du sol. Plus la réception est inclinée, plus tu perds de vitesse. Incline le véhicule avant le décollage puis corrige en vol avec le bouton opposé. Une figure suivie d’un atterrissage droit rapporte des pièces et un turbo. Garde **Accélérer** enfoncé pour en profiter. Les figures en série augmentent le gain.
5. Termine un niveau pour débloquer le suivant. L’arrivée donne une médaille de bronze, d’argent ou d’or selon ton chrono. Le menu des niveaux affiche les objectifs et tes médailles. Une médaille améliorée crédite les pièces supplémentaires une seule fois.
6. Rejoue un circuit pour défier le fantôme de ta meilleure course enregistrée depuis la version 1.7. Le point turquoise indique sa position. Le bouton **Fantôme** du menu des niveaux masque ou affiche le rival. Le jeu conserve les anciens records et enregistre localement les courses terminées en dix minutes maximum.
6. Les six circuits mesurent de 12,5 à 18,2 km et traversent la Base Lunaire, le Temple des Nuages, la Mégapole Atlas, le Canyon Solaire, le Glacier Boréal et la Fonderie Volcanique. Utilise tes pièces pour débloquer des pilotes et des châssis.

Le jeu enregistre sur l’appareil tes tenues, tes achats, tes pièces, les niveaux débloqués, tes meilleurs temps et tes médailles.

## Compiler et tester

Utilise un JDK 21, Bash, `zip`, Android SDK Platform 35 et Android SDK Build Tools 35.0.0. Indique l’emplacement du SDK dans `ANDROID_SDK_ROOT` ou `ANDROID_HOME`, puis exécute depuis le dossier du dépôt.

```bash
./scripts/test.sh
./scripts/build-apk.sh
```

Le script de compilation signe et vérifie l’APK placé dans `releases/briques-en-piste.apk`. Par défaut, il réutilise la clé locale dans `.signing/` ou en crée une si nécessaire. Pour conserver la compatibilité avec une installation existante, signe les mises à jour avec la même clé et augmente le `versionCode` du manifeste. Le script accepte `BRIQUES_KEYSTORE`, `BRIQUES_KEY_ALIAS` et `BRIQUES_KEY_PASSWORD` pour utiliser une clé fournie par le mainteneur.

Les sons originaux sont inclus dans le dépôt. Pour régénérer les fichiers audio, lance `python3 scripts/generate-audio.py`.
