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
        int combinations = assertCompletable();
        System.out.printf("OK — quatre commandes, descente, retournement, pièces et %d combinaisons véhicule/niveau.%n", combinations);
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
                        if (!race.finished || race.coins != race.track.coins.length || race.reward() <= race.coins) {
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
