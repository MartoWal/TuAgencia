package com.davinci.tuagencia.util;

import android.os.Handler;
import android.os.Looper;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Gestor centralizado de Hilos y Concurrencia para Android (Clase 11).
 * Implementa el patrón Worker Thread / UI Thread mediante ExecutorService
 * para operaciones pesadas de base de datos e I/O, evitando bloqueos (ANR)
 * y garantizando una experiencia de usuario (UX) fluida a 60 FPS.
 */
public class AppExecutors {

    private static final Object LOCK = new Object();
    private static AppExecutors sInstance;
    private final ExecutorService diskIO;
    private final Handler mainThread;

    private AppExecutors(ExecutorService diskIO, Handler mainThread) {
        this.diskIO = diskIO;
        this.mainThread = mainThread;
    }

    public static AppExecutors getInstance() {
        if (sInstance == null) {
            synchronized (LOCK) {
                if (sInstance == null) {
                    sInstance = new AppExecutors(
                            Executors.newFixedThreadPool(3),
                            new Handler(Looper.getMainLooper())
                    );
                }
            }
        }
        return sInstance;
    }

    /**
     * Hilo de fondo para operaciones de persistencia SQLite,
     * lectura/escritura de archivos y geocodificación.
     */
    public ExecutorService diskIO() {
        return diskIO;
    }

    /**
     * Hilo principal (UI Thread) para actualizar vistas y widgets de la interfaz.
     */
    public Handler mainThread() {
        return mainThread;
    }
}
