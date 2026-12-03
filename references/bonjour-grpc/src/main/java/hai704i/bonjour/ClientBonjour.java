package hai704i.bonjour;

import hai704i.bonjour.contrat.AccueilGrpc;
import hai704i.bonjour.contrat.SaluerPlusieursFoisRequete;
import hai704i.bonjour.contrat.SaluerReponse;
import hai704i.bonjour.contrat.SaluerRequete;
import io.grpc.Grpc;
import io.grpc.InsecureChannelCredentials;
import io.grpc.ManagedChannel;
import io.grpc.StatusRuntimeException;
import java.util.Iterator;
import java.util.concurrent.TimeUnit;

/**
 * Le processus client. Usage : ClientBonjour [prenom] [nombre] [cible]
 *   prenom : « Ada » par defaut ; nombre : 3 par defaut ;
 *   cible  : « localhost:50051 » par defaut -- un hote et un port, pas une URL.
 */
public class ClientBonjour {

    public static void main(String[] args) throws InterruptedException {
        String prenom = args.length > 0 ? args[0] : "Ada";
        int nombre = args.length > 1 ? Integer.parseInt(args[1]) : 3;
        String cible = args.length > 2 ? args[2] : "localhost:50051";

        // Un canal par serveur, cree une fois, reutilise pour tous les appels.
        ManagedChannel canal = Grpc.newChannelBuilder(cible, InsecureChannelCredentials.create()).build();
        try {
            // Le stub engendre : l'appel ressemble a un appel de methode local.
            AccueilGrpc.AccueilBlockingStub stub = AccueilGrpc.newBlockingStub(canal);

            // 1. Appel unaire, avec une deadline.
            SaluerReponse reponse = stub.withDeadlineAfter(2, TimeUnit.SECONDS)
                    .saluer(SaluerRequete.newBuilder().setPrenom(prenom).build());
            System.out.println("unaire : " + reponse.getMessage());

            // 2. Flux serveur : les reponses arrivent une par une.
            Iterator<SaluerReponse> flux = stub.withDeadlineAfter(10, TimeUnit.SECONDS)
                    .saluerPlusieursFois(SaluerPlusieursFoisRequete.newBuilder()
                            .setPrenom(prenom).setNombre(nombre).setIntervalleMs(500).build());
            while (flux.hasNext()) {
                SaluerReponse r = flux.next();
                System.out.println("flux " + r.getRang() + "/" + nombre + " : " + r.getMessage());
            }
        } catch (StatusRuntimeException e) {
            // Un refus ou une panne : le statut dit lequel.
            System.out.println("échec : " + e.getStatus().getCode()
                    + (e.getStatus().getDescription() == null ? "" : " -- " + e.getStatus().getDescription()));
        } finally {
            canal.shutdown().awaitTermination(5, TimeUnit.SECONDS);
        }
    }
}
