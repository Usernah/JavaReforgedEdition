package net.alnv.javareforged.API.utilss;

/**
 * Una clase utilitaria para gestionar contadores de tiempo basados en Tiempo Real (System Time).
 * No depende de los ticks del juego, por lo que es inmune al lag del servidor/cliente.
 */
public class Counter {

    public enum CountType {
        INCREMENT, // Cuenta hacia arriba (0 -> Objetivo)
        DECREMENT  // Cuenta hacia abajo (Objetivo -> 0)
    }

    public enum TimeUnit {
        MILLISECONDS(1),
        TICKS(50),      // 1 Tick = 50ms (Estándar de Minecraft)
        SECONDS(1000),
        MINUTES(60000);

        public final long toMillis;

        TimeUnit(long toMillis) {
            this.toMillis = toMillis;
        }
    }

    private long durationMillis;
    private long startTimeMillis;
    private long pauseStartMillis;
    private long totalPausedMillis;
    
    private CountType type;
    private boolean running;
    private boolean finished;
    private boolean loop;

    /**
     * @param time Cantidad de tiempo.
     * @param unit Unidad de tiempo.
     * @param type Tipo de conteo.
     */
    public Counter(long time, TimeUnit unit, CountType type) {
        this.durationMillis = time * unit.toMillis;
        this.type = type;
        this.running = false;
        this.finished = false;
        this.loop = false;
    }

    /**
     * Inicia el contador.
     */
    public void start() {
        this.startTimeMillis = System.currentTimeMillis();
        this.totalPausedMillis = 0;
        this.running = true;
        this.finished = false;
    }

    /**
     * Pausa el contador.
     */
    public void pause() {
        if (running) {
            this.pauseStartMillis = System.currentTimeMillis();
            this.running = false;
        }
    }

    /**
     * Reanuda el contador.
     */
    public void resume() {
        if (!running && !finished) {
            this.totalPausedMillis += (System.currentTimeMillis() - pauseStartMillis);
            this.running = true;
        }
    }

    /**
     * Detiene y reinicia el contador.
     */
    public void stop() {
        this.running = false;
        this.finished = false;
        this.totalPausedMillis = 0;
    }

    public void restart() {
        stop();
        start();
    }

    /**
     * Método opcional para actualizar el estado de 'finished' y manejar bucles.
     * Puede llamarse en el update() del juego si se necesita detectar el final exacto.
     */
    public void update() {
        if (!running && !finished) return;

        if (getElapsedMillis() >= durationMillis) {
            if (loop) {
                start(); // Reiniciar si es bucle
            } else {
                finished = true;
                running = false;
            }
        }
    }

    // --- Getters ---

    private long getElapsedMillis() {
        if (!running && !finished && pauseStartMillis == 0) return 0; // No ha empezado
        
        long now = running ? System.currentTimeMillis() : pauseStartMillis;
        long elapsed = now - startTimeMillis - totalPausedMillis;
        return Math.min(elapsed, durationMillis); // No pasar del máximo
    }

    /**
     * Obtiene el tiempo actual del contador en la unidad especificada.
     * Si es INCREMENT: va de 0 a Tiempo.
     * Si es DECREMENT: va de Tiempo a 0.
     */
    public long getTime(TimeUnit unit) {
        long elapsed = getElapsedMillis();
        
        if (type == CountType.DECREMENT) {
            return (durationMillis - elapsed) / unit.toMillis;
        } else {
            return elapsed / unit.toMillis;
        }
    }

    /**
     * Obtiene el tiempo restante exacto en la unidad especificada.
     */
    public long getRemainingTime(TimeUnit unit) {
        long remaining = durationMillis - getElapsedMillis();
        return Math.max(0, remaining / unit.toMillis);
    }

    /**
     * Obtiene el progreso como un valor entre 0.0 y 1.0.
     */
    public float getProgress() {
        if (durationMillis == 0) return 1.0f;
        float progress = (float) getElapsedMillis() / durationMillis;
        
        if (type == CountType.DECREMENT) {
            return 1.0f - progress;
        } else {
            return progress;
        }
    }

    public boolean isFinished() {
        // Actualizamos el estado por si acaso no se ha llamado a update()
        if (!finished && running && getElapsedMillis() >= durationMillis) {
            finished = true;
            running = false;
        }
        return finished;
    }

    public boolean isRunning() {
        return running;
    }

    public void setLoop(boolean loop) {
        this.loop = loop;
    }
    
    public void setTime(long time, TimeUnit unit) {
        this.durationMillis = time * unit.toMillis;
        stop();
    }
}