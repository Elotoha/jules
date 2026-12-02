# Briques en Piste

Jeu Android de course en 2D et en vue de côté. Choisis un pilote, assemble un véhicule en briques et prends le départ à la Base Lunaire.

## Installer le jeu

Télécharge [l’APK](releases/briques-en-piste.apk) sur un appareil sous Android 6.0 ou version ultérieure et ouvre-le pour l’installer. Si Android demande l’autorisation d’installer depuis la source du téléchargement, accorde-la le temps de l’installation. Le jeu fonctionne hors ligne, en mode paysage.

## Jouer

1. Utilise les flèches autour du pilote en lévitation pour parcourir les douze personnages. Change séparément son casque, son haut, son bas et sa couleur.
2. Au garage, parcoure les huit châssis en lévitation. Choisis parmi cinq jeux de roues, cinq moteurs et plusieurs peintures. L’adhérence détermine la vitesse sûre sur les bandes jaunes et le blindage amortit les chocs.
3. Maintiens **Accélérer** pour avancer. **Freiner** avant les bandes jaunes te permet de passer sous la vitesse affichée. Un choc fait baisser l’état du véhicule et réduit ses performances. À 0 %, la course est perdue et tu peux réessayer avec un véhicule réparé.
4. Termine le niveau pour conserver les pièces ramassées et débloquer le suivant. Les six niveaux traversent la Base Lunaire, le Temple des Nuages, la Mégapole Atlas, le Canyon Solaire, le Glacier Boréal et la Fonderie Volcanique.
5. Dépense tes pièces pour débloquer des pilotes et des châssis depuis leurs menus de sélection.

Chaque pilote garde sa propre tenue. Le jeu enregistre sur l’appareil tes choix, tes achats, tes pièces, les niveaux débloqués et tes meilleurs temps.

## Compiler et tester

Utilise un JDK 21, Bash, `zip`, Android SDK Platform 35 et Android SDK Build Tools 35.0.0. Indique l’emplacement du SDK dans `ANDROID_SDK_ROOT` ou `ANDROID_HOME`, puis exécute depuis le dossier du dépôt.

```bash
./scripts/test.sh
./scripts/build-apk.sh
```

Le script de compilation signe et vérifie l’APK placé dans `releases/briques-en-piste.apk`. Par défaut, il réutilise la clé locale dans `.signing/` ou en crée une si nécessaire. Pour conserver la compatibilité avec une installation existante, signe les mises à jour avec la même clé et augmente le `versionCode` du manifeste. Le script accepte `BRIQUES_KEYSTORE`, `BRIQUES_KEY_ALIAS` et `BRIQUES_KEY_PASSWORD` pour utiliser une clé fournie par le mainteneur.
