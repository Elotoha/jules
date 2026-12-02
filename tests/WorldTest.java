package fr.elotoha.briques;

public final class WorldTest {
    private static final double STEP = 1.0 / 60;

    public static void main(String[] args) {
        assertControls();
        assertGravity();
        assertOutfits();
        assertRollover(true);
        assertRollover(false);
        assertPurchases();
        assertTricks();
        assertMedals();
        int combinations = assertCompletable();
        System.out.printf("OK — commandes, sauts, figures, turbo, médailles, pièces et %d combinaisons véhicule/niveau.%n", combinations);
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
        for (int i = 0; i < 180; i++) race.step(STEP, true, false, false, false);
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
            boolean tilt = race.airborne && race.flightSeconds < 0.39;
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
            boolean tilt = styled.airborne && styled.flightSeconds < 0.39;
            styled.step(STEP, true, false, tilt, false);
        }
        check(straight.finished && styled.finished && styled.seconds < straight.seconds && styled.tricks > 0,
            "Une course avec des figures peut améliorer le chrono.");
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

    private static int assertCompletable() {
        int count = 0;
        for (int track = 0; track < World.TRACKS.length; track++) {
            check(World.TRACKS[track].length >= 12000, "Chaque tracé doit durer plus de douze kilomètres.");
            for (int car = 0; car < World.CARS.length; car++) {
                for (int wheels = 0; wheels < World.WHEELS.length; wheels++) {
                    for (int motor = 0; motor < World.MOTORS.length; motor++) {
                        World.Race race = create(track, car, wheels, motor);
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
