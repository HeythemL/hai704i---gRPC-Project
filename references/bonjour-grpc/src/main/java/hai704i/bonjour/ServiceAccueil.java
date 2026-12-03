package hai704i.bonjour;

import hai704i.bonjour.contrat.AccueilGrpc;
import hai704i.bonjour.contrat.SaluerPlusieursFoisRequete;
import hai704i.bonjour.contrat.SaluerReponse;
import hai704i.bonjour.contrat.SaluerRequete;
import io.grpc.Status;
import io.grpc.stub.ServerCallStreamObserver;
import io.grpc.stub.StreamObserver;

/**
 * Le code que l'on ecrit : on herite de la classe ENGENDREE AccueilImplBase et
 * on redefinit une methode par RPC du contrat.
 *
 * Regle de chaque methode : un seul evenement terminal, onCompleted() OU
 * onError(), jamais les deux, jamais deux fois.
 */
public class ServiceAccueil extends AccueilGrpc.AccueilImplBase {

    @Override
    public void saluer(SaluerRequete requete, StreamObserver<SaluerReponse> reponse) {
        String prenom = requete.getPrenom().strip();
        if (prenom.isEmpty()) {
            reponse.onError(Status.INVALID_ARGUMENT
                    .withDescription("le prénom est obligatoire")
                    .asRuntimeException());
            return; // rien apres onError
        }
        reponse.onNext(SaluerReponse.newBuilder()
                .setMessage("Bonjour, " + prenom + " !")
                .setRang(1)
                .build());
        reponse.onCompleted();
    }

    @Override
    public void saluerPlusieursFois(SaluerPlusieursFoisRequete requete,
                                    StreamObserver<SaluerReponse> reponse) {
        String prenom = requete.getPrenom().strip();
        int nombre = requete.getNombre();
        int intervalle = requete.getIntervalleMs();
        if (prenom.isEmpty() || nombre < 1 || nombre > 10 || intervalle < 0 || intervalle > 2000) {
            reponse.onError(Status.INVALID_ARGUMENT
                    .withDescription("prénom obligatoire, nombre de 1 à 10, intervalle de 0 à 2000 ms")
                    .asRuntimeException());
            return;
        }
        // Le client peut abandonner (deadline, annulation) : on le verifie avant
        // chaque envoi, le serveur n'est pas interrompu automatiquement.
        ServerCallStreamObserver<SaluerReponse> flux = (ServerCallStreamObserver<SaluerReponse>) reponse;
        for (int rang = 1; rang <= nombre; rang++) {
            if (flux.isCancelled()) {
                System.out.println("[serveur] flux abandonné par le client après " + (rang - 1) + " message(s)");
                return;
            }
            flux.onNext(SaluerReponse.newBuilder()
                    .setMessage("Bonjour n° " + rang + ", " + prenom + " !")
                    .setRang(rang)
                    .build());
            if (rang < nombre) {
                pause(intervalle);
            }
        }
        flux.onCompleted();
    }

    private static void pause(int ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
