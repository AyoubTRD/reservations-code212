package ma.uca.code212;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpResponse;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ApplicationTest {
    private static final HttpClient CLIENT = HttpClient.newHttpClient();
    private static String adresse;

    /** Le port 0 laisse le système choisir un port libre ; l'application affiche l'adresse retenue. */
    @BeforeAll
    static void demarrerServeur() throws Exception {
        var sortieInitiale = System.out;
        var sortie = new ByteArrayOutputStream();
        System.setOut(new PrintStream(sortie, true, StandardCharsets.UTF_8));
        try {
            Application.main(new String[] {"0"});
        } finally {
            System.setOut(sortieInitiale);
        }
        var message = sortie.toString(StandardCharsets.UTF_8);
        adresse = message.substring(message.indexOf("http://")).trim();
    }

    @Test
    void healthRepondOk() throws Exception {
        var reponse = envoyer("GET", "/health");
        assertEquals(200, reponse.statusCode());
        assertEquals("ok\n", reponse.body());
    }

    @Test
    void materielsRenvoieLeCatalogueTrie() throws Exception {
        assertEquals("3D-01 Imprimante 3D\nCAM-01 Caméra\nVR-01 Casque VR\n",
            envoyer("GET", "/materiels").body());
    }

    @Test
    void reservationsContientLaReservationDeDemonstration() throws Exception {
        assertTrue(envoyer("GET", "/reservations").body().contains("materiel=CAM-01"));
    }

    @Test
    void sousRouteInconnueRenvoie404() throws Exception {
        assertEquals(404, envoyer("GET", "/health/inconnu").statusCode());
    }

    @Test
    void methodeNonAutoriseeRenvoie405() throws Exception {
        var reponse = envoyer("POST", "/health");
        assertEquals(405, reponse.statusCode());
        assertEquals("GET", reponse.headers().firstValue("Allow").orElseThrow());
    }

    private static HttpResponse<String> envoyer(String methode, String route) throws Exception {
        var requete = HttpRequest.newBuilder(URI.create(adresse + route))
            .method(methode, BodyPublishers.noBody()).build();
        return CLIENT.send(requete, BodyHandlers.ofString(StandardCharsets.UTF_8));
    }
}
