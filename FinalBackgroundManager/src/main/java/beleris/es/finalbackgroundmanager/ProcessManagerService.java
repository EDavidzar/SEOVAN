/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
/**
 *
 * @author edavid
 */
package beleris.es.finalbackgroundmanager;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import org.openide.util.RequestProcessor;

public final class ProcessManagerService {

    private static final ProcessManagerService Instance = new ProcessManagerService();
     private Object SharedData; // Puedes usar Object para no depender de tipos de otros módulos

    // Capacidad 1 = Cola estricta. Ningún worker empieza hasta que el anterior acabe.
    private final RequestProcessor colaUnica = new RequestProcessor("GestorGlobalWorkers", 1);
    private final List<ProgressProcessListener> listeners = new CopyOnWriteArrayList<>();

    private ProcessManagerService() {
    }

    public static ProcessManagerService getDefault() {
        return Instance;
    }

    public void addProgressListener(ProgressProcessListener listener) {
        listeners.add(listener);
    }

    public void removeProgressListener(ProgressProcessListener listener) {
        listeners.remove(listener);
    }

    /**
     * Encola cualquier SwingWorker existente para ejecutarse consecutivamente.
     *
     * @param TaskName Título descriptivo (ej. "Importando XML")
     * @param maximun Valor máximo de la barra (ej. 100 o total de archivos)
     * @param worker Tu instancia de SwingWorker ya creada
     */
    public void enqueue(final String TaskName, final int maximun, final SwingWorker<?, ?> worker) {
        colaUnica.post(() -> {
            final CountDownLatch latch = new CountDownLatch(1);

            // 1. Avisar a la barra de progreso que arranca esta tarea
            SwingUtilities.invokeLater(() -> {
                for (ProgressProcessListener l : listeners) {
                    l.onStartupTask(TaskName, maximun);
                }
            });

            // 2. Escuchar el progreso nativo del SwingWorker (setProgress) y su finalización
            worker.addPropertyChangeListener(evt -> {
                if ("progress".equals(evt.getPropertyName())) {
                    int progreso = (Integer) evt.getNewValue();
                    SwingUtilities.invokeLater(() -> {
                        for (ProgressProcessListener l : listeners) {
                            l.onProgress(progreso, String.format("%s (%04d / %04d)", TaskName, progreso, maximun));
                        }
                    });
                } else if ("state".equals(evt.getPropertyName())
                        && SwingWorker.StateValue.DONE.equals(evt.getNewValue())) {
                    latch.countDown(); // Libera la cola para el siguiente worker
                }
            });

            // 3. Ejecutar el SwingWorker
            worker.execute();

            try {
                // Esperar en segundo plano a que este worker termine antes de pasar al siguiente
                latch.await();

                // Comprobar si lanzó alguna excepción interna
                worker.get();

                SwingUtilities.invokeLater(() -> {
                    for (ProgressProcessListener l : listeners) {
                        l.onEndTask(TaskName + " completado.");
                    }
                });

            } catch (InterruptedException | ExecutionException ex) {
                SwingUtilities.invokeLater(() -> {
                    for (ProgressProcessListener l : listeners) {
                        l.onErrorTask(ex.getCause() != null ? ex.getCause() : ex);
                    }
                });
            }
        });
    }
   

    public void setSharedData(Object datos) {
        this.SharedData = datos;
    }

    public <T> T getSharedData(Class<T> tipo) {
        return tipo.cast(this.SharedData);
    }
}
