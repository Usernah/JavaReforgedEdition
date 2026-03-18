package net.alnv.javareforged.API.render;

import net.minecraft.Util;

public class Animations {

    public enum MathOperation {
        ADD,
        DEDUCT;

        public int apply(int base, float offset) {
            return switch (this) {
                case ADD -> base + Math.round(offset);
                case DEDUCT -> base - Math.round(offset);
            };
        }
    }

    public enum AnimUnit {
        TICKS,
        MILLISECONDS,
        SECONDS,
        MINUTES;

        public int toMillis(int value) {
            return switch (this) {
                case TICKS -> value * 50;
                case MILLISECONDS -> value;
                case SECONDS -> value * 1000;
                case MINUTES -> value * 60000;
            };
        }
    }

    /**
     * Devuelve una coordenada Y animada con un efecto tipo rebote.
     * @param base Posición original Y.
     * @param mode Modo de operación (ADD o DEDUCT).
     * @param jumpValue Valor máximo del rebote.
     * @param duration Duración del rebote.
     * @param unit Unidad de tiempo (ticks, ms, segundos, etc).
     * @return Coordenada Y actual animada.
     */
    public static int JUMP(int base, MathOperation mode, int jumpValue, int duration, AnimUnit unit) {
        long millis = Util.getMillis();
        int totalDuration = unit.toMillis(duration);

        // Cuánto debe durar cada píxel
        int intervalPerPixel = totalDuration / jumpValue;

        // Cuántos píxeles mover en este momento
        int currentPixel = (int)((millis % totalDuration) / (float)intervalPerPixel);

        // Rebote (sube y baja)
        if (currentPixel > jumpValue / 2) {
            currentPixel = jumpValue - currentPixel;
        }

        return mode.apply(base, currentPixel);
    }


}
