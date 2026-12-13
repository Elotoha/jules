package fr.elotoha.briques;

public final class WorldTest {
    private static final double STEP = 1.0 / 60;

    public static void main(String[] args) {
        assertLava();
        assertCrests();
        assertDoorImpacts();
        assertObstacles();
        assertReverse();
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

    // Approach each moving obstacle with a full stop, then launch as it opens.
    // Only the normal pedals are used. No change to time, vehicle or obstacle state.
    private static final class Driver {
        int braking = -1, passed = -1;
        double previous;
        boolean brake(World.Race r) {
            int i = r.approaching();
            if (i < 0) return false;
            if (passed == i) return r.speed > 295;
            World.Obstacle o = r.track.obstacles[i];
            if (o.kind == World.Hazard.GAP) return r.speed > 295;
            if (o.x - r.x < 1900 && r.speed > 295 && braking != i) return true;
            double stop = o.mobile() ? 240 : 166;
            if (o.x - r.x <= stop + r.speed * r.speed / (2 * r.vehicle.setup.brake)) braking = i;
            double open = r.opening(i);
            boolean rising = open > previous;
            previous = open;
            if (braking == i && r.speed == 0 && rising && open >= .44 && open < .78) passed = i;
            return braking == i && passed != i;
        }
    }

    private static void drive(World.Replay recorder, int delay) {
        Driver driver = new Driver();
        for (int i = 0; i < 30000 && !recorder.player.isOver(); i++) {
            recorder.step(true, i < delay || driver.brake(recorder.player), false, false);
        }
    }

    private static void assertReplay() {
        for (int level = 0; level < World.TRACKS.length; level++) {
            World.Race original = create(level, 0, 0, 0);
            World.Replay first = new World.Replay(original, "");
            drive(first, 1200);
            String saved = first.improvement();
            check(saved != null, "Premier parcours " + level + " " + original.failure + " à " + original.x);
            World.Replay replay = new World.Replay(create(level, 1, 1, 1), saved);
            World.Race reference = create(level, 0, 0, 0);
            Driver driver = new Driver();
            for (int i = 0; i < saved.length() - 3; i++) {
                reference.step(World.Replay.STEP, true, i < 1200 || driver.brake(reference), false, false);
                replay.step(false, true, false, false);
                check(reference.x == replay.ghost.x && reference.pitch == replay.ghost.pitch
                    && reference.airHeight() == replay.ghost.airHeight(), "Trajectoire fidèle");
            }
            check(replay.ghost.finished && replay.player.collected() == 0, "Fantôme indépendant");
            drive(replay, 0);
            check(replay.player.finished && replay.improvement() == null, "Temps plus lent ignoré");
            World.Replay fast = new World.Replay(create(level, 0, 0, 0), saved);
            drive(fast, 0);
            check(fast.improvement() != null, "Meilleur temps remplacé");
            World.Replay crash = new World.Replay(create(level, 0, 0, 0), saved);
            for (int i = 0; i < 18000 && !crash.player.isOver(); i++) crash.step(true, false, false, false);
            check(crash.player.failure != null && crash.improvement() == null, "Tout à fond ne suffit pas");
            check(crash.player.collected() == crash.player.reward(), "Les gains sont conservés");
        }
    }

    private static void assertReverse() {
        World.Race r = create(0, 0, 0, 0);
        double dt = World.Replay.STEP;
        for (int i=0; i<114; i++) r.step(dt, true, false, false, false);
        while (r.speed > 0) r.step(dt, false, true, false, false);
        double stopped = r.x;
        int gains = r.coins;
        for (int i=0; i<50; i++) r.step(dt, false, true, false, false);
        check(r.speed == 0 && r.x == stopped, "Freinage bref sans recul");
        for (int i=0; i<330; i++) r.step(dt, false, true, false, false);
        check(r.speed == 0 && r.x == 70 && stopped > r.x && gains > 0, "Recul jusqu’au départ");
        for (int i=0; i<110; i++) r.step(dt, true, false, false, false);
        check(r.coins == gains, "Aucune pièce en double sur le retour");

        World.Race retry = create(0, 0, 0, 0);
        retry.x = retry.track.ramps[0] + 10;
        retry.nextRamp = 1;
        for (int i=0; i<310; i++) retry.step(dt, false, true, false, false);
        check(retry.nextRamp == 0 && retry.speed < 0, "Tremplin réarmé");
        for (int i=0; i<310; i++) retry.step(dt, true, false, false, false);
        check(retry.jumps > 0, "Recul puis reprise d’élan pour sauter");
    }

    private static void assertLava() {
        double dt = World.Replay.STEP;
        World.Race hot = create(World.CALDERA, 0, 0, 0);
        World.Obstacle vent = hot.track.obstacles[0];
        hot.x = vent.x;
        hot.seconds = vent.period * .75;
        hot.step(dt, false, false, false, false);
        check(hot.failure == World.Hazard.VENT, "Les flammes touchent le véhicule au sol");

        World.Race cold = create(World.CALDERA, 0, 0, 0);
        cold.x = vent.x;
        cold.seconds = vent.period * .25;
        cold.step(dt, false, false, false, false);
        check(!cold.isOver() && cold.flame(0) == 0, "Passage sûr entre les jets");

        World.Race jump = create(World.CALDERA, 0, 0, 0);
        int i = 2;
        World.Obstacle ramp = jump.track.obstacles[i];
        jump.x = ramp.x - 1;
        jump.speed = 265;
        jump.seconds = ramp.period * .75 - i*.73;
        check(jump.projectedHeight(i, ramp.width) < 0, "Saut trop court en position basse");
        jump.seconds = ramp.period * .25 - i*.73;
        check(jump.projectedHeight(i, ramp.width) > 5, "Trajectoire dégagée en position haute");
        for (int tick=0; tick<100; tick++) jump.step(dt, true, false, false, false);
        check(!jump.isOver() && jump.ringCount == 1 && jump.rings[i], "Anneau traversé une seule fois");
        check(jump.collected() == jump.coins + World.Race.RING_PRIZE, "Prime de l’anneau");
    }

    private static void assertCrests() {
        for (int level = 0; level < World.TRACKS.length; level++) {
            for (double dt : new double[]{STEP, World.Replay.STEP}) {
                World.Race fast = create(level, 0, 0, 0);
                double summit = fast.track.ramps[5] - 518;
                fast.x = summit - 270;
                fast.nextRamp = 5;
                fast.speed = 340;
                fast.airborne = true;
                fast.altitude = fast.track.contactHeight(fast.x) + 6;
                fast.verticalSpeed = -140;
                double peak = 0;
                for (int i = 0; i < 600 && fast.x < summit + 460; i++) {
                    fast.step(dt, true, false, false, false);
                    peak = Math.max(peak, fast.airHeight());
                }
                check(fast.jumps > 0 && peak > 70 && !fast.airborne && fast.lastLandingTime > 1,
                    "Après une réception au pied de la côte, l’élan doit porter au-delà du sommet " + level);
                World.Race slow = create(level, 0, 0, 0);
                slow.nextRamp = 5;
                slow.x = summit - 22;
                slow.speed = 80;
                while (slow.x < summit + 35 && slow.speed > 0) slow.step(dt, false, false, false, false);
                check(slow.x > summit && slow.jumps == 0, "Passage lent sans décollage artificiel");
            }
        }
    }

    private static void assertDoorImpacts() {
        World.Race r = create(0, 0, 0, 0);
        int gate = 2;
        double edge = r.track.obstacles[gate].x - 58;
        r.x = edge - .2;
        r.speed = 56;
        r.step(World.Replay.STEP, false, false, false, false);
        check(!r.isOver() && r.speed == 0 && r.x <= edge, "Petit choc absorbé devant la porte");
        for (int i=0; i<350; i++) r.step(World.Replay.STEP, true, false, false, false);
        check(!r.isOver() && r.x > edge + 120, "Reprise à l’ouverture");
        World.Race hard = create(0, 0, 0, 0);
        hard.x = edge - 1;
        hard.speed = 270;
        hard.step(World.Replay.STEP, false, false, false, false);
        check(hard.failure == World.Hazard.DOOR && hard.doorImpact > 260, "Impact violent sur la porte");
        World.Race scrape = create(0, 0, 0, 0);
        scrape.x = edge - 1;
        scrape.speed = 270;
        scrape.triggered[gate] = 0;
        scrape.seconds = 1.45 + .033 * scrape.track.obstacles[gate].period;
        scrape.step(World.Replay.STEP, false, false, false, false);
        check(!scrape.isOver() && scrape.speed < 240 && scrape.lastScrape > 0, "Frottement toléré");
    }

    private static void assertObstacles() {
        double dt = World.Replay.STEP;
        for (int level=0; level<World.TRACKS.length; level++) {
            World.Track track = World.TRACKS[level];
            double steepest = 0;
            for (double x=0; x<track.length; x+=12) steepest = Math.max(steepest,track.slope(x));
            check(steepest > 1, "Au moins une montée de plus de 45 degrés");
            for (int i=0; i<track.obstacles.length; i++) {
                World.Obstacle o = track.obstacles[i];
                World.Race test = create(level, 0, 0, 0);
                test.x = o.x - 1;
                test.speed = o.kind == World.Hazard.GAP ? 65 : 265;
                if (o.kind == World.Hazard.PRESS || o.kind == World.Hazard.VENT || o.mobile()) {
                    test.seconds = 2.75 * o.period - i * .73;
                }
                test.coins = 3;
                for (int k=0; k<150 && !test.isOver(); k++) test.step(dt, false, false, false, false);
                check(test.failure == o.kind && test.reward() >= 3, "Collision attendue " + o.kind);
                if (o.mobile()) {
                    World.Race clear = create(level, 0, 0, 0);
                    clear.x = o.x - 1;
                    clear.speed = 265;
                    clear.seconds = 2.25 * o.period - i * .73;
                    for (int k=0; k<150; k++) clear.step(dt, false, false, false, false);
                    check(!clear.isOver() && clear.x > o.x + o.width, "Bascule levée au bon moment");
                }
            }
        }
        World.Race low = create(0, 0, 0, 0);
        World.Race high = create(0, 0, 0, 0);
        low.x = high.x = low.track.coins[17] - 33;
        high.pitch = 40;
        low.step(dt, false, false, false, false);
        high.step(dt, false, false, false, false);
        check(!low.taken[17] && high.taken[17], "Une pièce haute demande une levée");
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
            lift.speed = 36;
            for (int i = 0; i < 120; i++) lift.step(dt, true, false, front, !front);
            double angle = Math.abs(lift.pitch);
            check(angle > 48 && angle < 60, "Une seconde laisse une marge de correction.");
            for (int i = 0; i < 22; i++) lift.step(dt, true, false, !front, front);
            check(Math.abs(lift.pitch) < angle, "Une contre-pression corrige la rotation.");
            for (int i = 0; i < 140; i++) lift.step(dt, false, false, false, false);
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
            drive(recorder, 0);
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
        for (int i = 0; i < 60; i++) race.step(STEP, true, true, false, false);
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
        for (int i = 0; i < 232; i++) race.step(STEP, true, false, false, false);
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
                && (race.track.ramps[race.nextRamp] - race.x < race.speed * 0.55 || (race.x > 1250 && race.x < 1610));
            race.step(STEP, true, false, tilt, false);
            height = Math.max(height, race.airHeight());
        }
        check(race.jumps >= 2 && height > 30, "Les tremplins soulèvent réellement le véhicule.");
        check(race.tricks == 2 && race.cleanLandings >= 2 && race.streak == 2, "Incliner puis relâcher valide une série.");
        check(race.stuntCoins == 14 && race.boost > 2, "Les figures rapportent 6 puis 8 pièces et déclenchent un turbo.");
        for (int i = 0; i < 52 && !race.isOver(); i++) race.step(STEP, true, false, false, false);
        check(race.speed > race.vehicle.topSpeed + 30, "Le turbo améliore réellement la vitesse.");
        for (int i = 0; i < 160 && !race.isOver(); i++) race.step(STEP, true, true, true, false);
        check(race.rolledOver && race.reward() == race.coins + 14, "La casse conserve le gain des figures.");

        World.Race straight = create(0, 0, 0, 0);
        World.Race styled = create(0, 0, 0, 0);
        for (int i = 0; i < 6000 && styled.x < 2750; i++) {
            straight.step(STEP, true, false, false, false);
            boolean tilt = !styled.airborne && styled.nextRamp < styled.track.ramps.length
                && styled.track.ramps[styled.nextRamp] - styled.x < styled.speed * 0.55;
            styled.step(STEP, true, false, tilt, false);
        }
        check(styled.x > straight.x && styled.tricks > 0,
            "Une course avec des figures peut améliorer le chrono.");
    }

    private static void assertWheelFigures() {
        World.Race launch = create(0, 0, 0, 0);
        for (int i=0; i<500 && launch.speed < 65; i++) launch.step(World.Replay.STEP, true, false, false, false);
        for (int i=0; i<150 && launch.pitch < 32; i++) launch.step(World.Replay.STEP, true, false, true, false);
        for (int i=0; i<160 && launch.jumps == 0; i++) launch.step(World.Replay.STEP, true, false, false, false);
        check(launch.wheelCoins > 0, "Même sous accélération, relâcher valide la levée avant le tremplin");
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
            race.step(STEP, false, false, false, false);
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
                        Driver driver = new Driver();
                        for (int frame = 0; frame < 14400 && !race.isOver(); frame++) {
                            race.step(STEP, true, driver.brake(race), false, false);
                        }
                        if (!race.finished || race.coins == 0 || race.coins >= race.track.coins.length || race.jumps == 0
                            || race.cleanLandings == 0 || race.reward() <= race.coins) {
                            throw new AssertionError("Échec " + race.failure + " à " + race.x + " réglage " + setup + " niveau "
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
