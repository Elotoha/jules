package fr.elotoha.briques;

public final class WorldTest {
    private static final double STEP = 1.0 / 60;

    public static void main(String[] args) {
        assertControls();
        assertBumpsAndReward();
        assertPurchases();
        int combinations = assertCompletable();
        System.out.printf("OK — commandes, freinage, pièces, bonus, achats et %d combinaisons véhicule/parcours.%n", combinations);
    }

    private static void assertControls() {
        World.Race race = new World.Race(World.TRACKS[0], 0, 0, 0);
        race.step(1, false, false);
        check(race.speed == 0, "Le véhicule doit rester arrêté sans accélération.");
        for (int i = 0; i < 80; i++) race.step(STEP, true, false);
        check(race.speed > 0 && race.x > 64, "Accélérer doit faire avancer.");
        for (int i = 0; i < 45; i++) race.step(STEP, true, true);
        check(race.speed == 0, "Le frein doit prendre le dessus et arrêter le véhicule.");
        check(race.coins > 0, "Les pièces sur le trajet doivent être collectées.");
    }

    private static void assertBumpsAndReward() {
        World.Race fast = drive(0, 0, 0, 0, false);
        World.Race careful = drive(0, 0, 0, 0, true);
        check(fast.impacts > 0, "Une entrée rapide doit causer un choc.");
        check(careful.impacts == 0, "Le freinage doit éviter le choc.");
        check(careful.bonus() > fast.bonus(), "Une conduite propre doit améliorer le bonus.");
        int coins = careful.coins;
        double time = careful.seconds;
        careful.step(STEP, true, false);
        check(careful.coins == coins && careful.seconds == time, "L'arrivée doit figer le résultat.");
    }

    private static void assertPurchases() {
        check(World.purchase(14, 15) == -1, "Un prix trop élevé doit être refusé.");
        check(World.purchase(15, 15) == 0, "Le joueur peut dépenser son solde exact.");
        check(World.purchase(33, 15) == 18, "Le prix doit être déduit du solde.");
    }

    private static int assertCompletable() {
        int count = 0;
        for (int track = 0; track < World.TRACKS.length; track++) {
            for (int car = 0; car < World.CARS.length; car++) {
                for (int wheels = 0; wheels < World.WHEELS.length; wheels++) {
                    for (int motor = 0; motor < World.MOTORS.length; motor++) {
                        World.Race race = drive(track, car, wheels, motor, false);
                        check(race.finished, "Chaque combinaison doit pouvoir terminer le parcours.");
                        check(race.coins == race.track.coins.length, "Chaque pièce doit être comptée une seule fois.");
                        count++;
                    }
                }
            }
        }
        return count;
    }

    private static World.Race drive(int track, int car, int wheels, int motor, boolean careful) {
        World.Race race = new World.Race(World.TRACKS[track], car, wheels, motor);
        for (int i = 0; i < 3600 && !race.finished; i++) {
            boolean brake = careful && race.caution() && race.speed >= race.safeSpeed - 8;
            race.step(STEP, true, brake);
        }
        return race;
    }

    private static void check(boolean passed, String message) {
        if (!passed) throw new AssertionError(message);
    }
}
