package mx.edu.tesoem.g7s12.p_spinner;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/**
 * Modelo de un elemento del Spinner: un Pokémon de la Pokédex Nacional.
 *
 * Los datos provienen de la «Lista de Pokémon» de WikiDex: número nacional,
 * nombre en español (que también es el título de su artículo) y tipos.
 * Es inmutable: una vez creado no cambia.
 */
public class Pokemon {

    private final int numero;          // número en la Pokédex Nacional (1, 2, 3...)
    private final String nombre;       // nombre en español = título del artículo
    private final List<String> tipos;  // uno o dos tipos, p. ej. [Planta, Veneno]

    public Pokemon(int numero, String nombre, List<String> tipos) {
        this.numero = numero;
        this.nombre = nombre;
        this.tipos = Collections.unmodifiableList(new ArrayList<>(tipos));
    }

    /** Elemento «Selecciona un Pokémon» que ocupa la posición 0 del Spinner. */
    public static Pokemon marcador(String texto) {
        return new Pokemon(0, texto, Collections.emptyList());
    }

    /** true si es el elemento marcador y no un Pokémon real. */
    public boolean esMarcador() {
        return numero == 0;
    }

    public int getNumero() {
        return numero;
    }

    public String getNombre() {
        return nombre;
    }

    public List<String> getTipos() {
        return tipos;
    }

    /** Número con cuatro dígitos, como lo muestra WikiDex: #0025. */
    public String getNumeroFormateado() {
        return String.format(Locale.ROOT, "#%04d", numero);
    }

    /** Devuelve el número de generación (1 a 10) según el número nacional. */
    public int getGeneracion() {
        if (numero <= 0) return 0;
        if (numero <= 151) return 1;
        if (numero <= 251) return 2;
        if (numero <= 386) return 3;
        if (numero <= 493) return 4;
        if (numero <= 649) return 5;
        if (numero <= 721) return 6;
        if (numero <= 809) return 7;
        if (numero <= 905) return 8;
        if (numero <= 1025) return 9;
        return 10;
    }

    /** Etiqueta legible de generación y región para la ficha. */
    public String getEtiquetaGeneracion() {
        switch (getGeneracion()) {
            case 1: return "Gen I · Kanto";
            case 2: return "Gen II · Johto";
            case 3: return "Gen III · Hoenn";
            case 4: return "Gen IV · Sinnoh";
            case 5: return "Gen V · Teselia";
            case 6: return "Gen VI · Kalos";
            case 7: return "Gen VII · Alola";
            case 8: return "Gen VIII · Galar/Hisui";
            case 9: return "Gen IX · Paldea";
            default: return "Gen X";
        }
    }

    /** ArrayAdapter y la accesibilidad usan toString() como texto del elemento. */
    @Override
    public String toString() {
        return nombre;
    }
}
