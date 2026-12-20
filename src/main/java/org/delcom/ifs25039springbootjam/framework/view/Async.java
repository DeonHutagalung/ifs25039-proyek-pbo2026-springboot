package org.delcom.ifs25039springbootjam.framework.view;

import com.vaadin.flow.component.HasEnabled;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.progressbar.ProgressBar;
import org.delcom.ifs25039springbootjam.domain.exception.DomainException;

import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;

/**
 * Menjalankan pekerjaan async (AI, simpan file, DB) di luar UI thread agar ProgressBar tampil,
 * lalu mengembalikan hasilnya lewat ui.access (membutuhkan @Push pada App).
 */
final class Async {

    private static final ExecutorService EXECUTOR = Executors.newVirtualThreadPerTaskExecutor();

    private record Outcome<T>(T value, String error) {
    }

    private Async() {
    }

    static <T> void run(ProgressBar bar, Callable<T> work, Consumer<T> onSuccess, Consumer<String> onError,
                        HasEnabled... locks) {
        UI ui = UI.getCurrent();
        if (bar != null) {
            bar.setVisible(true);
        }
        for (HasEnabled lock : locks) {
            lock.setEnabled(false);
        }
        CompletableFuture
                .supplyAsync(() -> execute(work), EXECUTOR)
                .thenAccept(outcome -> ui.access(() -> {
                    if (bar != null) {
                        bar.setVisible(false);
                    }
                    for (HasEnabled lock : locks) {
                        lock.setEnabled(true);
                    }
                    if (outcome.error() != null) {
                        onError.accept(outcome.error());
                    } else {
                        onSuccess.accept(outcome.value());
                    }
                }));
    }

    private static <T> Outcome<T> execute(Callable<T> work) {
        try {
            return new Outcome<>(work.call(), null);
        } catch (DomainException e) {
            return new Outcome<>(null, e.getMessage());
        } catch (Exception e) {
            return new Outcome<>(null, "Terjadi kesalahan: " + e.getMessage());
        }
    }
}
