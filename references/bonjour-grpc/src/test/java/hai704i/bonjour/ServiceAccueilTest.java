package hai704i.bonjour;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import hai704i.bonjour.contrat.AccueilGrpc;
import hai704i.bonjour.contrat.SaluerPlusieursFoisRequete;
import hai704i.bonjour.contrat.SaluerReponse;
import hai704i.bonjour.contrat.SaluerRequete;
import io.grpc.ManagedChannel;
import io.grpc.Server;
import io.grpc.Status;
import io.grpc.StatusRuntimeException;
import io.grpc.inprocess.InProcessChannelBuilder;
import io.grpc.inprocess.InProcessServerBuilder;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Tests sans reseau : serveur et client dans la meme JVM, relies par un canal
 * « en memoire ». Le code du service est exactement celui du serveur reel.
 */
class ServiceAccueilTest {

    private Server serveur;
    private ManagedChannel canal;
    private AccueilGrpc.AccueilBlockingStub stub;

    @BeforeEach
    void demarrer() throws Exception {
        String nom = InProcessServerBuilder.generateName();
        serveur = InProcessServerBuilder.forName(nom).directExecutor()
                .addService(new ServiceAccueil()).build().start();
        canal = InProcessChannelBuilder.forName(nom).directExecutor().build();
        stub = AccueilGrpc.newBlockingStub(canal);
    }

    @AfterEach
    void arreter() throws Exception {
        canal.shutdownNow().awaitTermination(1, TimeUnit.SECONDS);
        serveur.shutdownNow().awaitTermination(1, TimeUnit.SECONDS);
    }

    @Test
    void saluerRendUnSeulMessage() {
        SaluerReponse r = stub.saluer(SaluerRequete.newBuilder().setPrenom("Ada").build());
        assertEquals("Bonjour, Ada !", r.getMessage());
        assertEquals(1, r.getRang());
    }

    @Test
    void prenomVideEstUnArgumentInvalide() {
        StatusRuntimeException e = assertThrows(StatusRuntimeException.class,
                () -> stub.saluer(SaluerRequete.getDefaultInstance()));
        assertEquals(Status.Code.INVALID_ARGUMENT, e.getStatus().getCode());
    }

    @Test
    void leFluxRendLeNombreDemandeDansLOrdre() {
        Iterator<SaluerReponse> flux = stub.saluerPlusieursFois(SaluerPlusieursFoisRequete.newBuilder()
                .setPrenom("Ada").setNombre(4).setIntervalleMs(0).build());
        List<Integer> rangs = new ArrayList<>();
        flux.forEachRemaining(r -> rangs.add(r.getRang()));
        assertEquals(List.of(1, 2, 3, 4), rangs);
    }

    @Test
    void unNombreHorsBornesEstRefuseAvantToutEnvoi() {
        Iterator<SaluerReponse> flux = stub.saluerPlusieursFois(SaluerPlusieursFoisRequete.newBuilder()
                .setPrenom("Ada").setNombre(11).build());
        StatusRuntimeException e = assertThrows(StatusRuntimeException.class, flux::hasNext);
        assertEquals(Status.Code.INVALID_ARGUMENT, e.getStatus().getCode());
    }
}
