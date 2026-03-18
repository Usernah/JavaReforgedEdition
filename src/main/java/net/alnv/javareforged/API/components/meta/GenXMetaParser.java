package net.alnv.javareforged.API.components.meta;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.Reader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Un parser simple y sin dependencias para leer archivos .genxmeta.
 * Está diseñado para ser flexible y convertir el formato de texto a un mapa estructurado.
 */
public class GenXMetaParser {

    /**
     * Parsea el contenido de un Reader a un objeto GenXMeta.
     * @param reader El Reader del archivo .genxmeta.
     * @return Un objeto GenXMeta completamente rellenado.
     * @throws IOException Si ocurre un error al leer el archivo.
     */
    public static GenXMeta parse(Reader reader) throws IOException {
        // Este mapa contendrá todos los datos que leamos del archivo.
        // Usamos Map<String, Object> porque los valores pueden ser Strings, Integers o Listas.
        Map<String, Object> parsedMap = new HashMap<>();

        BufferedReader bufferedReader = new BufferedReader(reader);
        String line;

        while ((line = bufferedReader.readLine()) != null) {
            // Dividimos la línea en clave y valor en el primer ":" que encontremos.
            int separatorIndex = line.indexOf(':');
            if (separatorIndex == -1) {
                continue; // Si la línea no tiene ':', la ignoramos.
            }

            String key = line.substring(0, separatorIndex).trim();
            String valueStr = line.substring(separatorIndex + 1).trim();

            // Si la clave o el valor están vacíos, no tiene sentido procesarlos.
            if (key.isEmpty() || valueStr.isEmpty()) {
                continue;
            }

            // Ahora, procesamos el valor para ver de qué tipo es.
            Object parsedValue = parseValue(valueStr);
            parsedMap.put(key, parsedValue);
        }

        // Una vez que tenemos el mapa completo, se lo pasamos a GenXMeta.fromMap.
        // Esto separa la responsabilidad: el parser solo lee, GenXMeta interpreta.
        return GenXMeta.fromMap(parsedMap);
    }

    /**
     * Un método de ayuda para convertir un String en el tipo de objeto correcto.
     * @param valueStr El valor en formato de texto.
     * @return El valor convertido a List<Integer>, Integer, o String.
     */
    private static Object parseValue(String valueStr) {
        // 1. ¿Es un array? (Ej: "[5, 5]" o "[2, 2, 2, 2]")
        if (valueStr.startsWith("[") && valueStr.endsWith("]")) {
            List<Integer> intList = new ArrayList<>();
            // Quitamos los corchetes y separamos por comas.
            String[] items = valueStr.substring(1, valueStr.length() - 1).split(",");
            for (String item : items) {
                try {
                    // Añadimos cada número a la lista.
                    intList.add(Integer.parseInt(item.trim()));
                } catch (NumberFormatException e) {
                    // Si algo no es un número, lo ignoramos.
                }
            }
            return intList;
        }

        // 2. Si no es un array, ¿es un número entero?
        try {
            return Integer.parseInt(valueStr);
        } catch (NumberFormatException e) {
            // 3. Si no es ninguna de las anteriores, es un String.
            // Quitamos las comas que puedan quedar al final.
            if (valueStr.endsWith(",")) {
                return valueStr.substring(0, valueStr.length() - 1);
            }
            return valueStr;
        }
    }
}