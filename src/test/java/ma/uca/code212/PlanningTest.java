package ma.uca.code212;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import ma.uca.code212.Planning.Creneau;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PlanningTest {
    private static final LocalDateTime OUVERTURE = LocalDateTime.of(2026, 12, 15, 8, 0);
    private static final LocalDateTime FERMETURE = OUVERTURE.plusHours(10);

    @Test
    void sansReservationToutLeCreneauEstLibre() {
        var planning = planning();
        assertEquals(List.of(new Creneau(OUVERTURE, FERMETURE)), planning.creneauxLibres());
        assertEquals(0.0, planning.tauxOccupation(), 1e-9);
    }

    @Test
    void lesCreneauxLibresEntourentLesReservationsMemeDesordonnees() {
        var planning = planning(reservation(5, 6), reservation(1, 3));
        assertEquals(List.of(
            new Creneau(OUVERTURE, OUVERTURE.plusHours(1)),
            new Creneau(OUVERTURE.plusHours(3), OUVERTURE.plusHours(5)),
            new Creneau(OUVERTURE.plusHours(6), FERMETURE)), planning.creneauxLibres());
        assertEquals(0.3, planning.tauxOccupation(), 1e-9);
    }

    @Test
    void uneReservationSurTouteLaPlageNeLaisseAucunCreneau() {
        var planning = planning(reservation(0, 10));
        assertTrue(planning.creneauxLibres().isEmpty());
        assertEquals(1.0, planning.tauxOccupation(), 1e-9);
    }

    @Test
    void lesReservationsHorsPlageSontIgnorees() {
        var planning = planning(reservation(-2, 0), reservation(10, 12));
        assertEquals(List.of(new Creneau(OUVERTURE, FERMETURE)), planning.creneauxLibres());
    }

    @Test
    void uneReservationQuiDebordeEstLimiteeALaPlage() {
        var planning = planning(reservation(-1, 2), reservation(9, 12));
        assertEquals(List.of(new Creneau(OUVERTURE.plusHours(2), OUVERTURE.plusHours(9))),
            planning.creneauxLibres());
        assertEquals(0.3, planning.tauxOccupation(), 1e-9);
    }

    @Test
    void laDureeDUnCreneauEstCalculee() {
        assertEquals(Duration.ofHours(10), new Creneau(OUVERTURE, FERMETURE).duree());
    }

    @Test
    void uneFermetureAvantLOuvertureEstRefusee() {
        List<Reservation> aucune = List.of();
        assertThrows(IllegalArgumentException.class, () -> new Planning(FERMETURE, OUVERTURE, aucune));
    }

    private static Planning planning(Reservation... reservations) {
        return new Planning(OUVERTURE, FERMETURE, List.of(reservations));
    }

    private static Reservation reservation(int heureDebut, int heureFin) {
        return new Reservation(1, "CAM-01", "Equipe A",
            OUVERTURE.plusHours(heureDebut), OUVERTURE.plusHours(heureFin));
    }
}
