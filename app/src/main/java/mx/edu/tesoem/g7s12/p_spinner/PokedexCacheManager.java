package mx.edu.tesoem.g7s12.p_spinner;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * MEJORA 3: Caché local en getCacheDir() con expiración (TTL) de 24 horas.
 * Permite el funcionamiento Offline-First y evita descargar los 1025 Pokémon
 * cada vez que se inicia o gira la aplicación.
 */
public class PokedexCacheManager {

    private static final String ARCHIVO_LISTA = "pokedex_cache.json";
    private static final long TTL_MS = 24L * 60 * 60 * 1000; // 24 horas

    private final File archivoLista;

    public static class ResultadoCache {
        public final List<Pokemon> lista;
        public final long timestamp;
        public final boolean expirada;

        public ResultadoCache(List<Pokemon> lista, long timestamp, boolean expirada) {
            this.lista = lista;
            this.timestamp = timestamp;
            this.expirada = expirada;
        }

        public String getFechaFormateada() {
            SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault());
            return sdf.format(new Date(timestamp));
        }
    }

    public PokedexCacheManager(Context context) {
        this.archivoLista = new File(context.getCacheDir(), ARCHIVO_LISTA);
    }

    /** Guarda la lista descargada de WikiDex junto con la marca de tiempo actual. */
    public void guardarLista(List<Pokemon> lista) {
        try {
            JSONObject raiz = new JSONObject();
            raiz.put("timestamp", System.currentTimeMillis());

            JSONArray arreglo = new JSONArray();
            for (Pokemon p : lista) {
                JSONObject item = new JSONObject();
                item.put("numero", p.getNumero());
                item.put("nombre", p.getNombre());
                JSONArray tipos = new JSONArray();
                for (String t : p.getTipos()) {
                    tipos.put(t);
                }
                item.put("tipos", tipos);
                arreglo.put(item);
            }
            raiz.put("pokemon", arreglo);

            try (FileOutputStream fos = new FileOutputStream(archivoLista)) {
                fos.write(raiz.toString().getBytes(StandardCharsets.UTF_8));
            }
        } catch (Exception ignored) {
        }
    }

    /** Lee la caché si existe. Devuelve null si no hay archivo guardado. */
    public ResultadoCache leerLista() {
        if (!archivoLista.exists()) {
            return null;
        }
        try (FileInputStream fis = new FileInputStream(archivoLista)) {
            byte[] datos = new byte[(int) archivoLista.length()];
            int leidos = fis.read(datos);
            if (leidos <= 0) return null;

            JSONObject raiz = new JSONObject(new String(datos, StandardCharsets.UTF_8));
            long timestamp = raiz.getLong("timestamp");
            boolean expirada = (System.currentTimeMillis() - timestamp) > TTL_MS;

            JSONArray arreglo = raiz.getJSONArray("pokemon");
            List<Pokemon> lista = new ArrayList<>(arreglo.length());
            for (int i = 0; i < arreglo.length(); i++) {
                JSONObject item = arreglo.getJSONObject(i);
                int numero = item.getInt("numero");
                String nombre = item.getString("nombre");
                JSONArray tiposJson = item.getJSONArray("tipos");
                List<String> tipos = new ArrayList<>(tiposJson.length());
                for (int j = 0; j < tiposJson.length(); j++) {
                    tipos.add(tiposJson.getString(j));
                }
                lista.add(new Pokemon(numero, nombre, tipos));
            }
            return lista.isEmpty() ? null : new ResultadoCache(lista, timestamp, expirada);
        } catch (Exception e) {
            return null;
        }
    }
}