package hai704i.bonjour;

import io.grpc.Grpc;
import io.grpc.InsecureServerCredentials;
import io.grpc.Server;
import io.grpc.protobuf.services.ProtoReflectionServiceV1;
import java.io.IOException;
import java.util.concurrent.TimeUnit;

/**
 * Le processus serveur. Usage : ServeurBonjour [port]   (50051 par defaut)
 */
public class ServeurBonjour {

    public static void main(String[] args) throws IOException, InterruptedException {
        int port = args.length > 0 ? Integer.parseInt(args[0]) : 50051;

        Server serveur = Grpc.newServerBuilderForPort(port, InsecureServerCredentials.create())
                .addService(new ServiceAccueil())               // notre code
                .addService(ProtoReflectionServiceV1.newInstance()) // la reflexion, pour Postman
                .build()
                .start();
        System.out.println("[serveur] à l'écoute sur le port " + port + " (texte clair, sans TLS)");

        // Ctrl+C : on refuse les nouveaux appels et on laisse 5 s aux appels en cours.
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            System.out.println("[serveur] arrêt demandé");
            try {
                serveur.shutdown().awaitTermination(5, TimeUnit.SECONDS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            serveur.shutdownNow();
        }));

        serveur.awaitTermination();
    }
}
