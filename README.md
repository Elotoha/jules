# Briques en Piste

Jeu Android de course en 2D et en vue de côté. Choisis un pilote, assemble un véhicule en briques et prends le départ à la Base Lunaire.

## Installer le jeu

Télécharge [l’APK](releases/briques-en-piste.apk) sur un appareil sous Android 6.0 ou version ultérieure et ouvre-le pour l’installer. Si Android demande l’autorisation d’installer depuis la source du téléchargement, accorde-la le temps de l’installation. Le jeu fonctionne hors ligne, en mode paysage.

## Jouer

1. Après le chargement musical, utilise les flèches pour parcourir les 18 pilotes et les 24 châssis. Chaque pilote garde son casque, son haut, son bas et sa couleur. Le bouton **Son** coupe ou réactive la musique et les bruitages.
2. En course, maintiens **Accélérer** ou **Freiner** à droite. En descente, la gravité fait avancer le véhicule. Une forte accélération peut soulever légèrement les roues avant.
3. À gauche, **Lever l’avant** et **Lever l’arrière** te permettent de basculer le véhicule. Relâche le bouton pour retrouver ton équilibre. Un retournement met fin à la course. Les pièces ramassées restent dans ton portefeuille, même si tu te retournes ou quittes la course.
4. Termine un niveau pour débloquer le suivant. Les six circuits mesurent de 12,5 à 18,2 km et traversent la Base Lunaire, le Temple des Nuages, la Mégapole Atlas, le Canyon Solaire, le Glacier Boréal et la Fonderie Volcanique.
5. Dépense tes pièces pour débloquer des pilotes et des châssis dans leurs menus de sélection.

Le jeu enregistre sur l’appareil tes tenues, tes achats, tes pièces, les niveaux débloqués et tes meilleurs temps. Les circuits allongés ont leurs propres chronos.

## Compiler et tester

Utilise un JDK 21, Bash, `zip`, Android SDK Platform 35 et Android SDK Build Tools 35.0.0. Indique l’emplacement du SDK dans `ANDROID_SDK_ROOT` ou `ANDROID_HOME`, puis exécute depuis le dossier du dépôt.

```bash
./scripts/test.sh
./scripts/build-apk.sh
```

Le script de compilation signe et vérifie l’APK placé dans `releases/briques-en-piste.apk`. Par défaut, il réutilise la clé locale dans `.signing/` ou en crée une si nécessaire. Pour conserver la compatibilité avec une installation existante, signe les mises à jour avec la même clé et augmente le `versionCode` du manifeste. Le script accepte `BRIQUES_KEYSTORE`, `BRIQUES_KEY_ALIAS` et `BRIQUES_KEY_PASSWORD` pour utiliser une clé fournie par le mainteneur.

Les sons originaux sont inclus dans le dépôt. Pour régénérer les fichiers audio, lance `python3 scripts/generate-audio.py`.
