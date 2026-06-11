package com.simplilearn.capstone2.seed;

import com.simplilearn.capstone2.dao.*;
import com.simplilearn.capstone2.entity.BulkShowtimeRequest;
import com.simplilearn.capstone2.entity.*;
import com.simplilearn.capstone2.service.MovieTicketService;
import com.simplilearn.capstone2.service.QrCodeService;
import com.simplilearn.capstone2.service.SeatService;
import com.simplilearn.capstone2.service.UserService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import com.google.zxing.WriterException;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;

/**
 * Seeds the database with branches, salles, seats, users, 8 films (with optional posters from "images posters" folder),
 * and showtimes for 3 weeks per film. Runs once at startup when tables are empty.
 */
@Component
@Order(100)
public class DatabaseSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DatabaseSeeder.class);

    @Value("${app.seed.enabled:true}")
    private boolean seedEnabled;

    /** Folder for poster images (e.g. project root "images posters" or "images posters/"). */
    @Value("${app.seed.posters-dir:images posters}")
    private String postersDir;

    /** If true, clear branch/salle/seat/film/ticket/order/cart/payment data then seed. Use on empty or dev DB only. */
    @Value("${app.seed.clean-and-reseed:false}")
    private boolean cleanAndReseed;

    /** If set (e.g. 9977), update all existing users' passwords to this value at startup. Leave empty to skip. */
    @Value("${app.seed.reset-all-passwords-to:}")
    private String resetAllPasswordsTo;

    /** If true, add 3 weeks of showtimes for existing films that have none in the date range. */
    @Value("${app.seed.add-showtimes-for-existing-films:true}")
    private boolean addShowtimesForExistingFilms;

    /** When there are no orders (e.g. after a fresh reset), insert realistic demo bookings with seats and payments. */
    @Value("${app.seed.demo-orders:true}")
    private boolean demoOrders;

    /** With {@link #cleanAndReseed}, also delete every user except {@code admin123} so only admin + seeded demo users remain. */
    @Value("${app.seed.wipe-non-seed-users:false}")
    private boolean wipeNonSeedUsers;

    @Autowired
    private BranchDao branchDao;
    @Autowired
    private SalleDao salleDao;
    @Autowired
    private SeatDao seatDao;
    @Autowired
    private FilmDao filmDao;
    @Autowired
    private MovieTicketDao movieTicketDao;
    @Autowired
    private UserDao userDao;
    @Autowired
    private RoleDao roleDao;
    @Autowired
    private MovieTicketService movieTicketService;
    @Autowired
    private UserService userService;
    @Autowired
    private CartDao cartDao;
    @Autowired
    private OrderDetailDao orderDetailDao;
    @Autowired
    private PaymentDao paymentDao;
    @Autowired
    private PosterDao posterDao;
    @Autowired
    private FilmReviewDao filmReviewDao;
    @Autowired
    private SeatService seatService;
    @Autowired
    private QrCodeService qrCodeService;
    @Autowired
    private TransactionTemplate transactionTemplate;

    private static final String ORDER_COMPLETED = "Completed";
    private static final String ORDER_PENDING = "Pending";

    /** Demo checkout rows: believable names, addresses, and emails (one pending payment for testing). */
    private static final List<DemoOrderSpec> DEMO_ORDER_SPECS = Arrays.asList(
            new DemoOrderSpec("ahmed", "Ahmed Jim", "42 River Road, Apt 3B, Springfield, IL 62701",
                    "+1-217-555-0142", "", "ahmed@email.com", 2, ORDER_COMPLETED, 52),
            new DemoOrderSpec("sara", "Sara Khan", "18 Maple Lane, Columbus, OH 43215",
                    "+1-614-555-0198", "+1-614-555-0111", "sara.khan@mail.com", 2, ORDER_COMPLETED, 40),
            new DemoOrderSpec("omar", "Omar Ali", "900 King St W, Toronto, ON M6K 0H1",
                    "+1-416-555-0167", "", "omar.ali@mail.com", 3, ORDER_COMPLETED, 28),
            new DemoOrderSpec("Ammar", "Ammar Sultan", "2200 Oakwood Blvd, Ann Arbor, MI 48104",
                    "+1-734-555-0133", "", "ammar.sultan@mail.com", 1, ORDER_COMPLETED, 18),
            new DemoOrderSpec("Salim", "Salim AMS", "55 Harbor View, San Diego, CA 92101",
                    "+1-858-555-0179", "", "salim.ams@mail.com", 2, ORDER_COMPLETED, 8),
            new DemoOrderSpec("ahmed", "Ahmed Jim", "42 River Road, Apt 3B, Springfield, IL 62701",
                    "+1-217-555-0142", "", "ahmed@email.com", 2, ORDER_PENDING, 0)
    );

    @Override
    public void run(ApplicationArguments args) {
        if (!seedEnabled) {
            log.info("Database seeding is disabled (app.seed.enabled=false).");
            return;
        }
        try {
            cleanupOrphanSalles();
            if (resetAllPasswordsTo != null && !resetAllPasswordsTo.isEmpty()) {
                resetAllUserPasswordsTo(resetAllPasswordsTo);
            }
            if (cleanAndReseed) {
                log.warn("app.seed.clean-and-reseed=true: clearing branch/salle/seat/film/ticket/order data...");
                clearDataForReseed();
            }
            seedBranchesAndSalles();
            seedExtraUsers();
            seedFilmsAndShowtimes();
            if (addShowtimesForExistingFilms) {
                seedShowtimesForExistingFilms();
            }
            seedExternalRatingsAndSampleReviews();
            if (demoOrders) {
                transactionTemplate.executeWithoutResult(status -> seedDemoBookingsIfNoOrders());
            }
        } catch (Exception e) {
            log.error("Database seeding failed", e);
        }
    }

    /** Removes salles that have no branch (old orphan data). Deletes their tickets, seats, then the salles. */
    private void cleanupOrphanSalles() {
        List<Salle> orphans = StreamSupport.stream(salleDao.findAll().spliterator(), false)
                .filter(s -> s.getBranch() == null)
                .collect(Collectors.toList());
        if (orphans.isEmpty()) return;
        List<Integer> orphanIds = orphans.stream().map(Salle::getSalleId).collect(Collectors.toList());
        log.info("Removing {} orphan salles (branch_id NULL): {}", orphans.size(), orphanIds);
        List<MovieTickets> ticketsToDelete = StreamSupport.stream(movieTicketDao.findAll().spliterator(), false)
                .filter(mt -> mt.getSalle() != null && orphanIds.contains(mt.getSalle().getSalleId()))
                .collect(Collectors.toList());
        movieTicketDao.deleteAll(ticketsToDelete);
        List<Seat> seatsToDelete = StreamSupport.stream(seatDao.findAll().spliterator(), false)
                .filter(s -> s.getSalle() != null && orphanIds.contains(s.getSalle().getSalleId()))
                .collect(Collectors.toList());
        StreamSupport.stream(orderDetailDao.findAll().spliterator(), false).forEach(o -> {
            if (o.getSeats() != null) o.getSeats().removeAll(seatsToDelete);
            orderDetailDao.save(o);
        });
        seatDao.deleteAll(seatsToDelete);
        salleDao.deleteAll(orphans);
        log.info("Orphan salles removed.");
    }

    /** Sets every user's password to the given plain text (will be bcrypt encoded). */
    private void resetAllUserPasswordsTo(String newPassword) {
        String encoded = userService.getEncodedPassword(newPassword);
        userDao.findAll().forEach(u -> {
            u.setUserpassword(encoded);
            userDao.save(u);
        });
        log.info("Reset password for all users to the configured value.");
    }

    /** Clears data in FK-safe order so seed can run. Does not remove users/roles. */
    private void clearDataForReseed() {
        cartDao.deleteAll();
        paymentDao.deleteAll();
        StreamSupport.stream(orderDetailDao.findAll().spliterator(), false).forEach(o -> {
            if (o.getSeats() != null) o.getSeats().clear();
            orderDetailDao.save(o);
        });
        orderDetailDao.deleteAll();
        movieTicketDao.deleteAll();
        filmReviewDao.deleteAll();
        filmDao.findAll().forEach(f -> { f.setMoviePoster(null); filmDao.save(f); });
        filmDao.deleteAll();
        posterDao.deleteAll();
        seatDao.deleteAll();
        salleDao.deleteAll();
        branchDao.deleteAll();
        if (wipeNonSeedUsers) {
            wipeUsersExceptAdmin();
        }
        log.info("Cleared data for reseed.");
    }

    private void wipeUsersExceptAdmin() {
        List<User> all = StreamSupport.stream(userDao.findAll().spliterator(), false).collect(Collectors.toList());
        int removed = 0;
        for (User u : all) {
            if ("admin123".equals(u.getUserName())) {
                continue;
            }
            userDao.delete(u);
            removed++;
        }
        log.info("Removed {} non-admin users (app.seed.wipe-non-seed-users=true).", removed);
    }

    private void seedBranchesAndSalles() {
        if (branchDao.count() > 0) {
            log.info("Branches already exist, skipping branch/salle/seat seed.");
            return;
        }
        log.info("Seeding branches, salles, and seats...");
        List<Branch> branches = new ArrayList<>();
        branches.add(saveBranch("Branch North", "100 Cinema Ave, North District"));
        branches.add(saveBranch("Branch Central", "200 Plaza St, Central"));
        branches.add(saveBranch("Branch South", "300 Mall Rd, South Side"));

        for (Branch branch : branches) {
            for (int i = 1; i <= 8; i++) {
                Salle salle = new Salle("Screen " + i, 50);
                salle.setBranch(branch);
                salle = salleDao.save(salle);
                createSeatsForSalle(salle);
            }
        }
        log.info("Seeded 3 branches, 24 salles (8 per branch), 50 seats per salle.");
    }

    private Branch saveBranch(String name, String address) {
        Branch b = new Branch(name, address);
        return branchDao.save(b);
    }

    /**
     * Returns one salle ID per branch (so showtimes can be added in every branch).
     * Order is by branch id so it is stable.
     */
    private List<Integer> getOneSalleIdPerBranch() {
        Map<Integer, Integer> branchToSalle = new LinkedHashMap<>();
        StreamSupport.stream(salleDao.findAll().spliterator(), false)
                .filter(s -> s.getBranch() != null)
                .sorted(Comparator.comparing(s -> s.getBranch().getBranchId()))
                .forEach(s -> branchToSalle.putIfAbsent(s.getBranch().getBranchId(), s.getSalleId()));
        return new ArrayList<>(branchToSalle.values());
    }

    private void createSeatsForSalle(Salle salle) {
        for (int j = 1; j <= 50; j++) {
            int col = j % 10 == 0 ? 10 : j % 10;
            int row = (j - 1) / 10;
            String seatNumber = String.format("%c%d", (char) ('A' + row), col);
            Seat seat = new Seat(seatNumber, salle);
            seat.setSeatState(Seat.STATE_AVAILABLE);
            seat.setRowIndex(row);
            seat.setColIndex(col);
            seatDao.save(seat);
        }
    }

    private void seedExtraUsers() {
        String[][] users = {
                {"ahmed", "Ahmed Jim", "9977"},
                {"Ammar", "Ammar Sultan", "9977"},
                {"Salim", "Salim AMS", "9977"},
                {"sara", "Sara Khan", "9977"},
                {"omar", "Omar Ali", "9977"}
        };
        Role userRole = roleDao.findById("User").orElse(null);
        if (userRole == null) return;
        for (String[] u : users) {
            if (userDao.findById(u[0]).isEmpty()) {
                User user = new User();
                user.setUserName(u[0]);
                user.setFullName(u[1]);
                user.setUserpassword(userService.getEncodedPassword(u[2]));
                user.setEnabled(true);
                user.setRole(Set.of(userRole));
                userDao.save(user);
                log.info("Seeded user: {}", u[0]);
            }
        }
    }

    private static final class FilmData {
        final String movieName, genre, director, actors, language, description, duration;
        final double actualPrice, discountedPrice;

        FilmData(String movieName, String genre, String director, String actors, String language,
                 String description, String duration, double actualPrice, double discountedPrice) {
            this.movieName = movieName;
            this.genre = genre;
            this.director = director;
            this.actors = actors;
            this.language = language;
            this.description = description;
            this.duration = duration;
            this.actualPrice = actualPrice;
            this.discountedPrice = discountedPrice;
        }
    }

    private void seedFilmsAndShowtimes() {
        if (filmDao.count() > 0) {
            log.info("Films already exist, skipping film/showtime seed.");
            return;
        }
        log.info("Seeding 8 films with posters and showtimes for 3 weeks...");
        List<FilmData> filmsData = Arrays.asList(
                new FilmData("Dune: Part Two", "Sci-Fi, Drama", "Denis Villeneuve",
                        "Timothée Chalamet, Zendaya, Rebecca Ferguson", "English",
                        "Paul Atreides unites with the Fremen to fight for Arrakis.", "2h 25m", 14.00, 11.00),
                new FilmData("Venom: The Last Dance", "Action, Sci-Fi", "Andy Serkis",
                        "Tom Hardy, Michelle Williams, Woody Harrelson", "English",
                        "Eddie Brock faces a new symbiote threat.", "2h 10m", 13.50, 10.50),
                new FilmData("Project Artemis", "Comedy, Fantasy", "Greta Gerwig",
                        "Scarlett Johansson, Channing Tatum, Greg Kinnear", "English",
                        "A filmmaker discovers she can enter the world of her past films.", "1h 55m", 12.00, 9.50),
                new FilmData("The Fall Guy", "Action, Comedy", "David Leitch",
                        "Ryan Gosling, Emily Blunt, Winston Duke", "English",
                        "A stuntman and a filmmaker reunite for a new production.", "2h 05m", 13.00, 10.00),
                new FilmData("Furiosa: A Mad Max Saga", "Action, Adventure", "George Miller",
                        "Anya Taylor-Joy, Chris Hemsworth, Tom Burke", "English",
                        "Max Rockatansky returns in the wasteland.", "2h 28m", 14.50, 11.50),
                new FilmData("Minecraft", "Adventure, Comedy", "Jared Hess",
                        "Jack Black, Awkwafina, Viola Davis", "English",
                        "Minecraft comes to the big screen.", "1h 45m", 11.00, 8.50),
                new FilmData("Red One", "Action, Adventure", "Jake Kasdan",
                        "Dwayne Johnson, Chris Evans, Lucy Liu", "English",
                        "A pilot discovers a family secret and a red one.", "2h 00m", 13.00, 10.00),
                new FilmData("Kinds of Kindness", "Fantasy, Comedy", "Yorgos Lanthimos",
                        "Emma Stone, Mark Ruffalo, Willem Dafoe", "English",
                        "Bella evolves in 1800s Europe.", "2h 44m", 14.00, 11.00)
        );

        // Try posters dir: from project root "images posters" or backend dir "images posters" or "../images posters"
        Path posterBase = Paths.get(postersDir).toAbsolutePath();
        if (!Files.isDirectory(posterBase)) {
            Path parent = Paths.get("../" + postersDir).toAbsolutePath().normalize();
            if (Files.isDirectory(parent)) posterBase = parent;
        }
        boolean hasPosterDir = Files.isDirectory(posterBase);
        if (hasPosterDir) log.info("Using poster images from: {}", posterBase);

        /** One salle per branch (so showtimes are added in every branch). */
        List<Integer> salleIdsPerBranch = getOneSalleIdPerBranch();
        if (salleIdsPerBranch.isEmpty()) {
            log.warn("No salles with branch found. Run seed with branches/salles first.");
            return;
        }

        LocalDate startDate = LocalDate.now();
        LocalDate endDate = startDate.plusWeeks(3);
        List<String> allShowTimes = new ArrayList<>();
        for (LocalDate d = startDate; !d.isAfter(endDate); d = d.plusDays(1)) {
            allShowTimes.add(d.atTime(14, 0).toString());
            allShowTimes.add(d.atTime(19, 0).toString());
            allShowTimes.add(d.atTime(21, 30).toString());
        }

        for (FilmData fd : filmsData) {
            Film film = new Film(fd.movieName, fd.genre, fd.director, fd.actors, fd.language, fd.description, fd.duration);
            Set<Posters> posters = loadPosterForFilmByName(fd.movieName, posterBase, hasPosterDir);
            if (!posters.isEmpty()) film.setMoviePoster(posters);
            film = filmDao.save(film);

            for (Integer salleId : salleIdsPerBranch) {
                BulkShowtimeRequest bulk = new BulkShowtimeRequest();
                bulk.setFilmId(film.getFilmId());
                bulk.setSalleId(salleId);
                bulk.setActualPrice(fd.actualPrice);
                bulk.setDiscountedPrice(fd.discountedPrice);
                bulk.setShowTimes(new ArrayList<>(allShowTimes));
                try {
                    movieTicketService.addBulkShowtimes(bulk);
                } catch (Exception e) {
                    log.warn("Bulk showtimes failed for film {} salle {}: {}", film.getMovieName(), salleId, e.getMessage());
                }
            }
        }
        log.info("Seeded 8 films and showtimes for 3 weeks (all branches).");
    }

    /**
     * For each existing film that has no showtimes in the next 3 weeks, add bulk showtimes
     * (same times as in seedFilmsAndShowtimes). Idempotent: skips films that already have tickets in range.
     */
    private void seedShowtimesForExistingFilms() {
        List<Film> allFilms = StreamSupport.stream(filmDao.findAll().spliterator(), false)
                .collect(Collectors.toList());
        if (allFilms.isEmpty()) return;

        List<Integer> salleIdsPerBranch = getOneSalleIdPerBranch();
        if (salleIdsPerBranch.isEmpty()) {
            log.warn("No salles with branch found, skipping showtimes for existing films.");
            return;
        }

        LocalDateTime rangeStart = LocalDateTime.now();
        LocalDateTime rangeEnd = LocalDate.now().plusWeeks(3).atTime(23, 59, 59);
        List<MovieTickets> inRange = movieTicketDao.findByShowTimeBetweenOrderByShowTimeAsc(rangeStart, rangeEnd);
        Set<Integer> filmIdsWithShowtimes = inRange.stream()
                .map(t -> t.getFilm() != null ? t.getFilm().getFilmId() : 0)
                .filter(id -> id != 0)
                .collect(Collectors.toSet());

        LocalDate startDate = LocalDate.now();
        LocalDate endDate = startDate.plusWeeks(3);
        List<String> allShowTimes = new ArrayList<>();
        for (LocalDate d = startDate; !d.isAfter(endDate); d = d.plusDays(1)) {
            allShowTimes.add(d.atTime(14, 0).toString());
            allShowTimes.add(d.atTime(19, 0).toString());
            allShowTimes.add(d.atTime(21, 30).toString());
        }

        Map<String, double[]> priceByMovieName = new HashMap<>();
        priceByMovieName.put("Dune: Part Two", new double[]{14.00, 11.00});
        priceByMovieName.put("Venom: The Last Dance", new double[]{13.50, 10.50});
        priceByMovieName.put("Project Artemis", new double[]{12.00, 9.50});
        priceByMovieName.put("The Fall Guy", new double[]{13.00, 10.00});
        priceByMovieName.put("Furiosa: A Mad Max Saga", new double[]{14.50, 11.50});
        priceByMovieName.put("Minecraft", new double[]{11.00, 8.50});
        priceByMovieName.put("Red One", new double[]{13.00, 10.00});
        priceByMovieName.put("Kinds of Kindness", new double[]{14.00, 11.00});

        int added = 0;
        for (Film film : allFilms) {
            if (filmIdsWithShowtimes.contains(film.getFilmId())) continue;
            double[] prices = priceByMovieName.getOrDefault(film.getMovieName(), new double[]{12.00, 10.00});
            for (Integer salleId : salleIdsPerBranch) {
                BulkShowtimeRequest bulk = new BulkShowtimeRequest();
                bulk.setFilmId(film.getFilmId());
                bulk.setSalleId(salleId);
                bulk.setActualPrice(prices[0]);
                bulk.setDiscountedPrice(prices[1]);
                bulk.setShowTimes(new ArrayList<>(allShowTimes));
                try {
                    movieTicketService.addBulkShowtimes(bulk);
                    added++;
                    log.info("Added 3-week showtimes for film: {} (salle {})", film.getMovieName(), salleId);
                } catch (Exception e) {
                    log.warn("Bulk showtimes failed for film {} salle {}: {}", film.getMovieName(), salleId, e.getMessage());
                }
            }
        }
        if (added > 0) {
            log.info("Added showtimes for existing films across all branches ({} bulk adds).", added);
        }

        seedPostersForExistingFilms(allFilms);
    }

    /**
     * For existing films that have no posters, try to load from "images posters" by film name;
     * if still missing (no folder or no matching file), copy image bytes from any existing poster row.
     */
    private void seedPostersForExistingFilms(List<Film> allFilms) {
        Path posterBase = Paths.get(postersDir).toAbsolutePath();
        if (!Files.isDirectory(posterBase)) {
            Path parent = Paths.get("../" + postersDir).toAbsolutePath().normalize();
            if (Files.isDirectory(parent)) posterBase = parent;
        }
        boolean hasPosterDir = Files.isDirectory(posterBase);

        if (hasPosterDir) {
            for (Film film : allFilms) {
                if (film.getMoviePoster() != null && !film.getMoviePoster().isEmpty()) continue;
                Set<Posters> posters = loadPosterForFilmByName(film.getMovieName(), posterBase, true);
                if (!posters.isEmpty()) {
                    film.setMoviePoster(posters);
                    filmDao.save(film);
                    log.info("Attached poster for film: {}", film.getMovieName());
                }
            }
        } else {
            log.debug("Poster directory not found ({}), skipping file-based poster attach.", postersDir);
        }

        attachDonorPosterCopiesForFilmsStillMissing();
    }

    /**
     * Ensures every film has at least one poster by cloning bytes from an existing {@code movie_poster} row.
     */
    private void attachDonorPosterCopiesForFilmsStillMissing() {
        Optional<Posters> donorOpt = StreamSupport.stream(posterDao.findAll().spliterator(), false)
                .filter(p -> p.getPic() != null && p.getPic().length > 0)
                .findFirst();
        if (donorOpt.isEmpty()) {
            log.warn("No movie_poster rows with image data; cannot attach fallback posters.");
            return;
        }
        Posters donor = donorOpt.get();
        String mime = donor.getType() != null && !donor.getType().isEmpty() ? donor.getType() : "image/jpeg";
        List<Film> films = StreamSupport.stream(filmDao.findAll().spliterator(), false).collect(Collectors.toList());
        for (Film film : films) {
            if (film.getMoviePoster() != null && !film.getMoviePoster().isEmpty()) continue;
            String safe = film.getMovieName() == null ? "film" : film.getMovieName().replaceAll("[^a-zA-Z0-9._-]+", "-");
            String name = "fallback-" + film.getFilmId() + "-" + safe + ".jpg";
            byte[] copy = Arrays.copyOf(donor.getPic(), donor.getPic().length);
            film.setMoviePoster(Set.of(new Posters(name, mime, copy)));
            filmDao.save(film);
            log.info("Attached fallback copied poster for film: {}", film.getMovieName());
        }
    }

    /**
     * Load poster image from "images posters" by film name. Tries exact name and sanitized name
     * (colon removed, e.g. "Dune Part Two") with extensions .jpg, .jpeg, .png. Also scans directory
     * for any file whose base name matches the film name (ignoring extension).
     */
    private Set<Posters> loadPosterForFilmByName(String movieName, Path posterBase, boolean hasPosterDir) {
        Set<Posters> set = new HashSet<>();
        if (!hasPosterDir || movieName == null || movieName.isEmpty()) return set;
        // Sanitize for filesystem: no colons (invalid on Windows), collapse spaces
        String sanitized = movieName.replace(":", " ").replaceAll("\\s+", " ").trim();
        String[] extensions = { ".jpg", ".jpeg", ".png" };
        for (String ext : extensions) {
            Path file = posterBase.resolve(sanitized + ext);
            if (!Files.isRegularFile(file)) {
                // Try original name only if it has no colon (e.g. "Minecraft")
                String safeName = movieName.contains(":") ? sanitized : movieName;
                file = posterBase.resolve(safeName + ext);
            }
            if (Files.isRegularFile(file)) {
                try {
                    String name = file.getFileName().toString();
                    byte[] bytes = Files.readAllBytes(file);
                    String type = name.toLowerCase().endsWith(".png") ? "image/png" : "image/jpeg";
                    set.add(new Posters(name, type, bytes));
                    return set;
                } catch (IOException e) {
                    log.debug("Could not read poster {}: {}", file, e.getMessage());
                }
            }
        }
        try {
            Files.list(posterBase).filter(Files::isRegularFile).forEach(p -> {
                String base = p.getFileName().toString();
                int dot = base.lastIndexOf('.');
                String nameNoExt = dot > 0 ? base.substring(0, dot) : base;
                if (nameNoExt.equals(movieName) || nameNoExt.equals(sanitized)
                        || nameNoExt.replace(" ", "").equalsIgnoreCase(sanitized.replace(" ", ""))) {
                    try {
                        byte[] bytes = Files.readAllBytes(p);
                        String type = base.toLowerCase().endsWith(".png") ? "image/png" : "image/jpeg";
                        set.add(new Posters(base, type, bytes));
                    } catch (IOException e) {
                        log.debug("Could not read poster {}: {}", p, e.getMessage());
                    }
                }
            });
        } catch (IOException e) {
            log.debug("Could not list poster dir: {}", e.getMessage());
        }
        return set;
    }

    /**
     * Fills IMDb / Rotten Tomatoes / Metacritic-style fields when null (curated demo values, not live APIs).
     * Adds a few viewer reviews when the review table is empty.
     */
    private void seedExternalRatingsAndSampleReviews() {
        Map<String, Double> imdb = new HashMap<>();
        imdb.put("Dune: Part Two", 8.5);
        imdb.put("Venom: The Last Dance", 6.2);
        imdb.put("Project Artemis", 6.8);
        imdb.put("The Fall Guy", 7.4);
        imdb.put("Furiosa: A Mad Max Saga", 7.9);
        imdb.put("Minecraft", 5.9);
        imdb.put("Red One", 6.5);
        imdb.put("Kinds of Kindness", 7.2);

        Map<String, String[]> rt = new HashMap<>();
        rt.put("Dune: Part Two", new String[]{"93%", "95%"});
        rt.put("Venom: The Last Dance", new String[]{"37%", "80%"});
        rt.put("Project Artemis", new String[]{"62%", "71%"});
        rt.put("The Fall Guy", new String[]{"82%", "86%"});
        rt.put("Furiosa: A Mad Max Saga", new String[]{"89%", "92%"});
        rt.put("Minecraft", new String[]{"48%", "65%"});
        rt.put("Red One", new String[]{"55%", "72%"});
        rt.put("Kinds of Kindness", new String[]{"76%", "68%"});

        Map<String, Integer> metacritic = new HashMap<>();
        metacritic.put("Dune: Part Two", 79);
        metacritic.put("Venom: The Last Dance", 41);
        metacritic.put("Project Artemis", 58);
        metacritic.put("The Fall Guy", 73);
        metacritic.put("Furiosa: A Mad Max Saga", 81);
        metacritic.put("Minecraft", 45);
        metacritic.put("Red One", 52);
        metacritic.put("Kinds of Kindness", 71);

        List<Film> films = StreamSupport.stream(filmDao.findAll().spliterator(), false).collect(Collectors.toList());
        for (Film f : films) {
            String n = f.getMovieName();
            boolean dirty = false;
            if (f.getImdbRating() == null && imdb.containsKey(n)) {
                f.setImdbRating(imdb.get(n));
                dirty = true;
            }
            if (f.getRottenTomatoesCritics() == null && rt.containsKey(n)) {
                f.setRottenTomatoesCritics(rt.get(n)[0]);
                f.setRottenTomatoesAudience(rt.get(n)[1]);
                dirty = true;
            }
            if (f.getMetacriticScore() == null && metacritic.containsKey(n)) {
                f.setMetacriticScore(metacritic.get(n));
                dirty = true;
            }
            if (dirty) {
                filmDao.save(f);
            }
        }

        if (filmReviewDao.count() > 0) {
            return;
        }
        Optional<User> ahmed = userDao.findById("ahmed");
        Optional<User> sara = userDao.findById("sara");
        if (!ahmed.isPresent()) {
            return;
        }
        for (Film f : films) {
            if (!"Dune: Part Two".equals(f.getMovieName()) && !"The Fall Guy".equals(f.getMovieName())) {
                continue;
            }
            filmReviewDao.save(new FilmReview(f, ahmed.get(), 5,
                    "Spectacular on the big screen — sound and visuals are incredible.", LocalDateTime.now().minusDays(3)));
            if (sara.isPresent()) {
                filmReviewDao.save(new FilmReview(f, sara.get(), 4,
                        "Really enjoyed it; a few slow scenes but overall great.", LocalDateTime.now().minusDays(1)));
            }
        }
        log.info("Seeded sample viewer reviews (empty review table only).");
    }

    /**
     * Inserts demo orders only when the order table is empty (typical after {@link #clearDataForReseed()} or SQL truncate).
     * Uses real validation rules: seats linked via {@code order_detail_seats}, payments, and QR for completed orders.
     */
    private void seedDemoBookingsIfNoOrders() {
        if (orderDetailDao.count() > 0) {
            return;
        }
        LocalDateTime now = LocalDateTime.now();
        List<MovieTickets> future = StreamSupport.stream(movieTicketDao.findAll().spliterator(), false)
                .filter(t -> t.getShowTime() != null && t.getShowTime().isAfter(now.plusHours(1)))
                .sorted(Comparator.comparing(MovieTickets::getShowTime))
                .collect(Collectors.toList());
        if (future.isEmpty()) {
            log.warn("No upcoming showtimes; skipping demo order seed.");
            return;
        }
        int created = 0;
        int n = future.size();
        for (int i = 0; i < DEMO_ORDER_SPECS.size(); i++) {
            DemoOrderSpec spec = DEMO_ORDER_SPECS.get(i);
            Optional<User> userOpt = userDao.findById(spec.userName);
            if (!userOpt.isPresent()) {
                log.warn("Demo order skipped — user not found: {}", spec.userName);
                continue;
            }
            boolean placed = false;
            for (int j = 0; j < n; j++) {
                MovieTickets mt = future.get((i + j) % n);
                List<Seat> seats = pickAvailableSeats(mt.getTicketId(), spec.seatCount);
                if (seats.size() < spec.seatCount) {
                    continue;
                }
                createDemoOrder(spec, mt, seats, userOpt.get());
                created++;
                placed = true;
                break;
            }
            if (!placed) {
                log.warn("Demo order skipped — no showtime with {} free seats for {}", spec.seatCount, spec.userName);
            }
        }
        log.info("Seeded {} demo booking(s) with seats and payments.", created);
    }

    private List<Seat> pickAvailableSeats(int ticketId, int need) {
        return seatService.getSeatsAvailableForShowtime(ticketId, null).stream()
                .filter(s -> Boolean.TRUE.equals(s.getAvailableForShowtime()))
                .limit(need)
                .collect(Collectors.toList());
    }

    private void createDemoOrder(DemoOrderSpec spec, MovieTickets mt, List<Seat> seats, User user) {
        double amount = mt.getDiscountedPrice() * seats.size();
        OrderDetail o = new OrderDetail(
                spec.fullName,
                spec.address,
                spec.phone,
                spec.altPhone == null ? "" : spec.altPhone,
                spec.orderStatus,
                amount,
                mt,
                user,
                null);
        o.setContactEmail(spec.email);
        o.setOrderDate(LocalDateTime.now().minusHours(spec.hoursAgo));

        OrderDetail saved = orderDetailDao.save(o);
        saved.setSeats(new ArrayList<>(seats));
        seatService.bookSeats(seats, saved);
        saved = orderDetailDao.save(saved);

        if (ORDER_COMPLETED.equals(spec.orderStatus)) {
            Payment p = new Payment(saved, amount, "Completed");
            String txn = "CF-DEMO-" + saved.getOrderId() + "-" + (System.currentTimeMillis() % 1_000_000L);
            p.setTransactionId(txn);
            p.setPaymentMethod("MOCK");
            p.setPaymentDate(saved.getOrderDate().plusMinutes(5));
            paymentDao.save(p);
            saved.setTransactionId(txn);
            try {
                saved.setQrCodeImageBase64(qrCodeService.generateQrCodeBase64(saved));
            } catch (WriterException | IOException e) {
                log.warn("Demo QR not generated for order {}: {}", saved.getOrderId(), e.getMessage());
            }
            orderDetailDao.save(saved);
        } else {
            Payment p = new Payment(saved, amount, "Pending");
            paymentDao.save(p);
        }
    }

    private static final class DemoOrderSpec {
        final String userName;
        final String fullName;
        final String address;
        final String phone;
        final String altPhone;
        final String email;
        final int seatCount;
        final String orderStatus;
        final long hoursAgo;

        DemoOrderSpec(String userName, String fullName, String address, String phone, String altPhone,
                      String email, int seatCount, String orderStatus, long hoursAgo) {
            this.userName = userName;
            this.fullName = fullName;
            this.address = address;
            this.phone = phone;
            this.altPhone = altPhone;
            this.email = email;
            this.seatCount = seatCount;
            this.orderStatus = orderStatus;
            this.hoursAgo = hoursAgo;
        }
    }
}
