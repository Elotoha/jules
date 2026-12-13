package fr.elotoha.briques;

import java.util.Locale;
import java.util.Random;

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
        new Pilot("Phare", 0xffffb460, 190, "Secouriste orbital", 4, 1, 1),
        new Pilot("Zénith", 0xff7ee8ff, 210, "Cartographe des nébuleuses", 8, 7, 3),
        new Pilot("Quartz", 0xffafdb84, 235, "Mécano des astéroïdes", 7, 7, 5),
        new Pilot("Azimut", 0xffdc9bf5, 260, "Messager des anneaux", 8, 3, 6),
        new Pilot("Écho-7", 0xff82ebd9, 285, "Automate de reconnaissance", 7, 5, 4),
        new Pilot("Périgée", 0xffffaa87, 320, "Gardienne des comètes", 5, 7, 5),
        new Pilot("Alizé", 0xff99baff, 350, "Navigatrice interstellaire", 8, 6, 2)
    };

    static final String[] HELMETS = {
        "Origine", "Visière", "Masque ninja", "Loup", "Bulle", "Blindé", "Bandeau", "Antennes", "Verrière"
    };
    static final String[] TOPS = {"Origine", "Combinaison", "Kimono", "Cape", "Veste", "Plastron", "Harnais", "Orbitale"};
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

    enum Trim { STANDARD, RALLY, SOLAR, EXPLORER, UTILITY, ORBITAL, RESCUE, RUNNER, ICE }

    static final class Chassis extends Item {
        final int speed, acceleration, grip, armor, body;
        final Trim trim;

        Chassis(String name, int color, int price, int speed, int acceleration, int grip, int armor,
                int body, Trim trim) {
            super(name, color, price);
            this.speed = speed;
            this.acceleration = acceleration;
            this.grip = grip;
            this.armor = armor;
            this.body = body;
            this.trim = trim;
        }
    }

    static final Chassis[] CARS = {
        new Chassis("Rover", GOLD, 0, 190, 90, 109, 0, 0, Trim.STANDARD),
        new Chassis("Comète", PINK, 20, 213, 100, 109, 0, 1, Trim.STANDARD),
        new Chassis("Bastion", BLUE, 40, 180, 82, 127, 6, 2, Trim.STANDARD),
        new Chassis("Éclipse", PURPLE, 65, 222, 108, 113, 1, 3, Trim.STANDARD),
        new Chassis("Nomade", 0xffffa76e, 85, 178, 113, 134, 5, 4, Trim.STANDARD),
        new Chassis("Mistral", TEAL, 105, 226, 117, 111, 1, 5, Trim.STANDARD),
        new Chassis("Scarabée", GREEN, 130, 195, 106, 138, 7, 6, Trim.STANDARD),
        new Chassis("Spectre", WHITE, 160, 237, 114, 116, 3, 7, Trim.STANDARD),
        new Chassis("Grésillon", 0xfff8915b, 175, 202, 119, 130, 3, 0, Trim.RALLY),
        new Chassis("Argonaute", 0xff5fe0c6, 190, 235, 110, 125, 3, 1, Trim.SOLAR),
        new Chassis("Mammouth", 0xffe6b769, 205, 182, 122, 144, 9, 2, Trim.UTILITY),
        new Chassis("Vif-Argent", 0xffd7efff, 220, 247, 126, 112, 2, 3, Trim.RUNNER),
        new Chassis("Dune", 0xffe4a462, 240, 216, 118, 140, 5, 4, Trim.EXPLORER),
        new Chassis("Ion", 0xffad98ff, 260, 246, 122, 122, 3, 5, Trim.ORBITAL),
        new Chassis("Avalanche", 0xff8bddff, 280, 207, 123, 151, 7, 6, Trim.ICE),
        new Chassis("Signal", 0xffff7387, 300, 228, 129, 137, 5, 7, Trim.RESCUE),
        new Chassis("Boussole", 0xff78dca9, 325, 212, 125, 142, 6, 0, Trim.EXPLORER),
        new Chassis("Lynx", 0xffe1f58a, 350, 249, 128, 132, 3, 1, Trim.RALLY),
        new Chassis("Balise", 0xffff967a, 375, 217, 134, 146, 8, 2, Trim.RESCUE),
        new Chassis("Graviton", 0xff83a7fb, 400, 253, 127, 135, 4, 3, Trim.ORBITAL),
        new Chassis("Crête", 0xffade8fc, 430, 222, 127, 154, 7, 4, Trim.ICE),
        new Chassis("Hélios", 0xffffd681, 460, 248, 125, 138, 5, 5, Trim.SOLAR),
        new Chassis("Titan", 0xff69b6b5, 495, 219, 136, 152, 10, 6, Trim.UTILITY),
        new Chassis("Pulsar", 0xffed91cf, 530, 265, 137, 129, 4, 7, Trim.RUNNER)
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

    enum Setup {
        SPORT("Sport", 1, 460, 1, 1),
        SPRINT("Sprint", 1.28, 510, .85, .92),
        JUMP("Cascade", .96, 425, 1.22, .82),
        GRIP("Stable", .86, 580, .8, 1.3);

        final String label;
        final double launch, impulse, damping;
        final int brake;

        Setup(String label, double launch, int brake, double impulse, double damping) {
            this.label = label;
            this.launch = launch;
            this.brake = brake;
            this.impulse = impulse;
            this.damping = damping;
        }
    }

    static final class Vehicle {
        final int chassis, wheels, motor, color;
        final int topSpeed, acceleration, grip, armor;

        final Setup setup;

        Vehicle(int chassis, int wheels, int motor, int paint) {
            this(chassis, wheels, motor, paint, Setup.SPORT);
        }

        Vehicle(int chassis, int wheels, int motor, int paint, Setup setup) {
            this.setup = setup;
            this.chassis = chassis;
            this.wheels = wheels;
            this.motor = motor;
            Chassis frame = CARS[chassis];
            Part tire = WHEELS[wheels];
            Part engine = MOTORS[motor];
            color = paint == 0 ? frame.color : COLORS[paint - 1];
            topSpeed = Math.round((frame.speed + tire.speed + engine.speed) * 1.78f);
            acceleration = (int) Math.round((frame.acceleration + tire.acceleration + engine.acceleration) * 2.65 * setup.launch);
            grip = frame.grip + tire.grip;
            armor = frame.armor;
        }
    }

    enum Medal {
        NONE("", 0, 0), BRONZE("Bronze", 0xffd8986b, 10),
        SILVER("Argent", 0xffcfdeed, 25), GOLD("Or", World.GOLD, 50);

        final String label;
        final int color, prize;

        Medal(String label, int color, int prize) {
            this.label = label;
            this.color = color;
            this.prize = prize;
        }

        int upgradePrize(Medal previous) { return Math.max(0, prize - previous.prize); }
    }

    enum Hazard {
        VENT("Geyser", "Jet de lave", "Les braises annoncent le jet. Attends que les flammes retombent."),
        SPRING("Tremplin", "Saut trop court", "Recule et prends ton élan. Vise le haut de la montée du tremplin."),
        PRESS("Marteau", "Véhicule écrasé", "Passe sous le marteau quand il remonte."),
        DOOR("Porte", "Porte fermée", "Freine à l’approche du capteur et attends l’ouverture."),
        GAP("Ravin", "Chute", "Prends plus d’élan avant le tremplin."),
        BRIDGE("Bascule", "Saut manqué", "Prends de l’élan et quitte le pont quand il pointe vers le haut.");

        final String label, failure, tip;
        Hazard(String label, String failure, String tip) {
            this.label = label;
            this.failure = failure;
            this.tip = tip;
        }
    }

    static final class Obstacle {
        final Hazard kind;
        final double x, width, period;
        Obstacle(Hazard kind, double x, double width, double period) {
            this.kind = kind;
            this.x = x;
            this.width = width;
            this.period = period;
        }
        boolean mobile() { return kind == Hazard.BRIDGE || kind == Hazard.SPRING; }
        double run() { return kind == Hazard.SPRING ? 108 : 150; }
        boolean pit() { return kind == Hazard.GAP || mobile(); }
        double ringX() { return x + width * .62; }
        double ringHeight() { return kind == Hazard.SPRING ? 145 : kind == Hazard.BRIDGE ? 132 : 103; }
    }

    static final class Track {
        static final int COIN_START = 140, COIN_STEP = 88;
        private static final int SEGMENT_LENGTH = 240;
        final String name;
        final int accent, groundColor;
        final double[] heights;
        final double length;
        final double pace;
        final double[] coins;
        final double[] ramps;
        final double[] coinHeights;
        final Obstacle[] obstacles;

        Track(String name, int accent, int groundColor, double pace, int segments, int seed, int relief,
              int[] rampSegments, Obstacle[] layout, double... opening) {
            this.name = name;
            this.accent = accent;
            this.groundColor = groundColor;
            heights = new double[segments + 1];
            System.arraycopy(opening, 0, heights, 0, opening.length);
            Random variation = new Random(seed);
            for (int i = opening.length; i < segments - 1; i++) {
                double ridge = Math.sin(i * 0.91 + seed) * 0.58 + Math.sin(i * 0.41 + seed) * 0.26;
                heights[i] = relief * (ridge + (variation.nextDouble() - 0.5) * 0.35);
            }
            length = segments * SEGMENT_LENGTH;
            this.pace = pace;
            ramps = new double[rampSegments.length];
            for (int i = 0; i < ramps.length; i++) ramps[i] = lip(rampSegments[i]);
            // Flat approaches give a stopped car room to back up and launch again.
            obstacles = layout;
            for (Obstacle obstacle : obstacles) {
                int center = (int) (obstacle.x / SEGMENT_LENGTH);
                int from = obstacle.pit() ? center - 2 : center - 1;
                for (int j = from; j <= center + 2; j++) heights[j] = 0;
            }
            int ridge = rampSegments[5];
            heights[ridge - 3] = -80;
            heights[ridge - 2] = 132 + relief * .24;
            heights[ridge - 1] = -72;
            coins = new double[(int) ((length - 180) / COIN_STEP)];
            coinHeights = new double[coins.length];
            for (int i = 0; i < coins.length; i++) {
                double position = coins[i] = COIN_START + i * COIN_STEP;
                double height = i % 11 == 6 || i % 11 == 7 ? 97 : 42;
                for (double lip : ramps) {
                    double t = (position - lip) / 380;
                    if (t >= 0 && t <= 1) height = 44 + 63 * Math.sin(t * Math.PI);
                }
                for (Obstacle obstacle : obstacles) {
                    double delta = position - obstacle.x;
                    if (!obstacle.pit() && Math.abs(delta) < 100) height = 42;
                    if (obstacle.mobile() && delta > -obstacle.run() && delta < 120) height = 84;
                }
                coinHeights[i] = ground(position) + height;
            }
        }

        Obstacle pitAt(double position) {
            for (Obstacle o : obstacles) {
                if (o.pit() && position > o.x && position < o.x + o.width) return o;
            }
            return null;
        }

        double ground(double x) {
            double segment = Math.max(0, Math.min(heights.length - 1, x / SEGMENT_LENGTH));
            int a = (int) segment;
            if (a == heights.length - 1) return heights[a];
            double t = segment - a;
            return heights[a] + (heights[a + 1] - heights[a]) * (t * t * (3 - 2 * t));
        }

        String distance() { return String.format(Locale.FRANCE, "%.1f km", length / 1000); }

        int goldTime() { return (int) ((length / (353 * pace) + obstacles.length * 1.35) * 10) * 100; }
        int silverTime() { return (int) ((length / (295 * pace) + obstacles.length * 2.45) * 10) * 100; }

        Medal medal(int millis) {
            if (millis <= 0) return Medal.NONE;
            long displayedTime = ((millis + 50L) / 100) * 100;
            if (displayedTime <= goldTime()) return Medal.GOLD;
            if (displayedTime <= silverTime()) return Medal.SILVER;
            return Medal.BRONZE;
        }

        // Use the surface below the two axles for both simulation and drawing.
        double slope(double x) { return (ground(x + 40) - ground(x - 40)) / 80; }
        double contactHeight(double x) { return (ground(x + 40) + ground(x - 40)) / 2; }
        double angle(double x) { return Math.toDegrees(Math.atan(slope(x))); }
    }

    private static double lip(int segment) {
        return segment * Track.SEGMENT_LENGTH + 38;
    }

    private static Obstacle press(int segment, double period) {
        return new Obstacle(Hazard.PRESS, lip(segment) - 440, 0, period);
    }

    private static Obstacle door(int segment, double period) {
        return new Obstacle(Hazard.DOOR, lip(segment) - 420, 0, period);
    }

    private static Obstacle gap(int segment, double width) {
        return new Obstacle(Hazard.GAP, lip(segment), width, 0);
    }

    private static Obstacle bridge(int segment, double width, double period) {
        return new Obstacle(Hazard.BRIDGE, lip(segment), width, period);
    }

    private static Obstacle spring(int segment, double width, double period) {
        return new Obstacle(Hazard.SPRING, lip(segment), width, period);
    }

    private static Obstacle vent(int segment, double period) {
        return new Obstacle(Hazard.VENT, lip(segment) - 440, 0, period);
    }

    static final int CALDERA = 6;
    static final Track[] TRACKS = {
        new Track("Base Lunaire", TEAL, 0xff3d455e, 1.00, 52, 18, 83,
            new int[]{2, 8, 15, 23, 31, 39, 47},
            new Obstacle[]{press(15, 5.4), gap(15, 144), door(23, 5.4), bridge(31, 165, 6.2), press(47, 5), spring(47, 188, 6.4)},
            0, 0, 32, -40, 58, 21, -54, 46, 8, -24),
        new Track("Temple des Nuages", PURPLE, 0xff53425a, 1.02, 56, 23, 106,
            new int[]{2, 6, 13, 20, 27, 34, 41, 49},
            new Obstacle[]{gap(13, 135), bridge(20, 160, 6), press(27, 5), door(41, 5.2), gap(49, 172)},
            0, 0, 58, -45, 54, -28, 62, 65, 2, -44, 75),
        new Track("Mégapole Atlas", GOLD, 0xff283243, 1.04, 60, 35, 122,
            new int[]{4, 9, 15, 22, 30, 37, 45, 54},
            new Obstacle[]{door(15, 5), gap(15, 150), press(22, 4.9), bridge(30, 172, 5.8), door(45, 4.8), press(54, 4.8)},
            0, 0, -36, 44, 75, -57, 48, -50, 33, 99, -55),
        new Track("Canyon Solaire", 0xffffad6f, 0xff884e44, 1.06, 64, 46, 143,
            new int[]{2, 7, 14, 21, 28, 35, 42, 49, 57},
            new Obstacle[]{press(14, 4.9), gap(14, 158), door(21, 4.9), bridge(28, 176, 5.7), press(42, 4.6), gap(42, 185), door(49, 4.9), vent(57, 5.2), spring(57, 208, 5.9)},
            0, 0, 77, -46, -72, 47, 98, 21, -61, 93, -20),
        new Track("Glacier Boréal", 0xffacebff, 0xff386486, 1.09, 70, 57, 159,
            new int[]{5, 9, 16, 23, 30, 37, 44, 51, 59, 65},
            new Obstacle[]{bridge(16, 164, 5.6), press(23, 4.8), door(30, 4.8), gap(30, 178), bridge(44, 178, 5.4), door(51, 4.7), press(59, 4.4), gap(65, 182)},
            0, 0, -75, -78, 20, 105, 51, -69, 84, 52, -92),
        new Track("Fonderie Volcanique", 0xffff8762, 0xff45313d, 1.12, 76, 62, 181,
            new int[]{3, 5, 12, 19, 26, 33, 40, 47, 54, 62, 69},
            new Obstacle[]{door(12, 4.6), press(19, 4.6), gap(19, 170), bridge(26, 182, 5.2), press(40, 4.3), gap(40, 185), door(47, 4.6), bridge(54, 184, 5.2), vent(62, 4.8), gap(69, 188)},
            0, 0, 74, 112, -76, 108, 12, -95, 55, 103, -90),
        new Track("Caldeira", 0xffff9461, 0xff523342, 1.05, 66, 92, 123,
            new int[]{2, 8, 15, 22, 30, 37, 45, 53, 61},
            new Obstacle[]{vent(8, 5.8), gap(15, 161), spring(22, 190, 6.2), door(30, 5.4),
                vent(45, 5.2), gap(45, 174), spring(53, 213, 5.8), vent(61, 4.9), spring(61, 220, 5.5)},
            0, 0, 35, -45, 40, 16, -25, 16, 5, 20)
    };

    // One hexadecimal input mask per physics tick. Change the storage key
    // when the simulation or track geometry changes.
    static final class Replay {
        static final double STEP = 1.0 / 120;
        static final int LIMIT = 120 * 600;
        final Race player;
        final Race ghost;
        private final String previous;
        private final StringBuilder inputs = new StringBuilder();
        private int tick;

        Replay(Race player, String previous) {
            this.player = player;
            this.previous = previous;
            Vehicle v = player.vehicle;
            inputs.append((char) ('A' + v.chassis)).append((char) ('A' + v.wheels))
                .append((char) ('A' + v.motor + MOTORS.length * v.setup.ordinal()));
            ghost = load(player.track, previous);
        }

        private static Race load(Track track, String data) {
            if (data.length() <= 3 || data.length() > LIMIT + 3) return null;
            int car = data.charAt(0) - 'A', wheels = data.charAt(1) - 'A', motor = data.charAt(2) - 'A';
            if (car < 0 || car >= CARS.length || wheels < 0 || wheels >= WHEELS.length
                    || motor < 0 || motor >= MOTORS.length * Setup.values().length) return null;
            for (int i = 3; i < data.length(); i++) {
                if (Character.digit(data.charAt(i), 16) < 0) return null;
            }
            return new Race(track, new Vehicle(car, wheels, motor % MOTORS.length, 0, Setup.values()[motor / MOTORS.length]));
        }

        void step(boolean gas, boolean brake, boolean front, boolean rear) {
            if (player.isOver()) return;
            if (tick < LIMIT) {
                int mask = (gas ? 1 : 0) | (brake ? 2 : 0) | (front ? 4 : 0) | (rear ? 8 : 0);
                inputs.append(Character.forDigit(mask, 16));
            }
            if (ghost != null && tick + 3 < previous.length()) {
                int mask = Character.digit(previous.charAt(tick + 3), 16);
                ghost.step(STEP, (mask & 1) != 0, (mask & 2) != 0, (mask & 4) != 0, (mask & 8) != 0);
            }
            player.step(STEP, gas, brake, front, rear);
            tick++;
        }

        String improvement() {
            if (!player.finished || tick > LIMIT || (ghost != null && inputs.length() >= previous.length())) return null;
            return inputs.toString();
        }
    }

    static final class Race {
        private static final double ROLLOVER_ANGLE = 87;
        private static final double FLIGHT_GRAVITY = 278;
        final Track track;
        final Vehicle vehicle;
        double x = 70;
        double speed;
        double seconds;
        double pitch;
        double pitchVelocity;
        double altitude;
        double verticalSpeed;
        double flightSeconds;
        double launchAngle;
        double landingImpact;
        double boost;
        double lastTrickTime = -10;
        double lastLandingTime = -10;
        double lastCoinTime = -10;
        double lastWheelTime = -10;
        double wheelSeconds;
        double wheelHeightIntegral;
        double wheelPeak;
        int wheelDirection;
        int lastWheelDirection;
        int lastWheelBonus;
        int wheelCoins;
        int wheelFigures;
        int coins;
        final boolean[] taken, rings;
        int ringCount;
        double lastRing = -10;
        static final int RING_PRIZE = 12;
        final double[] triggered;
        double brakeHold;
        Hazard failure;
        int nextRamp;
        int jumps;
        int cleanLandings;
        int tricks;
        int streak;
        int stuntCoins;
        int lastTrickBonus;
        boolean airborne;
        boolean crestFlight;
        double doorImpact;
        double lastScrape = -10;
        private static final double CREST_GRAVITY = 460;
        boolean trickAttempt, manualLaunch;
        boolean finished;
        boolean rolledOver;

        Race(Track track, Vehicle vehicle) {
            this.track = track;
            rings = new boolean[track.obstacles.length];
            taken = new boolean[track.coins.length];
            triggered = new double[track.obstacles.length];
            java.util.Arrays.fill(triggered, -1);
            this.vehicle = vehicle;
        }

        void step(double dt, boolean throttle, boolean brake, boolean liftFront, boolean liftRear) {
            if (isOver() || dt <= 0) return;
            seconds += dt;
            boost = Math.max(0, boost - dt);
            double speedBefore = speed;
            updateSpeed(dt, throttle, brake);
            if (!airborne) leaveCrest();
            // The speedometer measures speed along the surface. In flight speed
            // holds only the horizontal component, independent of the road below.
            double grade = airborne ? 0 : track.slope(x);
            double nextX = clamp(x + speed * dt / Math.sqrt(1 + grade * grade), 70, track.length);
            if (nextX <= 70 && speed < 0) speed = 0;
            while (nextRamp > 0 && nextX < track.ramps[nextRamp - 1]) nextRamp--;
            updatePitch(dt, throttle && !brake, brake, liftFront, liftRear, speedBefore, nextX);
            if (Math.abs(pitch) < ROLLOVER_ANGLE) updateFlight(dt, nextX);
            x = nextX;
            rolledOver = Math.abs(pitch) >= ROLLOVER_ANGLE;
            if (!rolledOver) checkObstacles();
            if (rolledOver || failure != null) speed = 0;
            else collect();
            finished = !rolledOver && failure == null && x >= track.length;
            int request = liftFront == liftRear ? 0 : liftFront ? 1 : -1;
            updateWheelFigure(dt, request);
        }

        private void collect() {
            if (airborne) {
                for (int i = 0; i < rings.length; i++) {
                    Obstacle o = track.obstacles[i];
                    if (rings[i] || !o.pit() || Math.abs(o.ringX() - x) > 24) continue;
                    double target = track.ground(o.x) + o.ringHeight();
                    if (Math.abs(altitude + 38 - target) <= 23) {
                        rings[i] = true;
                        ringCount++;
                        lastRing = seconds;
                    }
                }
            }
            double center = track.contactHeight(x) + rideHeight() + 38;
            double tilt = Math.sin(Math.toRadians(pitch));
            for (int i = firstCoin(x - 48); i < taken.length && track.coins[i] <= x + 48; i++) {
                if (taken[i]) continue;
                double dx = track.coins[i] - x;
                double body = center + (airborne ? 0 : dx * track.slope(x) + 40 * Math.abs(tilt)) + dx * tilt;
                if (Math.abs(track.coinHeights[i] - body) > 31) continue;
                taken[i] = true;
                coins++;
                lastCoinTime = seconds;
            }
        }

        int firstCoin(double start) {
            return Math.max(0, (int) Math.ceil((start - Track.COIN_START) / Track.COIN_STEP));
        }

        // All obstacle phases are driven by simulation time, including in ghost replays.
        double opening(int i) { return openingAt(i, 0); }

        double openingAt(int i, double ahead) {
            Obstacle o = track.obstacles[i];
            if (o.kind == Hazard.GAP) return 1;
            double t = seconds + ahead;
            if (o.kind == Hazard.DOOR) {
                if (triggered[i] < 0) return 0;
                t -= triggered[i];
                if (t < 1.45) return 0;
                t -= 1.45 + o.period * .04;
            } else t += i * .73;
            double wave = Math.sin(2 * Math.PI * t / o.period);
            if (o.mobile()) return .5 + .5 * wave;
            return clamp(.5 + 2.2 * wave, 0, 1);
        }

        // Estimate arrival under throttle, including the time to accelerate from rest.
        double arrival(double distance) {
            double v = Math.max(0, speed);
            double a = vehicle.acceleration * track.pace - 14;
            double cruise = Math.max(v, vehicle.topSpeed * track.pace);
            double toCruise = (cruise * cruise - v * v) / (2 * a);
            return distance <= toCruise ? (Math.sqrt(v*v + 2*a*distance) - v) / a
                : (cruise-v)/a + (distance-toCruise)/cruise;
        }

        double deck(int i) { return deckAt(i, 0); }

        private double deckAt(int i, double delay) {
            double phase = openingAt(i, delay);
            return track.obstacles[i].kind == Hazard.SPRING ? 56 * phase : 85 * phase - 30;
        }

        private double impulse(int i, double height, double vx) {
            double power;
            if (i < 0) power = 60 + Math.min(112, (vx - 103) * .88);
            else if (track.obstacles[i].kind == Hazard.SPRING) power = 22 + height * 3.1 + .08 * vx;
            else power = 46 + height * 2.7 + .13 * vx;
            return power * vehicle.setup.impulse;
        }

        // Height above the far bank if the driver accelerates from here.
        // The airborne drag law is approximated over the short crossing.
        double projectedHeight(int i, double dx) {
            Obstacle o = track.obstacles[i];
            double d = Math.max(0, o.x - x);
            double eta = arrival(d);
            double accel = vehicle.acceleration * track.pace - 14;
            double vx = Math.min(Math.max(0, speed) + accel * eta,
                Math.max(speed, vehicle.topSpeed * track.pace));
            if (vx < 103) return -100;
            double height = o.mobile() ? deckAt(i, eta) : 0;
            if (height < -4) return -100;
            double vy = impulse(o.mobile() ? i : -1, height, vx);
            double t = dx / vx;
            t += (.011 + 1 / vx) * t * t;
            return height + 4 + vy*t - .5*FLIGHT_GRAVITY*t*t;
        }

        double flame(int i) {
            return 132 * clamp(1 - opening(i) * 2, 0, 1);
        }

        int approaching() {
            for (int i = 0; i < track.obstacles.length; i++) {
                Obstacle o = track.obstacles[i];
                if (o.x + (o.pit() ? 0 : 70) >= x) return i;
            }
            return -1;
        }

        private void checkObstacles() {
            for (int i = 0; i < track.obstacles.length; i++) {
                Obstacle o = track.obstacles[i];
                double d = o.x - x;
                if (o.pit()) {
                    if (d < 0 && d > -o.width && (!airborne || altitude < track.ground(o.x + o.width))) {
                        failure = o.kind;
                    }
                } else {
                    if (o.kind == Hazard.VENT) {
                        if (Math.abs(d) < 52 && flame(i) > airHeight() + 8) failure = o.kind;
                        continue;
                    }
                    if (o.kind == Hazard.DOOR && triggered[i] < 0 && d <= 450) triggered[i] = seconds;
                    double height = 67 + 65 * Math.abs(Math.sin(Math.toRadians(pitch))) + airHeight();
                    double overlap = height - opening(i) * 154;
                    if (overlap <= 0) continue;
                    if (o.kind == Hazard.PRESS && Math.abs(d) < 76) failure = o.kind;
                    if (o.kind != Hazard.DOOR || Math.abs(d) >= 58) continue;
                    if (overlap <= 10) {
                        // A grazing contact costs speed once, even at 120 Hz.
                        if (seconds - lastScrape > .35) {
                            speed *= .84;
                            lastScrape = seconds;
                        }
                    } else if (Math.abs(d) >= 45 && Math.abs(speed) <= 68 && !airborne) {
                        if (Math.abs(speed) > 10) lastScrape = seconds;
                        x = o.x - Math.copySign(58.1, d);
                        speed = 0;
                    } else {
                        doorImpact = speed;
                        failure = o.kind;
                    }
                }
            }
        }

        int bridgeAt(double position) {
            for (int i = 0; i < track.obstacles.length; i++) {
                Obstacle o = track.obstacles[i];
                if (o.mobile() && position >= o.x - o.run() && position <= o.x) return i;
            }
            return -1;
        }

        double rideHeight() {
            if (airborne) return airHeight();
            int i = bridgeAt(x);
            return i < 0 ? 0 : deck(i) * (1 - (track.obstacles[i].x - x) / track.obstacles[i].run());
        }

        private void updateSpeed(double dt, boolean throttle, boolean brake) {
            double grade = airborne ? 0 : track.slope(x);
            double gravity = -171 * grade;
            boolean powering = throttle && !brake;
            // Under power, the gearbox keeps enough torque to climb every grade on the courses.
            if (powering) gravity = Math.max(gravity, -vehicle.acceleration * 0.72);
            // Once launched, the wheels cannot supply traction or stop the car.
            if (airborne) {
                speed = Math.max(0, speed - (2 + speed * 0.022) * dt);
                return;
            }
            // Hold the brake through a short stop to reverse. Both pedals hold still.
            if (!brake || throttle || speed > 0) brakeHold = 0;
            if (brake && speed <= 0) {
                if (!throttle) brakeHold += dt;
                speed = brakeHold >= .5 ? Math.max(-132, speed - 210 * dt) : 0;
                return;
            }
            if (speed < 0) {
                speed = Math.min(0, speed + (powering ? 470 : 255) * dt);
                return;
            }
            double cruise = vehicle.topSpeed * track.pace + (boost > 0 ? 92 : 0);
            double drive = brake ? -vehicle.setup.brake : powering ? vehicle.acceleration * track.pace + (boost > 0 ? 66 : 0) : 0;
            double resistance = 6 + speed * 0.045;
            // Keep downhill and turbo momentum. Ease off engine torque near cruise
            // and dissipate excess speed through drag instead of clipping it.
            if (powering) {
                double powerFraction = clamp((cruise - speed) / 18, 0, 1);
                drive = resistance + (drive - resistance) * powerFraction;
            }
            double drag = Math.max(0, speed - cruise) * 1.65;
            speed = Math.max(0, speed + (drive + gravity - resistance - drag) * dt);
        }

        private void updatePitch(double dt, boolean powering, boolean brake, boolean liftFront,
                                 boolean liftRear, double speedBefore, double nextX) {
            if (airborne) {
                // In flight only momentum can increase pitch. Countersteering
                // damps the rotation without lifting the opposite axle.
                boolean correct = liftFront != liftRear && (liftRear ? pitch > 0 : pitch < 0);
                double previous = pitch;
                pitchVelocity += (-(correct ? 46 : 14) * pitch - (correct ? 12 : 7) * pitchVelocity) * dt;
                pitch += pitchVelocity * dt;
                if (previous * pitch < 0) pitch = pitchVelocity = 0;
                return;
            }
            double groundChange = track.angle(nextX) - track.angle(x);
            double response = (6.2 + vehicle.grip * 0.026 + vehicle.armor * 0.08) * vehicle.setup.damping;
            if (liftFront != liftRear) {
                int direction = liftFront ? 1 : -1;
                // Fine control near the balance point, faster rotation past it.
                double angle = pitch * direction;
                double rate = 70 - 23 * clamp((angle - 15) / 25, 0, 1)
                    + 58 * clamp((angle - 48) / 30, 0, 1);
                rate /= Math.sqrt(vehicle.setup.damping);
                double control = pitchVelocity * direction < 0 ? 14 : 9;
                pitchVelocity += (direction * rate - pitchVelocity) * (1 - Math.exp(-control * dt));
            } else {
                double acceleration = (speed - speedBefore) / dt;
                double wheelie = powering && wheelDirection == 0 ? clamp(acceleration * 0.18, 0, 16) : 0;
                double brakingDip = brake && speed > 0 ? 5 : 0;
                double spring = wheelDirection != 0 ? 34 : 24;
                pitchVelocity += ((wheelie - brakingDip - pitch) * spring - pitchVelocity * response) * dt;
            }
            pitch += pitchVelocity * dt - groundChange * (0.18 + speed / 1050);
        }

        private void leaveCrest() {
            if (speed < 100 || seconds - lastLandingTime < .075 || bridgeAt(x) >= 0) return;
            if (nextRamp < track.ramps.length && track.ramps[nextRamp] - x < 85) return;
            // Estimate the tangent and curvature of the path of the axle midpoint.
            // A convex crest cannot pull the vehicle down faster than free fall.
            double h = track.contactHeight(x);
            double left = track.contactHeight(x - 10), right = track.contactHeight(x + 10);
            double curvature = (left - 2*h + right) / 100;
            if (curvature >= 0) return;
            double slope = (right - left) / 20;
            double vx = speed / Math.sqrt(1 + slope*slope);
            if (-curvature * vx * vx <= CREST_GRAVITY) return;
            // Ignore tiny undulations that would put the wheels back down immediately.
            double vy = slope * vx;
            double ahead = .14;
            if (h + vy*ahead - .5*CREST_GRAVITY*ahead*ahead
                    < track.contactHeight(x + vx*ahead) + 2) return;
            speed = vx;
            verticalSpeed = vy;
            altitude = h;
            launchAngle = Math.toDegrees(Math.atan(slope));
            flightSeconds = 0;
            manualLaunch = wheelDirection != 0;
            trickAttempt = manualLaunch && Math.abs(pitch) >= 25;
            crestFlight = airborne = true;
            jumps++;
        }

        private void updateFlight(double dt, double nextX) {
            if (airborne) {
                flightSeconds += dt;
                double gravity = crestFlight ? CREST_GRAVITY : FLIGHT_GRAVITY;
                altitude += (verticalSpeed - .5 * gravity * dt) * dt;
                verticalSpeed -= gravity * dt;
                if (manualLaunch && Math.abs(pitch) >= 25) trickAttempt = true;
                if (altitude <= track.contactHeight(nextX)) land(nextX);
            }
            while (nextRamp < track.ramps.length && track.ramps[nextRamp] <= nextX) {
                double lip = track.ramps[nextRamp++];
                int bridge = bridgeAt(lip);
                if (lip > x && !airborne && speed >= 103) {
                    crestFlight = false;
                    airborne = true;
                    altitude = track.contactHeight(nextX) + 4;
                    launchAngle = track.angle(nextX);
                    double height = bridge >= 0 ? deck(bridge) : 0;
                    if (bridge >= 0) {
                        altitude += height;
                        launchAngle = Math.toDegrees(Math.atan(height / track.obstacles[bridge].run()));
                    }
                    verticalSpeed = impulse(bridge, height, speed);
                    flightSeconds = 0;
                    manualLaunch = wheelDirection != 0;
                    trickAttempt = manualLaunch && Math.abs(pitch) >= 25;
                    jumps++;
                }
            }
        }

        private void land(double nextX) {
            airborne = false;
            lastLandingTime = seconds;
            double angle = Math.abs(pitch);
            double grade = track.slope(nextX);
            double normal = Math.sqrt(1 + grade * grade);
            double impact = (speed * grade - verticalSpeed) / normal;
            landingImpact = clamp(impact / 230 + angle / 100, .2, 1);
            if (crestFlight) {
                double tangent = (speed + grade * verticalSpeed) / normal;
                speed = clamp(tangent, speed * .68, Math.hypot(speed, verticalSpeed));
                crestFlight = false;
            }
            if (angle > 60 + vehicle.armor * 0.9) {
                pitch = Math.copySign(ROLLOVER_ANGLE, pitch);
                return;
            }
            if (angle <= 21 && flightSeconds >= 0.32) {
                cleanLandings++;
                if (trickAttempt) {
                    tricks++;
                    streak++;
                    lastTrickBonus = 6 + 2 * Math.min(streak - 1, 4);
                    lastTrickTime = seconds;
                    stuntCoins += lastTrickBonus;
                    boost = 2.65;
                }
            } else {
                streak = 0;
                double severity = clamp((angle - 21) / 45, 0, 1);
                speed *= 1 - severity * (0.24 + landingImpact * 0.15);
            }
        }

        private void updateWheelFigure(double dt, int request) {
            if (rolledOver || failure != null) {
                resetWheelFigure();
                return;
            }
            if (wheelDirection != 0 && (airborne || finished || pitch * wheelDirection < 9)) {
                if (!airborne && wheelSeconds >= 0.23) {
                    lastWheelBonus = wheelBonus();
                    lastWheelTime = seconds;
                    lastWheelDirection = wheelDirection;
                    wheelCoins += lastWheelBonus;
                    wheelFigures++;
                }
                resetWheelFigure();
            }
            if (finished || airborne || speed < 35) return;
            if (wheelDirection == 0 && request != 0 && pitch * request >= 12) {
                wheelDirection = request;
            }
            if (wheelDirection == 0) return;
            // Relative wheel elevation follows the axle spacing and the vehicle's pitch.
            double elevation = 79 * Math.sin(Math.toRadians(Math.abs(pitch)));
            wheelSeconds += dt;
            wheelPeak = Math.max(wheelPeak, elevation);
            wheelHeightIntegral += elevation * dt;
        }

        private void resetWheelFigure() {
            wheelDirection = 0;
            wheelSeconds = 0;
            wheelHeightIntegral = 0;
            wheelPeak = 0;
        }

        int wheelBonus() {
            return (int) Math.round(wheelSeconds * 5 + wheelHeightIntegral * 0.21 + wheelPeak * 0.16);
        }

        // Blend from the grounded axle pivot to rotation about the centre
        // in free flight, then align with the landing slope on approach.
        double flightBlend() {
            double t = clamp((airHeight() - 4) / 32, 0, 1);
            return t * t * (3 - 2 * t);
        }

        double bodyAngle(double position) {
            double road = track.angle(position);
            if (!airborne) {
                int bridge = bridgeAt(position);
                return bridge < 0 ? road : Math.toDegrees(Math.atan(deck(bridge) / track.obstacles[bridge].run()));
            }
            double arc = launchAngle * Math.exp(-flightSeconds * 4) + verticalSpeed * 0.07;
            if (crestFlight) {
                double trajectory = Math.toDegrees(Math.atan2(verticalSpeed, speed));
                arc = trajectory * .78 + launchAngle * .22;
            }
            return road + (arc - road) * flightBlend();
        }

        double airHeight() { return airborne ? Math.max(0, altitude - track.contactHeight(x)) : 0; }

        boolean isOver() { return finished || rolledOver || failure != null; }

        int bonus() { return finished ? 18 : 0; }

        int collected() { return coins + stuntCoins + wheelCoins + ringCount * RING_PRIZE; }

        int reward() { return collected() + bonus(); }
    }

    private static double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }

    static int purchase(int balance, int price) {
        return balance >= price ? balance - price : -1;
    }

    private World() {}
}
