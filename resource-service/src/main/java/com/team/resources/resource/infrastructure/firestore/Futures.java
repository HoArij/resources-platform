package com.team.resources.resource.infrastructure.firestore;

import com.google.api.core.ApiFuture;
import java.util.concurrent.ExecutionException;

final class Futures {
    private Futures() {}

    static <T> T await(ApiFuture<T> future) {
        try {
            return future.get();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Appel Firestore interrompu", e);
        } catch (ExecutionException e) {
            throw new IllegalStateException("Erreur Firestore", e.getCause());
        }
    }
}
