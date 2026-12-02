package fr.elotoha.briques;

final class World {
    static final int GOLD = 0xffFFD365;
    static final int TEAL = 0xff64E7D7;
    static final int BLUE = 0xff75A3FF;
    static final int PINK = 0xffFF7597;
    static final int PURPLE = 0xffB4A3FF;
    static final int WHITE = 0xffEFF5FF;
    static final int GREEN = 0xffA9EB78;

    static class Item {
        final String name;
        final int color;
        final int price;

        Item(String name, int color, int price) {
            this.name = name;
            this.color = color;
            this.price = price;
        }
    }

    static final class Pilot extends Item {
        final String family;
        final int helmet, top, bottom;

        Pilot(String name, int color, int price, String family, int helmet, int top, int bottom) {
            super(name, color, price);
            this.family = family;
            this.helmet = helmet;
            this.top = top;
            this.bottom = bottom;
        }
    }

    // The positions of the original pilots and chassis are used by existing saves.
    static final Pilot[] PILOTS = {
        new Pilot("Nova", TEAL, 0, "Exploration spatiale", 1, 1, 1),
        new Pilot("Volt", GOLD, 15, "Héros urbain", 3, 3, 4),
        new Pilot("Ombre", PURPLE, 30, "Ninja des brumes", 2, 2, 2),
        new Pilot("Aurore", PINK, 45, "Héroïne urbaine", 3, 4, 4),
        new Pilot("Ronce", GREEN, 60, "Ninja des forêts", 2, 2, 3),
        new Pilot("Atlas", BLUE, 80, "Héros urbain", 5, 5, 5),
        new Pilot("Sélène", WHITE, 95, "Éclaireuse lunaire", 4, 1, 5),
        new Pilot("Braise", 0xffff8c65, 110, "Ninja du canyon", 6, 2, 2),
        new Pilot("Vega", 0xff8bc4ff, 130, "Pilote orbitale", 1, 6, 3),
        new Pilot("Sillage", 0xff54c9ba, 150, "Ninja des glaciers", 2, 6, 6),
        new Pilot("Équinoxe", 0xffc7a6ff, 170, "Gardienne des anneaux", 5, 5, 6),
        new Pilot("Phare", 0xffffb460, 190, "Secouriste orbital", 4, 1, 1)
    };

    static final String[] HELMETS = {"Origine", "Visière", "Masque ninja", "Loup", "Bulle", "Blindé", "Bandeau"};
    static final String[] TOPS = {"Origine", "Combinaison", "Kimono", "Cape", "Veste", "Plastron", "Harnais"};
    static final String[] BOTTOMS = {"Origine", "Bottes", "Bandages", "Poches", "Éclair", "Blindage", "Montagne"};
    static final int[] COLORS = {TEAL, GOLD, PINK, BLUE, PURPLE, GREEN, WHITE};

    static final class Outfit {
        final Pilot pilot;
        final int color, helmet, top, bottom;

        Outfit(int pilot, int suit, int helmet, int top, int bottom) {
            this.pilot = PILOTS[pilot];
            color = suit == 0 ? this.pilot.color : COLORS[suit - 1];
            this.helmet = helmet == 0 ? this.pilot.helmet : helmet;
            this.top = top == 0 ? this.pilot.top : top;
            this.bottom = bottom == 0 ? this.pilot.bottom : bottom;
        }
    }

    static final class Chassis extends Item {
        final int speed, acceleration, grip, armor;

        Chassis(String name, int color, int price, int speed, int acceleration, int grip, int armor) {
            super(name, color, price);
            this.speed = speed;
            this.acceleration = acceleration;
            this.grip = grip;
            this.armor = armor;
        }
    }

    static final Chassis[] CARS = {
        new Chassis("Rover", GOLD, 0, 190, 90, 109, 0),
        new Chassis("Comète", PINK, 20, 213, 100, 109, 0),
        new Chassis("Bastion", BLUE, 40, 180, 82, 127, 6),
        new Chassis("Éclipse", PURPLE, 65, 222, 108, 113, 1),
        new Chassis("Nomade", 0xffffa76e, 85, 178, 113, 134, 5),
        new Chassis("Mistral", TEAL, 105, 226, 117, 111, 1),
        new Chassis("Scarabée", GREEN, 130, 195, 106, 138, 7),
        new Chassis("Spectre", WHITE, 160, 237, 114, 116, 3)
    };

    static final class Part {
        final String name;
        final int speed, acceleration, grip;

        Part(String name, int speed, int acceleration, int grip) {
            this.name = name;
            this.speed = speed;
            this.acceleration = acceleration;
            this.grip = grip;
        }
    }

    static final Part[] WHEELS = {
        new Part("Route", 0, 0, 0), new Part("Crampons", -8, 8, 25),
        new Part("Course", 12, 0, -5), new Part("Neige", -4, 5, 18),
        new Part("Renforcées", -3, 12, 12)
    };
    static final Part[] MOTORS = {
        new Part("Standard", 0, 0, 0), new Part("Couple", -8, 25, 0),
        new Part("Vitesse", 30, -5, 0), new Part("Électrique", 5, 18, 0),
        new Part("Turbo", 22, 14, 0)
    };

    static final class Vehicle {
        final int chassis, wheels, motor, color;
        final int topSpeed, acceleration, safeSpeed, armor;

        Vehicle(int chassis, int wheels, int motor, int paint) {
            this.chassis = chassis;
            this.wheels = wheels;
            this.motor = motor;
            Chassis frame = CARS[chassis];
            Part tire = WHEELS[wheels];
            Part engine = MOTORS[motor];
            color = paint == 0 ? frame.color : COLORS[paint - 1];
            topSpeed = frame.speed + tire.speed + engine.speed;
            acceleration = frame.acceleration + tire.acceleration + engine.acceleration;
            safeSpeed = frame.grip + tire.grip;
            armor = frame.armor;
        }
    }

    static final class Track {
        static final int ROUGH_LENGTH = 110;
        final String name;
        final int accent, groundColor;
        final double[] heights;
        final double[] bumps;
        final double length;
        final double[] coins;

        Track(String name, int accent, int groundColor, double[] heights, double... bumps) {
            this.name = name;
            this.accent = accent;
            this.groundColor = groundColor;
            this.heights = heights;
            this.bumps = bumps;
            length = (heights.length - 1) * 240;
            coins = new double[(int) ((length - 180) / 70)];
            for (int i = 0; i < coins.length; i++) coins[i] = 140 + i * 70;
        }

        double ground(double x) {
            double segment = Math.max(0, Math.min(heights.length - 1, x / 240));
            int a = (int) segment;
            if (a == heights.length - 1) return heights[a];
            double t = segment - a;
            return heights[a] + (heights[a + 1] - heights[a]) * (t * t * (3 - 2 * t));
        }

        int roughZone(double x) {
            for (int i = 0; i < bumps.length; i++) {
                if (x >= bumps[i] && x < bumps[i] + ROUGH_LENGTH) return i;
            }
            return -1;
        }

        boolean rough(double x) { return roughZone(x) >= 0; }

        boolean roughAhead(double x, double distance) {
            for (double start : bumps) {
                if (x < start + ROUGH_LENGTH && x + distance >= start) return true;
            }
            return false;
        }
    }

    static final Track[] TRACKS = {
        new Track("Base Lunaire", TEAL, 0xff3d455e,
            new double[]{0, 0, 26, -20, 45, 50, 0, -26, 40, 4, 0}, 620, 1230, 1780),
        new Track("Temple des Nuages", PURPLE, 0xff53425a,
            new double[]{0, 18, 60, -35, 40, -20, 56, 70, 3, -34, 50, 0, 0}, 520, 1080, 1660, 2280),
        new Track("Mégapole Atlas", GOLD, 0xff283243,
            new double[]{0, 12, -30, 42, 64, -44, 28, -35, 36, 82, -16, 29, 0, 0}, 500, 1010, 1430, 2090, 2640),
        new Track("Canyon Solaire", 0xffffad6f, 0xff884e44,
            new double[]{0, 33, 65, -38, -48, 36, 66, 4, -26, 67, 45, -32, 54, 6, 0}, 500, 1010, 1520, 1970, 2460, 2960),
        new Track("Glacier Boréal", 0xffacebff, 0xff386486,
            new double[]{0, 28, -52, -45, 10, 78, 42, -26, 84, 55, -28, 17, -48, 37, 17, 0},
            490, 905, 1380, 1840, 2300, 2780, 3260),
        new Track("Fonderie Volcanique", 0xffff8762, 0xff45313d,
            new double[]{0, -18, 51, 82, -34, 68, 0, -52, 33, 78, -38, 48, 79, -20, 49, 18, 0},
            470, 840, 1220, 1620, 2050, 2440, 2780, 3140, 3520)
    };

    static final class Race {
        final Track track;
        final Vehicle vehicle;
        double x = 64;
        double speed;
        double seconds;
        double shake;
        int coins;
        int impacts;
        int nextCoin;
        int integrity = 100;
        int lastDamagedZone = -1;
        boolean finished;

        Race(Track track, Vehicle vehicle) {
            this.track = track;
            this.vehicle = vehicle;
        }

        void step(double dt, boolean throttle, boolean brake) {
            if (isOver()) return;
            seconds += dt;
            shake = Math.max(0, shake - dt);
            double slope = (track.ground(x + 4) - track.ground(x - 4)) / 8;
            double force = brake ? -240 : throttle ? vehicle.acceleration * (0.8 + integrity * 0.002) : -44;
            double topSpeed = vehicle.topSpeed * (0.86 + integrity * 0.0014);
            speed = Math.max(0, Math.min(topSpeed, speed + (force - slope * 34) * dt));
            x = Math.min(track.length, x + speed * dt);

            int zone = track.roughZone(x);
            if (zone >= 0 && zone != lastDamagedZone && speed > vehicle.safeSpeed) {
                int damage = 33 + (int) ((speed - vehicle.safeSpeed) * 0.14) - vehicle.armor;
                integrity = Math.max(0, integrity - damage);
                lastDamagedZone = zone;
                shake = 0.55;
                impacts++;
                speed = wrecked() ? 0 : speed * 0.55;
            }
            while (nextCoin < track.coins.length && track.coins[nextCoin] <= x + 20) {
                nextCoin++;
                coins++;
            }
            finished = x >= track.length;
        }

        boolean caution() { return track.roughAhead(x, 100 + speed * 0.27); }
        boolean wrecked() { return integrity == 0; }
        boolean isOver() { return finished || wrecked(); }

        int bonus() {
            return finished ? 8 + Math.max(0, 6 - impacts * 2) : 0;
        }
    }

    static int purchase(int balance, int price) {
        return balance >= price ? balance - price : -1;
    }

    private World() {}
}
