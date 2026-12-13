# Briques en Piste

Jeu Android de course en 2D et en vue de côté. Choisis un pilote, assemble un véhicule en briques et prends le départ à la Base Lunaire.

![Départ sur la Base Lunaire](docs/course-1.8.png)

[Télécharger le ZIP de la version 2.0](releases/Briques-en-Piste-2.0.zip) et extraire l’APK si le téléchargement direct bloque.

## Installer le jeu

Télécharge [l’APK](releases/briques-en-piste.apk) sur un appareil sous Android 6.0 ou version ultérieure et ouvre-le pour l’installer. Si Android demande l’autorisation d’installer depuis la source du téléchargement, accorde-la le temps de l’installation. Le jeu fonctionne hors ligne, en mode paysage.

## Jouer

Dans le garage, choisis ton moteur et tes roues, puis un **Réglage**. Sport équilibre les performances. Sprint donne le départ le plus vif. Cascade augmente la hauteur des sauts et rend les levées plus sensibles. Stable renforce le freinage et amortit les mouvements. La vitesse et l’accélération de base progressent avec les circuits, jusqu’à +12 % sur la Fonderie Volcanique.

1. Appuie sur **Prêt** pour quitter l’écran de lancement musical et entendre le moteur démarrer. Dans les menus, utilise les flèches ou le **Catalogue** pour parcourir les 18 pilotes et les 24 châssis. Chaque pilote garde son casque, son haut, son bas et sa couleur. Le bouton **Son** coupe ou réactive la musique et les bruitages.
2. La course occupe tout l’écran. Utilise les pédales **GAZ** et **FREIN / R** en bas à droite. Maintiens le frein seul pendant une demi-seconde après l’arrêt pour reculer. Appuie sur les deux pédales ensemble pour rester immobile. En descente, la gravité fait avancer le véhicule. Une forte accélération peut soulever légèrement les roues avant.
3. En bas à gauche, **Avant** et **Arrière** soulèvent les roues correspondantes. Quand tu roules au sol, la hauteur et la durée de la levée font monter le bonus. Relâche le bouton pour reposer les roues et le valider. Un retournement met fin à la course. Les pièces et les bonus déjà validés restent dans ton portefeuille.
4. Prends de l’élan sur les tremplins bleus. La vitesse au décollage détermine la portée du saut. Les roues retrouvent leur motricité au contact du sol. Plus la réception est inclinée, plus tu perds de vitesse. Incline le véhicule avant le décollage puis corrige en vol avec le bouton opposé. Une figure suivie d’un atterrissage droit rapporte des pièces et un turbo. Garde **GAZ** enfoncé pour en profiter. Les figures en série augmentent le gain.
5. Termine un niveau pour débloquer le suivant. L’arrivée donne une médaille de bronze, d’argent ou d’or selon ton chrono. Le menu des niveaux affiche les objectifs et tes médailles. Une médaille améliorée crédite les pièces supplémentaires une seule fois.
6. Rejoue un circuit pour défier le fantôme de ta meilleure course enregistrée depuis la version 2.0. Le point turquoise indique sa position. Le bouton **Fantôme** du menu des niveaux masque ou affiche le rival. Le jeu conserve les anciens records et enregistre localement les courses terminées en dix minutes maximum.
7. Les six circuits de la campagne mesurent de 12,5 à 18,2 km et traversent la Base Lunaire, le Temple des Nuages, la Mégapole Atlas, le Canyon Solaire, le Glacier Boréal et la Fonderie Volcanique. Utilise tes pièces pour débloquer des pilotes et des châssis.

## Caldeira

Le septième circuit est disponible dès le départ. Sélectionne **Bonus · Caldeira** juste sous la Base Lunaire. Ce parcours de 15,8 km comporte trois geysers, deux ravins à tremplin fixe, trois tremplins mobiles et une porte.

Les volcans à l’horizon peuvent être au repos ou en éruption. Sur la piste, les braises et les balises rouges annoncent un jet de lave. Attends que les flammes retombent et surveille les balises turquoise. Un contact avec le jet termine la course et les gains déjà acquis restent dans ton portefeuille.

![Jet de lave sur Caldeira](docs/caldeira-vent.png)

![Tremplin mobile et anneau](docs/caldeira-spring.png)

## Réussir les passages difficiles

La barre sous le nom de l’obstacle montre son ouverture actuelle ou la vitesse acquise devant un ravin. Les indications « Passe » et « Démarre » estiment le passage en supposant que tu accélères. Les pentes et les turbos peuvent changer ton temps d’approche.

- **Marteau** — garde une marge pour le freinage et passe quand la tête remonte.
- **Porte** — à 450 m, la voiture déclenche le cycle. Avance jusqu’au capteur puis freine pour laisser le temps à la porte de se lever. Un frottement ralentit la voiture. Un choc frontal à 68 ou moins au compteur permet de repartir après l’arrêt. À grande vitesse, la carrosserie vole en briques.
- **Ravin** — vise au moins 220 au compteur au départ du tremplin. Si l’élan manque, recule avant le bord. Les roues en l’air ne permettent plus d’accélérer.
- **Trajectoire** — les pointillés estiment le trajet du centre de la voiture si tu accélères jusqu’au bord. Le turquoise indique un franchissement probable. Le rose signale une portée insuffisante. Cette aide reste approximative, notamment avec un turbo ou une pente.
- **Tremplin mobile** — la rampe montée sur ressort change d’inclinaison en continu. Cherche le bon moment pour décoller et traverser un anneau doré. Chaque anneau rapporte 12 pièces une seule fois par course.
- **Pont à bascule** — prends suffisamment de recul et vise le moment où le bord du pont est relevé. La hauteur de sortie change la trajectoire.
- **Pièces** — passe à leur hauteur. Une levée ou un saut permet d’atteindre les plus hautes. Repasser au même endroit ne donne jamais deux fois la même pièce dans une course.

Sur les crêtes, la vitesse et la courbure de la piste déterminent si les roues quittent le sol. Après le décollage, la voiture conserve son élan et retombe sous l’effet de la gravité.

Les circuits proposent de cinq à dix obstacles chacun et une musique originale stéréo de 32 mesures par circuit. Le moteur tourne au ralenti à l’arrêt. La pause suspend la musique et le moteur.

Le jeu enregistre sur l’appareil tes tenues, tes achats, tes pièces, les niveaux débloqués, tes meilleurs temps et tes médailles.

## Compiler et tester

Utilise un JDK 21, Bash, `zip`, Android SDK Platform 35 et Android SDK Build Tools 35.0.0. Indique l’emplacement du SDK dans `ANDROID_SDK_ROOT` ou `ANDROID_HOME`, puis exécute depuis le dossier du dépôt.

```bash
./scripts/test.sh
./scripts/build-apk.sh
```

Le script de compilation signe et vérifie l’APK placé dans `releases/briques-en-piste.apk`. Par défaut, il réutilise la clé locale dans `.signing/` ou en crée une si nécessaire. Pour conserver la compatibilité avec une installation existante, signe les mises à jour avec la même clé et augmente le `versionCode` du manifeste. Le script accepte `BRIQUES_KEYSTORE`, `BRIQUES_KEY_ALIAS` et `BRIQUES_KEY_PASSWORD` pour utiliser une clé fournie par le mainteneur.

Les sons originaux sont inclus dans le dépôt. Pour régénérer les bruitages et le thème de lancement, lance `python3 scripts/generate-audio.py`. Les sept boucles de course se génèrent avec `python3 scripts/generate-music.py` (NumPy et FFmpeg avec libvorbis).
