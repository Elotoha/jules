# Briques en Piste

Jeu Android de course en 2D et en vue de côté. Choisis un pilote, assemble un véhicule en briques et prends le départ à la Base Lunaire.

## Installer le jeu

Télécharge [l’APK](releases/briques-en-piste.apk) sur un appareil sous Android 6.0 ou version ultérieure et ouvre-le pour l’installer. Si Android demande l’autorisation d’installer depuis la source du téléchargement, accorde-la le temps de l’installation. Le jeu fonctionne hors ligne, en mode paysage.

## Jouer

1. Choisis un pilote et la couleur de sa tenue.
2. Choisis un châssis, des roues, un moteur et une peinture. Les pièces du véhicule influencent sa vitesse, son accélération et sa tenue sur les bandes jaunes.
3. Départ pour la Base Lunaire. Maintiens **Accélérer** pour avancer. Maintiens **Freiner** avant les bandes jaunes pour éviter les chocs. Les pièces du trajet sont ramassées au passage et créditées à l’arrivée.
4. Retourne au garage pour débloquer de nouveaux pilotes et châssis avec tes pièces. Termine la Base Lunaire puis le Temple des Nuages pour accéder à la Mégapole Atlas.

Le jeu enregistre sur l’appareil tes choix, tes achats, tes pièces et tes meilleurs temps.

## Compiler et tester

Utilise un JDK 21, Bash, `zip`, Android SDK Platform 35 et Android SDK Build Tools 35.0.0. Indique l’emplacement du SDK dans `ANDROID_SDK_ROOT` ou `ANDROID_HOME`, puis exécute depuis le dossier du dépôt.

```bash
./scripts/test.sh
./scripts/build-apk.sh
```

Le script de compilation signe et vérifie l’APK placé dans `releases/briques-en-piste.apk`. Par défaut, il réutilise la clé locale dans `.signing/` ou en crée une si nécessaire. Pour conserver la compatibilité avec une installation existante, signe les mises à jour avec la même clé et augmente le `versionCode` du manifeste. Le script accepte `BRIQUES_KEYSTORE`, `BRIQUES_KEY_ALIAS` et `BRIQUES_KEY_PASSWORD` pour utiliser une clé fournie par le mainteneur.
