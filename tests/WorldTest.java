package fr.elotoha.briques;

public final class WorldTest {
    private static final double STEP = 1.0 / 60;

    public static void main(String[] args) {
        assertReplay();
        assertControls();
        assertGravity();
        assertHandling();
        assertOutfits();
        assertRollover(true);
        assertRollover(false);
        assertPurchases();
        assertTricks();
        assertWheelFigures();
        assertMedals();
        int combinations = 0;
        for (World.Setup setup : World.Setup.values()) combinations += assertCompletable(setup);
        System.out.printf("OK — commandes, levées avant/arrière, sauts, turbo, médailles, pièces et %d combinaisons véhicule/niveau.%n", combinations);
    }

    private static void assertReplay() {
        for (int level = 0; level < World.TRACKS.length; level++) {
            World.Race original = create(level, 0, 0, 0);
            World.Replay first = new World.Replay(original, "");
            for (int i = 0; i < 30000 && !original.isOver(); i++) {
                first.step(true, i < 60, i >= 130 && i < 152, i >= 260 && i < 280);
            }
            String saved = first.improvement();
            check(saved != null, "Premier parcours enregistré");
            World.Replay replay = new World.Replay(create(level, 1, 1, 1), saved);
            World.Race reference = create(level, 0, 0, 0);
            for (int i = 0; i < saved.length() - 3; i++) {
                reference.step(World.Replay.STEP, true, i < 60, i >= 130 && i < 152, i >= 260 && i < 280);
                replay.step(false, true, false, false);
                check(reference.x == replay.ghost.x && reference.pitch == replay.ghost.pitch
                    && reference.airHeight() == replay.ghost.airHeight(), "Trajectoire fidèle");
            }
            check(replay.ghost.finished && replay.player.collected() == 0, "Fantôme indépendant");
            for (int i = 0; i < 30000 && !replay.player.isOver(); i++) replay.step(true, false, false, false);
            check(replay.player.finished && replay.improvement() == null, "Temps plus lent ignoré");
            World.Replay fast = new World.Replay(create(level, 0, 0, 0), saved);
            for (int i = 0; i < 30000 && !fast.player.isOver(); i++) fast.step(true, false, false, false);
            check(fast.improvement() != null, "Meilleur temps remplacé");
            World.Replay crash = new World.Replay(create(level, 0, 0, 0), saved);
            for (int i = 0; i < 500 && !crash.player.isOver(); i++) crash.step(true, false, true, false);
            check(crash.player.rolledOver && crash.improvement() == null, "Défaite ignorée");
        }
    }

    private static void assertControls() {
        World.Race race = create(0, 0, 0, 0);
        race.step(1, false, false, false, false);
        check(race.speed == 0, "Sur le plat, le véhicule reste arrêté.");
        for (int i = 0; i < 80; i++) race.step(STEP, true, false, false, false);
        check(race.speed > 0 && race.x > 70, "Accélérer doit faire avancer.");
        check(race.pitch > 7 && race.pitch < 25, "Une accélération forte lève légèrement les roues avant.");
        for (int i = 0; i < 45; i++) race.step(STEP, true, true, false, false);
        check(race.speed == 0, "Le frein doit prendre le dessus et arrêter le véhicule.");
        check(race.coins > 0, "Les pièces sur le trajet doivent être collectées.");
        for (int i = 0; i < 25; i++) race.step(STEP, false, false, true, false);
        check(race.pitch > 10, "La commande de gauche doit lever l’avant.");
        for (int i = 0; i < 100; i++) race.step(STEP, false, false, false, false);
        check(Math.abs(race.pitch) < 1 && !race.isOver(), "Relâcher fait revenir les roues au sol.");
        for (int i = 0; i < 25; i++) race.step(STEP, false, false, false, true);
        check(race.pitch < -10, "L’autre commande doit lever l’arrière.");
    }

    private static void assertHandling() {
        double dt = World.Replay.STEP;
        World.Race coast = create(0, 0, 0, 0);
        coast.speed = coast.vehicle.topSpeed + 55;
        coast.boost = dt;
        double before = coast.speed;
        coast.step(dt, true, false, false, false);
        check(coast.speed < before && coast.speed > before - 1, "Le turbo se dissipe sans coup de frein.");

        for (boolean front : new boolean[]{true, false}) {
            World.Race lift = create(0, 0, 0, 0);
            lift.speed = 80;
            for (int i = 0; i < 120; i++) lift.step(dt, true, false, front, !front);
            double angle = Math.abs(lift.pitch);
            check(angle > 48 && angle < 60, "Une seconde laisse une marge de correction.");
            for (int i = 0; i < 22; i++) lift.step(dt, true, false, !front, front);
            check(Math.abs(lift.pitch) < angle, "Une contre-pression corrige la rotation.");
            for (int i = 0; i < 140; i++) lift.step(dt, true, false, false, false);
            check(!lift.rolledOver && lift.wheelFigures == 1, "Une correction préserve la levée.");
        }

        for (boolean front : new boolean[]{true, false}) {
            World.Race floating = create(0, 0, 0, 0);
            floating.airborne = true;
            floating.altitude = 120;
            for (int i = 0; i < 50; i++) floating.step(dt, false, false, front, !front);
            check(floating.pitch == 0, "Aucune levée sans appui au sol.");
        }
        for (World.Setup setup : World.Setup.values()) {
            World.Race run = new World.Race(World.TRACKS[0], new World.Vehicle(0, 0, 0, 0, setup));
            World.Replay recorder = new World.Replay(run, "");
            for (int i = 0; i < 16000 && !run.isOver(); i++) recorder.step(true, false, false, false);
            World.Replay next = new World.Replay(create(0, 0, 0, 0), recorder.improvement());
            check(next.ghost.vehicle.setup == setup, "Le fantôme conserve le réglage.");
        }
        double previousRange = 0;
        for (int speed : new int[]{120, 150, 190, 240}) {
            World.Race jump = create(0, 0, 0, 0);
            jump.x = jump.track.ramps[0] - 0.1;
            jump.speed = speed;
            double start = jump.x;
            jump.step(dt, false, false, false, false);
            check(jump.airborne, "Départ du tremplin");
            for (int i = 0; i < 360 && jump.airborne; i++) {
                jump.step(dt, false, true, false, false);
            }
            check(!jump.airborne && jump.speed > speed * 0.92, "Freiner en vol conserve l’élan.");
            check(jump.x - start > previousRange + 40, "La vitesse allonge le saut.");
            previousRange = jump.x - start;
        }

        double last = 180;
        for (int angle : new int[]{22, 35, 55}) {
            World.Race landing = create(0, 0, 0, 0);
            landing.airborne = true;
            landing.flightSeconds = 0.6;
            landing.verticalSpeed = -125;
            landing.speed = 180;
            landing.pitch = angle;
            landing.step(dt, false, false, false, false);
            check(!landing.rolledOver && landing.speed < last, "La perte augmente avec l’angle.");
            if (angle == 22) check(landing.speed > 175, "Une petite erreur coûte peu.");
            last = landing.speed;
        }
    }

    private static void assertGravity() {
        World.Race race = create(0, 0, 0, 0);
        race.x = 590;
        check(race.track.slope(race.x) < -0.3, "Le point d’essai doit être en descente.");
        for (int i = 0; i < 60; i++) race.step(STEP, false, false, false, false);
        check(race.x > 600 && race.speed > 30, "Le véhicule avance et accélère seul dans une descente.");
        for (int i = 0; i < 60; i++) race.step(STEP, false, true, false, false);
        check(race.speed == 0, "Le frein immobilise le véhicule en descente.");
    }

    private static void assertOutfits() {
        World.Outfit original = new World.Outfit(2, 4, 0, 0, 0);
        check(original.pilot.name.equals("Ombre") && original.color == World.BLUE, "Préserve les anciens profils.");
        check(original.helmet == 2 && original.top == 2 && original.bottom == 2, "Charge les pièces d'origine.");
        World.Outfit helmetOnly = new World.Outfit(2, 4, 5, 0, 0);
        check(helmetOnly.helmet == 5 && helmetOnly.top == 2 && helmetOnly.bottom == 2, "Le casque est indépendant.");
        World.Outfit custom = new World.Outfit(2, 4, 8, 7, 6);
        check(custom.helmet == 8 && custom.top == 7 && custom.bottom == 6, "Les nouvelles pièces se combinent avec les anciennes.");
        for (int i = 0; i < World.PILOTS.length; i++) {
            World.Outfit outfit = new World.Outfit(i, 0, 0, 0, 0);
            check(outfit.helmet < World.HELMETS.length && outfit.top < World.TOPS.length,
                "Les pièces d’origine des pilotes doivent exister.");
        }
    }

    private static void assertRollover(boolean front) {
        World.Race race = create(0, 0, 0, 0);
        for (int i = 0; i < 270; i++) race.step(STEP, true, false, false, false);
        for (int i = 0; i < 180 && !race.isOver(); i++) race.step(STEP, true, false, front, !front);
        check(race.rolledOver && !race.finished && race.speed == 0, "Un retournement arrête immédiatement la course.");
        check(front ? race.pitch > 85 : race.pitch < -85, "Le retournement suit la direction de la levée.");
        check(race.coins > 0 && race.reward() == race.coins && race.bonus() == 0, "Toutes les pièces sont conservées.");
        double position = race.x;
        double time = race.seconds;
        int reward = race.reward();
        race.step(STEP, true, false, true, true);
        check(race.x == position && race.seconds == time && race.reward() == reward, "Le résultat reste figé après le retournement.");
        check(!create(0, 0, 0, 0).isOver(), "Réessayer commence une nouvelle course.");
    }

    private static void assertPurchases() {
        check(World.purchase(14, 15) == -1, "Un prix trop élevé doit être refusé.");
        check(World.purchase(15, 15) == 0, "Le joueur peut dépenser son solde exact.");
        check(World.purchase(33, 15) == 18, "Le prix doit être déduit du solde.");
        check(World.CARS.length <= Integer.SIZE && World.PILOTS.length <= Integer.SIZE, "Les achats tiennent dans les masques de sauvegarde.");
    }

    private static void assertTricks() {
        World.Race slow = create(0, 0, 0, 0);
        slow.x = slow.track.ramps[0] - 4;
        slow.speed = 25;
        for (int i = 0; i < 30; i++) slow.step(STEP, false, false, false, false);
        check(slow.x > slow.track.ramps[0] && slow.jumps == 0, "Traverser un tremplin au ralenti ne fait pas décoller.");

        World.Race race = create(0, 0, 0, 0);
        double height = 0;
        for (int i = 0; i < 1800 && race.tricks < 2 && !race.isOver(); i++) {
            boolean tilt = !race.airborne && race.nextRamp < race.track.ramps.length
                && race.track.ramps[race.nextRamp] - race.x < race.speed * 0.55;
            race.step(STEP, true, false, tilt, false);
            height = Math.max(height, race.airHeight());
        }
        check(race.jumps >= 2 && height > 30, "Les tremplins soulèvent réellement le véhicule.");
        check(race.tricks == 2 && race.cleanLandings >= 2 && race.streak == 2, "Incliner puis relâcher valide une série.");
        check(race.stuntCoins == 14 && race.boost > 2, "Les figures rapportent 6 puis 8 pièces et déclenchent un turbo.");
        for (int i = 0; i < 120 && !race.isOver(); i++) race.step(STEP, true, false, false, false);
        check(race.speed > race.vehicle.topSpeed + 30, "Le turbo améliore réellement la vitesse.");
        for (int i = 0; i < 160 && !race.isOver(); i++) race.step(STEP, true, false, true, false);
        check(race.rolledOver && race.reward() == race.coins + 14, "La casse conserve le gain des figures.");

        World.Race straight = create(0, 0, 0, 0);
        World.Race styled = create(0, 0, 0, 0);
        for (int i = 0; i < 6000 && !(straight.isOver() && styled.isOver()); i++) {
            straight.step(STEP, true, false, false, false);
            boolean tilt = !styled.airborne && styled.nextRamp < styled.track.ramps.length
                && styled.track.ramps[styled.nextRamp] - styled.x < styled.speed * 0.55;
            styled.step(STEP, true, false, tilt, false);
        }
        check(straight.finished && styled.finished && styled.seconds < straight.seconds && styled.tricks > 0,
            "Une course avec des figures peut améliorer le chrono.");
    }

    private static void assertWheelFigures() {
        World.Race front = driveWheelFigure(true, 0.55);
        World.Race rear = driveWheelFigure(false, 0.55);
        World.Race higher = driveWheelFigure(true, 0.74);
        check(front.lastWheelDirection == 1 && rear.lastWheelDirection == -1, "Les deux essieux rapportent des pièces.");
        check(higher.wheelCoins > front.wheelCoins, "Une levée plus haute rapportera davantage.");
        check(front.collected() == front.coins + front.wheelCoins, "Le bonus rejoint les pièces ramassées.");
        int originalCoins = front.wheelCoins;
        while (front.x < 900 && !front.isOver()) front.step(STEP, true, false, false, false);
        for (int i = 0; i < 160 && !front.isOver(); i++) front.step(STEP, true, false, true, false);
        check(front.rolledOver && front.wheelCoins == originalCoins, "Le retournement conserve les levées déjà validées.");
        check(front.reward() == front.coins + originalCoins, "La tentative interrompue ne crée aucun doublon.");

        World.Race score = create(0, 0, 0, 0);
        score.wheelSeconds = 0.5;
        score.wheelPeak = 35;
        score.wheelHeightIntegral = 13;
        int original = score.wheelBonus();
        score.wheelSeconds = 0.9;
        check(score.wheelBonus() > original, "La durée seule augmente le gain.");
        score.wheelSeconds = 0.5;
        score.wheelPeak = 54;
        check(score.wheelBonus() > original, "Une hauteur de pointe supérieure augmente le gain.");

        World.Race still = create(0, 0, 0, 0);
        for (int i = 0; i < 38; i++) still.step(STEP, false, false, true, false);
        for (int i = 0; i < 80; i++) still.step(STEP, false, false, false, false);
        check(still.wheelCoins == 0 && !still.isOver(), "Une levée à l’arrêt ne crédite pas de bonus.");
    }

    private static World.Race driveWheelFigure(boolean front, double duration) {
        World.Race race = create(0, 0, 0, 0);
        race.speed = 80;
        for (int i = 0; i < Math.round(duration / STEP); i++) {
            race.step(STEP, true, false, front, !front);
        }
        check(race.wheelDirection != 0 && race.wheelCoins == 0, "Le compteur évolue avant la validation.");
        for (int i = 0; i < 105 && race.wheelFigures == 0 && !race.isOver(); i++) {
            race.step(STEP, true, false, false, false);
        }
        check(race.wheelFigures == 1 && race.wheelCoins > 0, "Reposer les roues valide un seul bonus.");
        return race;
    }

    private static void assertMedals() {
        for (World.Track track : World.TRACKS) {
            check(track.medal(0) == World.Medal.NONE, "Un abandon ne rapporte pas de médaille.");
            check(track.medal(track.goldTime()) == World.Medal.GOLD, "Le chrono affiché pour l’or suffit.");
            check(track.medal(track.goldTime() + 49) == World.Medal.GOLD, "La médaille correspond au dixième affiché.");
            check(track.medal(track.goldTime() + 50) == World.Medal.SILVER, "Juste après l’or, le joueur reçoit l’argent.");
            check(track.medal(track.silverTime() + 50) == World.Medal.BRONZE, "Une arrivée plus lente reçoit le bronze.");
        }
        check(World.Medal.BRONZE.upgradePrize(World.Medal.NONE) == 10, "La première médaille rapporte un prix.");
        check(World.Medal.GOLD.upgradePrize(World.Medal.SILVER) == 25, "Une amélioration ajoute la différence du prix.");
        check(World.Medal.SILVER.upgradePrize(World.Medal.SILVER) == 0, "Une médaille déjà acquise ne paie pas deux fois.");
        check(World.Medal.BRONZE.upgradePrize(World.Medal.GOLD) == 0, "Une course plus lente ne retire pas de prix.");
    }

    private static int assertCompletable(World.Setup setup) {
        int count = 0;
        for (int track = 0; track < World.TRACKS.length; track++) {
            check(World.TRACKS[track].length >= 12000, "Chaque tracé doit durer plus de douze kilomètres.");
            for (int car = 0; car < World.CARS.length; car++) {
                for (int wheels = 0; wheels < World.WHEELS.length; wheels++) {
                    for (int motor = 0; motor < World.MOTORS.length; motor++) {
                        World.Race race = new World.Race(World.TRACKS[track], new World.Vehicle(car, wheels, motor, 0, setup));
                        for (int frame = 0; frame < 14400 && !race.isOver(); frame++) {
                            race.step(STEP, true, false, false, false);
                        }
                        if (!race.finished || race.coins != race.track.coins.length || race.jumps == 0
                            || race.cleanLandings == 0 || race.reward() <= race.coins) {
                            throw new AssertionError("Termine avec toutes les pièces et le bonus : niveau "
                                + (track + 1) + ", châssis " + car + ", roues " + wheels + ", moteur " + motor);
                        }
                        count++;
                    }
                }
            }
        }
        return count;
    }

    private static World.Race create(int track, int car, int wheels, int motor) {
        return new World.Race(World.TRACKS[track], new World.Vehicle(car, wheels, motor, 0));
    }

    private static void check(boolean passed, String message) {
        if (!passed) throw new AssertionError(message);
    }
}
