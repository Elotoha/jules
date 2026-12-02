package fr.elotoha.briques;

public final class WorldTest {
    private static final double STEP = 1.0 / 60;

    public static void main(String[] args) {
        assertControls();
        assertOutfits();
        assertDamageAndWreck();
        assertPartialDamage();
        assertPurchases();
        int combinations = assertCompletable();
        System.out.printf("OK — tenue, commandes, dégâts, casse, achats et %d combinaisons véhicule/niveau.%n", combinations);
    }

    private static void assertControls() {
        World.Race race = create(0, 0, 0, 0);
        race.step(1, false, false);
        check(race.speed == 0, "Le véhicule doit rester arrêté sans accélération.");
        for (int i = 0; i < 80; i++) race.step(STEP, true, false);
        check(race.speed > 0 && race.x > 64, "Accélérer doit faire avancer.");
        for (int i = 0; i < 45; i++) race.step(STEP, true, true);
        check(race.speed == 0, "Le frein doit prendre le dessus et arrêter le véhicule.");
        check(race.coins > 0, "Les pièces sur le trajet doivent être collectées.");
    }

    private static void assertOutfits() {
        World.Outfit original = new World.Outfit(2, 4, 0, 0, 0);
        check(original.pilot.name.equals("Ombre") && original.color == World.BLUE, "Préserve les anciens profils.");
        check(original.helmet == 2 && original.top == 2 && original.bottom == 2, "Charge les pièces d'origine.");
        World.Outfit helmetOnly = new World.Outfit(2, 4, 5, 0, 0);
        check(helmetOnly.helmet == 5 && helmetOnly.top == 2 && helmetOnly.bottom == 2, "Le casque est indépendant.");
        World.Outfit custom = new World.Outfit(2, 4, 5, 3, 6);
        check(custom.helmet == 5 && custom.top == 3 && custom.bottom == 6, "Les trois pièces peuvent être mélangées.");
    }

    private static void assertDamageAndWreck() {
        World.Race race = create(0, 0, 0, 0);
        double endOfZone = race.track.bumps[0] + World.Track.ROUGH_LENGTH;
        for (int i = 0; i < 600 && race.x < endOfZone; i++) race.step(STEP, true, false);
        check(race.x >= endOfZone, "Le Rover doit traverser la première zone.");
        check(race.impacts == 1, "Une zone jaune cause au plus un choc.");
        check(race.integrity > 0 && race.integrity < 100, "Le choc abîme le véhicule.");
        drive(race, false);
        check(race.wrecked() && !race.finished && race.integrity == 0, "Sans freinage, le Rover casse.");
        check(race.speed == 0 && race.bonus() == 0 && race.x < race.track.length, "Une casse arrête la course sans bonus.");
        int coins = race.coins;
        double time = race.seconds;
        race.step(STEP, true, false);
        check(race.coins == coins && race.seconds == time, "Une course perdue doit rester terminée.");
        check(create(0, 0, 0, 0).integrity == 100, "Réessayer répare le véhicule.");
    }

    private static void assertPartialDamage() {
        World.Race race = create(0, 0, 0, 0);
        for (int i = 0; i < 600 && race.impacts == 0; i++) race.step(STEP, true, false);
        check(race.impacts == 1, "Le Rover doit subir un premier choc.");
        drive(race, true);
        check(race.finished && race.impacts == 1 && race.integrity > 0, "Freiner ensuite permet de terminer.");
        check(race.bonus() < 14, "La conduite sans choc rapporte un meilleur bonus.");
        int coins = race.coins;
        double time = race.seconds;
        race.step(STEP, true, false);
        check(race.coins == coins && race.seconds == time, "L'arrivée doit figer le résultat.");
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
                        World.Race race = create(track, car, wheels, motor);
                        drive(race, true);
                        String combination = "niveau " + (track + 1) + ", châssis " + car + ", roues " + wheels + ", moteur " + motor;
                        check(race.finished && race.integrity == 100, "Le freinage doit éviter les chocs : " + combination);
                        check(race.coins == race.track.coins.length, "Chaque pièce doit être comptée une seule fois : " + combination);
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

    private static void drive(World.Race race, boolean careful) {
        for (int i = 0; i < 7200 && !race.isOver(); i++) {
            boolean brake = careful && race.caution() && race.speed >= race.vehicle.safeSpeed - 8;
            race.step(STEP, true, brake);
        }
    }

    private static void check(boolean passed, String message) {
        if (!passed) throw new AssertionError(message);
    }
}
