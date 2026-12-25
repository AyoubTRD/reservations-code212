package ma.uca.code212;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Disponibilités d'un matériel sur une plage d'ouverture, à partir de ses réservations. */
public final class Planning {
    /** Le Maroc change d'heure pendant le ramadan : une durée se calcule dans le fuseau du centre. */
    private static final ZoneId FUSEAU = ZoneId.of("Africa/Casablanca");

    public record Creneau(LocalDateTime debut, LocalDateTime fin) {
        public Duration duree() {
            return Duration.between(debut.atZone(FUSEAU), fin.atZone(FUSEAU));
        }
    }

    private final LocalDateTime ouverture;
    private final LocalDateTime fermeture;
    private final List<Reservation> reservations;

    public Planning(LocalDateTime ouverture, LocalDateTime fermeture, List<Reservation> reservations) {
        if (!ouverture.isBefore(fermeture)) {
            throw new IllegalArgumentException("L'ouverture doit précéder la fermeture");
        }
        this.ouverture = ouverture;
        this.fermeture = fermeture;
        this.reservations = reservations.stream()
            .filter(reservation -> reservation.debut().isBefore(fermeture))
            .filter(reservation -> reservation.fin().isAfter(ouverture))
            .sorted(Comparator.comparing(Reservation::debut))
            .toList();
    }

    public List<Creneau> creneauxLibres() {
        var libres = new ArrayList<Creneau>();
        var curseur = ouverture;
        for (var reservation : reservations) {
            if (curseur.isBefore(reservation.debut())) {
                libres.add(new Creneau(curseur, reservation.debut()));
            }
            curseur = reservation.fin();
        }
        if (curseur.isBefore(fermeture)) {
            libres.add(new Creneau(curseur, fermeture));
        }
        return List.copyOf(libres);
    }

    public double tauxOccupation() {
        var total = new Creneau(ouverture, fermeture).duree();
        var libre = creneauxLibres().stream()
            .map(Creneau::duree)
            .reduce(Duration.ZERO, Duration::plus);
        return 1.0 - (double) libre.toMinutes() / total.toMinutes();
    }
}
