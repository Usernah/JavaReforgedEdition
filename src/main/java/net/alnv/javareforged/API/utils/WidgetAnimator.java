package net.alnv.javareforged.API.utils;

import net.alnv.javareforged.API.components.widgets.JavaBaseWidget;
import net.minecraft.Util;

import java.util.Iterator;
import java.util.Map;
import java.util.WeakHashMap;

public class WidgetAnimator {

    // El "Cerebro" que guarda las animaciones sin memory leaks
    private static final Map<JavaBaseWidget, AnimationState> states = new WeakHashMap<>();

    public enum Easing { LINEAR, EASE_IN, EASE_OUT }

    // --- PUNTO DE ENTRADA ---
    public static Builder widget(JavaBaseWidget widget) {
        return new Builder(widget);
    }

    // --- EL MOTOR CENTRAL (Llamar a esto en MainScreen.render o tick) ---
    public static void updateAll() {
        if (states.isEmpty()) return;

        long now = Util.getMillis();
        Iterator<Map.Entry<JavaBaseWidget, AnimationState>> iterator = states.entrySet().iterator();

        while (iterator.hasNext()) {
            Map.Entry<JavaBaseWidget, AnimationState> entry = iterator.next();
            JavaBaseWidget widget = entry.getKey();
            AnimationState state = entry.getValue();

            // Si el widget ya no existe o la animación terminó, lo limpiamos para ahorrar RAM
            if (widget == null || state.isFinished(now)) {
                if (state.active && widget != null) {
                    state.applyFinalState(widget); // Asegurar que llegue exactamente al destino sin perder 1px
                    state.active = false;
                }
                iterator.remove();
                continue;
            }

            if (state.active) {
                state.tick(widget, now);
            }
        }
    }

    // --- EL BUILDER (El Guion) ---
    public static class Builder {
        private final JavaBaseWidget widget;
        private int duration = 0;
        private Easing easing = Easing.LINEAR;
        private float strength = 2.0f;

        // Usamos objetos Float para la precisión interna
        private Float targetX, targetY, targetW, targetH, targetProgress;

        public Builder(JavaBaseWidget widget) {
            this.widget = widget;
        }

        public Builder time(int ms) { this.duration = ms; return this; }

        public Builder easeIn(float strength) {
            this.easing = Easing.EASE_IN; this.strength = strength; return this;
        }

        public Builder easeOut(float strength) {
            this.easing = Easing.EASE_OUT; this.strength = strength; return this;
        }

        // Usamos los valores BASE para evitar que el widget salga volando si se llama en bucle
        public Builder translateX(float offset) { this.targetX = widget.getBaseX() + offset; return this; }
        public Builder translateY(float offset) { this.targetY = widget.getBaseY() + offset; return this; }
        public Builder width(float w) { this.targetW = w; return this; }
        public Builder height(float h) { this.targetH = h; return this; }

        // Animación virtual comodín
        public Builder progress(float p) { this.targetProgress = p; return this; }

        public Builder expand(float padding) {
            // Usamos los valores BASE para evitar el crecimiento infinito
            this.targetX = widget.getBaseX() - padding;
            this.targetY = widget.getBaseY() - padding;
            this.targetW = widget.getBaseWidth() + (padding * 2.0f);
            this.targetH = widget.getBaseHeight() + (padding * 2.0f);
            return this;
        }

        public void start() {
            if (duration <= 0) {
                // Si el tiempo es 0, teletransportamos los valores inmediatamente (Redondeando a int)
                if (targetX != null) widget.setX(Math.round(targetX));
                if (targetY != null) widget.setY(Math.round(targetY));
                if (targetW != null) widget.setWidth(Math.round(targetW));
                if (targetH != null) widget.setHeight(Math.round(targetH));
                if (targetProgress != null) widget.setAnimProgress(targetProgress);
                return;
            }

            // Buscamos o creamos el estado en el Cerebro
            AnimationState state = states.computeIfAbsent(widget, k -> new AnimationState());
            state.setNewTargets(widget, duration, easing, strength, targetX, targetY, targetW, targetH, targetProgress);
        }
    }

    // --- EL CEREBRO INTERNO (Lógica Matemática) ---
    private static class AnimationState {
        boolean active = false;
        long startTime;
        int duration;
        Easing easing;
        float strength;

        // Variables de inicio y destino en FLOAT
        Float startX, targetX, startY, targetY, startW, targetW, startH, targetH, startProgress, targetProgress;

        void setNewTargets(JavaBaseWidget w, int time, Easing ease, float str,
                           Float tX, Float tY, Float tW, Float tH, Float tP) {

            // LÓGICA DE INTERRUPCIÓN: Tomamos el valor *actual* (get) como inicio para asegurar
            // que si la animación se interrumpe a la mitad, no haya saltos bruscos.
            if (tX != null) { this.startX = (float) w.getX(); this.targetX = tX; }
            if (tY != null) { this.startY = (float) w.getY(); this.targetY = tY; }
            if (tW != null) { this.startW = (float) w.getWidth(); this.targetW = tW; }
            if (tH != null) { this.startH = (float) w.getHeight(); this.targetH = tH; }
            if (tP != null) { this.startProgress = w.getAnimProgress(); this.targetProgress = tP; }

            this.duration = time;
            this.easing = ease;
            this.strength = str;
            this.startTime = Util.getMillis();
            this.active = true;
        }

        boolean isFinished(long now) {
            return now - startTime >= duration;
        }

        void tick(JavaBaseWidget w, long now) {
            // Tiempo normalizado de 0.0 a 1.0
            float t = (float)(now - startTime) / duration;
            if (t > 1.0f) t = 1.0f;

            // Aplicamos la deformación (EASING)
            float animFactor = switch (easing) {
                case LINEAR -> t;
                case EASE_IN -> (float) Math.pow(t, strength);
                case EASE_OUT -> 1.0f - (float) Math.pow(1.0f - t, strength);
            };

            // Interpolamos en float y luego aplicamos el casteo seguro a int con Math.round()
            if (targetX != null) w.setX(Math.round(startX + (targetX - startX) * animFactor));
            if (targetY != null) w.setY(Math.round(startY + (targetY - startY) * animFactor));
            if (targetW != null) w.setWidth(Math.round(startW + (targetW - startW) * animFactor));
            if (targetH != null) w.setHeight(Math.round(startH + (targetH - startH) * animFactor));

            // progress es float nativo, no se redondea
            if (targetProgress != null) w.setAnimProgress(startProgress + (targetProgress - startProgress) * animFactor);
        }

        void applyFinalState(JavaBaseWidget w) {
            if (targetX != null) w.setX(Math.round(targetX));
            if (targetY != null) w.setY(Math.round(targetY));
            if (targetW != null) w.setWidth(Math.round(targetW));
            if (targetH != null) w.setHeight(Math.round(targetH));
            if (targetProgress != null) w.setAnimProgress(targetProgress);
        }
    }
}