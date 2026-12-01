package fr.elotoha.briques;

final class World {
    static final int GOLD = 0xffFFD365;
    static final int TEAL = 0xff64E7D7;
    static final int BLUE = 0xff75A3FF;
    static final int PINK = 0xffFF7597;
    static final int PURPLE = 0xffB4A3FF;
    static final int WHITE = 0xffEFF5FF;
    static final int GREEN = 0xffA9EB78;

    static final class Item {
        final String name;
        final int color;
        final int price;

        Item(String name, int color, int price) {
            this.name = name;
            this.color = color;
            this.price = price;
        }
    }

    static final Item[] PILOTS = {
        new Item("Nova", TEAL, 0), new Item("Volt", GOLD, 15),
        new Item("Ombre", PURPLE, 30), new Item("Aurore", PINK, 45),
        new Item("Ronce", GREEN, 60), new Item("Atlas", BLUE, 80)
    };
    static final Item[] CARS = {
        new Item("Rover", GOLD, 0), new Item("Comète", PINK, 20),
        new Item("Bastion", BLUE, 40), new Item("Éclipse", PURPLE, 65)
    };
    static final String[] WHEELS = {"Route", "Crampons", "Course"};
    static final String[] MOTORS = {"Standard", "Couple", "Vitesse"};
    static final int[] COLORS = {TEAL, GOLD, PINK, BLUE, PURPLE, GREEN, WHITE};

    static final class Track {
        final String name;
        final int accent;
        final double[] heights;
        final double[] bumps;
        final double length;
        final double[] coins;

        Track(String name, int accent, double[] heights, double... bumps) {
            this.name = name;
            this.accent = accent;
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

        boolean rough(double x) {
            for (double start : bumps) {
                if (x >= start && x < start + 110) return true;
            }
            return false;
        }
    }

    static final Track[] TRACKS = {
        new Track("Base Lunaire", TEAL,
            new double[]{0, 0, 26, -20, 45, 50, 0, -26, 40, 4, 0}, 720, 1630),
        new Track("Temple des Nuages", PURPLE,
            new double[]{0, 18, 60, -35, 40, -20, 56, 70, 3, -34, 50, 0, 0}, 520, 1230, 2170),
        new Track("Mégapole Atlas", GOLD,
            new double[]{0, 12, -30, 42, 64, -44, 28, -35, 36, 82, -16, 29, 0, 0}, 620, 1430, 2380)
    };

    static final class Race {
        final Track track;
        final double topSpeed;
        final double acceleration;
        final double safeSpeed;
        double x = 64;
        double speed;
        double seconds;
        double shake;
        int coins;
        int impacts;
        int nextCoin;
        boolean finished;
        boolean inRough;

        Race(Track track, int car, int wheels, int motor) {
            this.track = track;
            topSpeed = 190 + new int[]{0, 23, -10, 32}[car]
                + new int[]{0, -8, 12}[wheels] + new int[]{0, -8, 30}[motor];
            acceleration = 90 + new int[]{0, 10, -8, 18}[car]
                + new int[]{0, 8, 0}[wheels] + new int[]{0, 25, -5}[motor];
            safeSpeed = 109 + new int[]{0, 0, 18, 4}[car]
                + new int[]{0, 25, -5}[wheels];
        }

        void step(double dt, boolean throttle, boolean brake) {
            if (finished) return;
            seconds += dt;
            shake = Math.max(0, shake - dt);
            double slope = (track.ground(x + 4) - track.ground(x - 4)) / 8;
            double force = brake ? -240 : throttle ? acceleration : -44;
            speed = Math.max(0, Math.min(topSpeed, speed + (force - slope * 34) * dt));
            x = Math.min(track.length, x + speed * dt);
            boolean rough = track.rough(x);
            if (rough && speed > safeSpeed && (!inRough || shake == 0)) {
                speed *= 0.52;
                shake = 0.55;
                impacts++;
            }
            inRough = rough;
            while (nextCoin < track.coins.length && track.coins[nextCoin] <= x + 20) {
                nextCoin++;
                coins++;
            }
            finished = x >= track.length;
        }

        boolean caution() {
            return track.rough(x) || track.rough(x + 85) || track.rough(x + 125);
        }

        int bonus() {
            return finished ? 8 + Math.max(0, 6 - impacts * 2) : 0;
        }
    }

    static int purchase(int balance, int price) {
        return balance >= price ? balance - price : -1;
    }

    private World() {}
}
