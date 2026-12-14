package mx.edu.tesoem.g7s12.p_spinner;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.net.ConnectivityManager;
import android.net.NetworkCapabilities;
import android.net.Uri;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.PopupWindow;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.content.res.AppCompatResources;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.color.MaterialColors;
import com.google.android.material.progressindicator.LinearProgressIndicator;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class MainActivity extends AppCompatActivity
        implements AdapterView.OnItemSelectedListener {

    private static final String TAG = "Pokedex";

    // Vistas de activity_main.xml
    private View raiz;
    private MaterialToolbar barraSuperior;
    private TextInputLayout campoBusqueda;
    private TextInputEditText textoBusqueda;
    private Button botonBuscar;
    private Spinner spinnerGeneracion;
    private Spinner spinnerTipo;
    private Spinner spinnerPokemon;
    private Button botonVerFicha;
    private LinearProgressIndicator indicadorCarga;
    private TextView textoEstado;
    private Button botonReintentar;

    // Datos, caché y adaptador
    private final List<Pokemon> pokedexCompleta = new ArrayList<>();
    private final List<Pokemon> pokedex = new ArrayList<>();
    private PokemonSpinnerAdapter adaptador;
    private WikiDexCliente wikidex;
    private PokedexCacheManager cacheManager;
    private int generacionSeleccionada = 0; // 0 = Todas
    private String tipoSeleccionado = "Todos";

    // Ficha flotante abierta
    private PopupWindow fichaFlotante;
    private int solicitudActual = 0;

    // ------------------------------------------------------------------ Ciclo de vida
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.enableEdgeToEdge(getWindow());
        setContentView(R.layout.activity_main);

        wikidex = new WikiDexCliente();
        cacheManager = new PokedexCacheManager(this);
        enlazarVistas();

        int separacionLista =
                getResources().getDimensionPixelSize(R.dimen.separacion_lista_spinner);
        ViewCompat.setOnApplyWindowInsetsListener(raiz, (v, insets) -> {
            int tipos = WindowInsetsCompat.Type.systemBars()
                    | WindowInsetsCompat.Type.ime();
            Insets barras = insets.getInsets(tipos);
            v.setPadding(barras.left, barras.top, barras.right, barras.bottom);

            int barraNavegacion =
                    insets.getInsets(WindowInsetsCompat.Type.navigationBars()).bottom;
            spinnerPokemon.setDropDownVerticalOffset(separacionLista + barraNavegacion);
            return insets;
        });

        configurarBarraSuperior();
        configurarBuscador();
        configurarSpinnerGeneracion();
        configurarSpinnerTipo();
        configurarSpinner();
        configurarCarga();
        cargarPokedex(false); // false = usar caché si está disponible
    }

    @Override
    protected void onDestroy() {
        cerrarFicha();
        wikidex.cerrar();
        super.onDestroy();
    }

    private void enlazarVistas() {
        raiz = findViewById(R.id.main);
        barraSuperior = findViewById(R.id.barraSuperior);
        campoBusqueda = findViewById(R.id.campoBusqueda);
        textoBusqueda = findViewById(R.id.textoBusqueda);
        botonBuscar = findViewById(R.id.botonBuscar);
        spinnerGeneracion = findViewById(R.id.spinnerGeneracion);
        spinnerTipo = findViewById(R.id.spinnerTipo);
        spinnerPokemon = findViewById(R.id.spinnerPokemon);
        botonVerFicha = findViewById(R.id.botonVerFicha);
        indicadorCarga = findViewById(R.id.indicadorCarga);
        textoEstado = findViewById(R.id.textoEstado);
        botonReintentar = findViewById(R.id.botonReintentar);
    }

    // ------------------------------------------------------------------ Barra superior
    private void configurarBarraSuperior() {
        barraSuperior.setOnMenuItemClickListener(item -> {
            if (item.getItemId() == R.id.accion_recargar) {
                cargarPokedex(true); // true = forzar descarga desde WikiDex
                return true;
            }
            return false;
        });
    }

    // ------------------------------------------------------------------ Buscador
    private void configurarBuscador() {
        botonBuscar.setOnClickListener(v -> buscarPokemon());

        textoBusqueda.setOnEditorActionListener((v, accion, evento) -> {
            if (accion == EditorInfo.IME_ACTION_SEARCH) {
                buscarPokemon();
                return true;
            }
            return false;
        });

        textoBusqueda.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int i, int c, int d) {
            }

            @Override
            public void onTextChanged(CharSequence s, int i, int a, int c) {
                campoBusqueda.setError(null);
                campoBusqueda.setHelperText(getString(R.string.ayuda_busqueda));
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });
    }

    private void buscarPokemon() {
        Editable editable = textoBusqueda.getText();
        String escrito = editable != null ? editable.toString().trim() : "";
        String consulta = normalizar(escrito);
        if (consulta.isEmpty()) {
            campoBusqueda.setError(getString(R.string.error_busqueda_vacia));
            return;
        }

        List<Integer> coincidencias = new ArrayList<>();
        for (int i = 1; i < pokedex.size(); i++) {
            if (coincide(pokedex.get(i), consulta)) {
                coincidencias.add(i);
            }
        }
        if (coincidencias.isEmpty()) {
            campoBusqueda.setError(
                    getString(R.string.error_sin_coincidencias, escrito));
            return;
        }

        int actual = spinnerPokemon.getSelectedItemPosition();
        int indice = 0;
        for (int k = 0; k < coincidencias.size(); k++) {
            if (coincidencias.get(k) > actual) {
                indice = k;
                break;
            }
        }

        campoBusqueda.setError(null);
        campoBusqueda.setHelperText(getString(R.string.ayuda_coincidencia,
                indice + 1, coincidencias.size()));
        ocultarTeclado();
        seleccionarYMostrar(coincidencias.get(indice));
    }

    private static boolean coincide(Pokemon pokemon, String consulta) {
        if (consulta.matches("\\d+")) {
            String sinCeros = consulta.replaceFirst("^0+(?!$)", "");
            return String.valueOf(pokemon.getNumero()).equals(sinCeros);
        }
        return normalizar(pokemon.getNombre()).contains(consulta);
    }

    // ------------------------------------------------------------------ Spinners y Filtros
    private void configurarSpinnerGeneracion() {
        String[] generaciones = {
                "Todas las generaciones",
                "Generación I (Kanto · #0001–#0151)",
                "Generación II (Johto · #0152–#0251)",
                "Generación III (Hoenn · #0252–#0386)",
                "Generación IV (Sinnoh · #0387–#0493)",
                "Generación V (Teselia · #0494–#0649)",
                "Generación VI (Kalos · #0650–#0721)",
                "Generación VII (Alola · #0722–#0809)",
                "Generación VIII (Galar · #0810–#0905)",
                "Generación IX (Paldea · #0906–#1025)"
        };
        ArrayAdapter<String> adapterGen = new ArrayAdapter<>(
                this, R.layout.item_spinner_seleccion, generaciones);
        adapterGen.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerGeneracion.setAdapter(adapterGen);

        spinnerGeneracion.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (generacionSeleccionada != position) {
                    generacionSeleccionada = position;
                    aplicarFiltros();
                }
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });
    }

    private void configurarSpinnerTipo() {
        String[] tipos = {
                "Todos los tipos",
                "Acero", "Agua", "Bicho", "Dragón", "Eléctrico", "Fantasma",
                "Fuego", "Hada", "Hielo", "Lucha", "Normal", "Planta",
                "Psíquico", "Roca", "Siniestro", "Tierra", "Veneno", "Volador"
        };
        ArrayAdapter<String> adapterTipo = new ArrayAdapter<>(
                this, R.layout.item_spinner_seleccion, tipos);
        adapterTipo.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerTipo.setAdapter(adapterTipo);

        spinnerTipo.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                String nuevoTipo = position == 0 ? "Todos" : tipos[position];
                if (!tipoSeleccionado.equals(nuevoTipo)) {
                    tipoSeleccionado = nuevoTipo;
                    aplicarFiltros();
                }
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });
    }

    private void aplicarFiltros() {
        Pokemon marcador = pokedex.get(0);
        pokedex.clear();
        pokedex.add(marcador);

        String tipoNormalizado = normalizar(tipoSeleccionado);

        for (Pokemon p : pokedexCompleta) {
            boolean cumpleGen = (generacionSeleccionada == 0)
                    || (p.getGeneracion() == generacionSeleccionada);

            boolean cumpleTipo = tipoSeleccionado.equals("Todos");
            if (!cumpleTipo) {
                for (String t : p.getTipos()) {
                    if (normalizar(t).equals(tipoNormalizado)) {
                        cumpleTipo = true;
                        break;
                    }
                }
            }

            if (cumpleGen && cumpleTipo) {
                pokedex.add(p);
            }
        }

        adaptador.notifyDataSetChanged();
        spinnerPokemon.setSelection(0);
        botonVerFicha.setEnabled(false);

        int totalFiltrados = pokedex.size() - 1;
        barraSuperior.setSubtitle(getResources().getQuantityString(
                R.plurals.subtitulo_total, totalFiltrados, totalFiltrados));
    }

    private void configurarSpinner() {
        pokedex.add(Pokemon.marcador(getString(R.string.spinner_marcador)));
        adaptador = new PokemonSpinnerAdapter(this, pokedex);
        spinnerPokemon.setAdapter(adaptador);
        spinnerPokemon.setOnItemSelectedListener(this);

        botonVerFicha.setOnClickListener(v -> {
            Pokemon elegido = (Pokemon) spinnerPokemon.getSelectedItem();
            if (elegido != null && !elegido.esMarcador()) {
                mostrarFicha(elegido);
            }
        });
    }

    @Override
    public void onItemSelected(AdapterView<?> padre, View vista,
                               int posicion, long id) {
        Pokemon pokemon = adaptador.getItem(posicion);
        boolean esPokemon = pokemon != null && !pokemon.esMarcador();
        botonVerFicha.setEnabled(esPokemon);
        if (esPokemon) {
            mostrarFicha(pokemon);
        }
    }

    @Override
    public void onNothingSelected(AdapterView<?> padre) {
        botonVerFicha.setEnabled(false);
    }

    private void seleccionarYMostrar(int posicion) {
        if (spinnerPokemon.getSelectedItemPosition() == posicion) {
            mostrarFicha(pokedex.get(posicion));
        } else {
            spinnerPokemon.setSelection(posicion);
        }
    }

    // ------------------------------------------------------------------ Carga y Caché
    private void configurarCarga() {
        botonReintentar.setOnClickListener(v -> cargarPokedex(true));
    }

    private void cargarPokedex(boolean forzarRed) {
        cerrarFicha();

        PokedexCacheManager.ResultadoCache cache = cacheManager.leerLista();
        if (!forzarRed && cache != null && !cache.expirada) {
            poblarDatos(cache.lista, "Caché local (" + cache.getFechaFormateada() + ")");
            return;
        }

        if (!hayConexion()) {
            if (cache != null) {
                poblarDatos(cache.lista, "Modo sin conexión · Caché del " + cache.getFechaFormateada());
            } else {
                mostrarError(getString(R.string.error_sin_conexion));
            }
            return;
        }

        indicadorCarga.show();
        textoEstado.setText(R.string.estado_cargando);
        botonReintentar.setVisibility(View.GONE);
        spinnerGeneracion.setEnabled(false);
        spinnerTipo.setEnabled(false);
        spinnerPokemon.setEnabled(false);
        botonBuscar.setEnabled(false);

        wikidex.obtenerPokedex(new WikiDexCliente.Respuesta<List<Pokemon>>() {
            @Override
            public void exito(List<Pokemon> lista) {
                cacheManager.guardarLista(lista);
                poblarDatos(lista, "Actualizado en línea desde WikiDex");
            }

            @Override
            public void error(Exception causa) {
                if (cache != null) {
                    poblarDatos(cache.lista, "Error de red · Usando caché local");
                } else {
                    mostrarError(getString(R.string.error_carga, causa.getMessage()));
                }
            }
        });
    }

    private void poblarDatos(List<Pokemon> lista, String origen) {
        pokedexCompleta.clear();
        pokedexCompleta.addAll(lista);

        spinnerGeneracion.setEnabled(true);
        spinnerTipo.setEnabled(true);
        spinnerPokemon.setEnabled(true);
        botonBuscar.setEnabled(true);
        indicadorCarga.hide();
        botonReintentar.setVisibility(View.GONE);

        aplicarFiltros();
        textoEstado.setText("Lista cargada (" + lista.size() + " Pokémon) · " + origen);
    }

    private void mostrarError(String mensaje) {
        indicadorCarga.hide();
        textoEstado.setText(mensaje);
        botonReintentar.setVisibility(View.VISIBLE);
    }

    // ------------------------------------------------------------------ Ficha flotante
    private void mostrarFicha(Pokemon pokemon) {
        cerrarFicha();

        View contenido = getLayoutInflater().inflate(R.layout.popup_pokemon, null);
        TextView textoNumero = contenido.findViewById(R.id.textoNumero);
        TextView textoNombre = contenido.findViewById(R.id.textoNombre);
        textoNumero.setText(pokemon.getNumeroFormateado() + " · " + pokemon.getEtiquetaGeneracion());
        textoNombre.setText(pokemon.getNombre());

        ChipGroup grupoTipos = contenido.findViewById(R.id.grupoTipos);
        for (String tipo : pokemon.getTipos()) {
            Chip chip = new Chip(this);
            chip.setText(tipo);
            chip.setClickable(false);
            aplicarEstiloTipoM3(chip, tipo);
            grupoTipos.addView(chip);
        }

        int margen = getResources().getDimensionPixelSize(R.dimen.margen_ficha);
        int ancho = Math.min(
                getResources().getDisplayMetrics().widthPixels - 2 * margen,
                getResources().getDimensionPixelSize(R.dimen.ancho_maximo_ficha));

        PopupWindow ficha = new PopupWindow(contenido, ancho,
                ViewGroup.LayoutParams.WRAP_CONTENT, true);
        ficha.setOutsideTouchable(true);
        ficha.setBackgroundDrawable(
                AppCompatResources.getDrawable(this, R.drawable.bg_ficha_flotante));
        ficha.setElevation(getResources().getDimension(R.dimen.elevacion_ficha));
        ficha.setAnimationStyle(android.R.style.Animation_Dialog);
        ficha.setOnDismissListener(() -> {
            if (fichaFlotante == ficha) {
                fichaFlotante = null;
                solicitudActual++;
            }
        });
        fichaFlotante = ficha;
        ficha.showAtLocation(raiz, Gravity.CENTER, 0, 0);

        cargarDescripcion(pokemon, contenido);
    }

    // ------------------------------------------------------------------ Descripción
    private void cargarDescripcion(Pokemon pokemon, View contenido) {
        final int solicitud = ++solicitudActual;
        LinearProgressIndicator progreso = contenido.findViewById(R.id.progresoDetalle);
        TextView descripcion = contenido.findViewById(R.id.textoDescripcion);
        ImageView imagen = contenido.findViewById(R.id.imagenPokemon);
        Button botonWikidex = contenido.findViewById(R.id.botonAbrirWikidex);

        wikidex.obtenerDetalle(pokemon.getNombre(),
                new WikiDexCliente.Respuesta<DetallePokemon>() {
                    @Override
                    public void exito(DetallePokemon detalle) {
                        if (solicitud != solicitudActual) {
                            return;
                        }
                        progreso.setVisibility(View.GONE);
                        descripcion.setText(detalle.getDescripcion().isEmpty()
                                ? getString(R.string.ficha_sin_descripcion)
                                : detalle.getDescripcion());
                        configurarAcciones(botonWikidex, detalle.getUrlPagina());
                        if (detalle.getUrlImagen() != null) {
                            cargarImagen(pokemon, detalle.getUrlImagen(), imagen, solicitud);
                        }
                    }

                    @Override
                    public void error(Exception causa) {
                        if (solicitud == solicitudActual) {
                            progreso.setVisibility(View.GONE);
                            descripcion.setText(
                                    getString(R.string.ficha_error, causa.getMessage()));
                        }
                    }
                });
    }

    private void cargarImagen(Pokemon pokemon, String url, ImageView imagen,
                              int solicitud) {
        wikidex.descargarImagen(url, new WikiDexCliente.Respuesta<Bitmap>() {
            @Override
            public void exito(Bitmap bitmap) {
                if (solicitud == solicitudActual) {
                    imagen.setPadding(0, 0, 0, 0);
                    imagen.setImageBitmap(bitmap);
                }
            }

            @Override
            public void error(Exception causa) {
                Log.w(TAG, "Sin imagen para " + pokemon.getNombre(), causa);
            }
        });
    }

    // ------------------------------------------------------------------ Acciones
    private void configurarAcciones(Button botonWikidex, String urlPagina) {
        botonWikidex.setEnabled(true);
        botonWikidex.setOnClickListener(v -> {
            cerrarFicha();
            try {
                startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(urlPagina)));
            } catch (ActivityNotFoundException sinNavegador) {
                Snackbar.make(raiz, R.string.error_sin_navegador,
                        Snackbar.LENGTH_LONG).show();
            }
        });
    }

    private void cerrarFicha() {
        if (fichaFlotante != null) {
            fichaFlotante.dismiss();
        }
    }

    // ------------------------------------------------------------------ Utilidades
    private static String normalizar(String texto) {
        String sinAcentos = Normalizer.normalize(texto, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "");
        return sinAcentos.toLowerCase(Locale.ROOT).replaceAll("[^\\p{L}\\p{N}]", "");
    }

    private boolean hayConexion() {
        ConnectivityManager red = getSystemService(ConnectivityManager.class);
        NetworkCapabilities capacidades =
                red.getNetworkCapabilities(red.getActiveNetwork());
        return capacidades != null && capacidades.hasCapability(
                NetworkCapabilities.NET_CAPABILITY_INTERNET);
    }

    private void ocultarTeclado() {
        WindowCompat.getInsetsController(getWindow(), textoBusqueda)
                .hide(WindowInsetsCompat.Type.ime());
        textoBusqueda.clearFocus();
    }

    private void aplicarEstiloTipoM3(Chip chip, String tipo) {
        String t = normalizar(tipo);
        int attrFondo;
        int attrTexto;

        if (t.equals("fuego") || t.equals("dragon") || t.equals("lucha")) {
            attrFondo = com.google.android.material.R.attr.colorErrorContainer;
            attrTexto = com.google.android.material.R.attr.colorOnErrorContainer;
        } else if (t.equals("planta") || t.equals("bicho") || t.equals("electrico") || t.equals("hada")) {
            attrFondo = com.google.android.material.R.attr.colorTertiaryContainer;
            attrTexto = com.google.android.material.R.attr.colorOnTertiaryContainer;
        } else if (t.equals("agua") || t.equals("hielo") || t.equals("psiquico") || t.equals("volador")) {
            attrFondo = com.google.android.material.R.attr.colorPrimaryContainer;
            attrTexto = com.google.android.material.R.attr.colorOnPrimaryContainer;
        } else {
            attrFondo = com.google.android.material.R.attr.colorSecondaryContainer;
            attrTexto = com.google.android.material.R.attr.colorOnSecondaryContainer;
        }

        int colorFondo = MaterialColors.getColor(chip, attrFondo);
        int colorTexto = MaterialColors.getColor(chip, attrTexto);
        chip.setChipBackgroundColor(ColorStateList.valueOf(colorFondo));
        chip.setTextColor(colorTexto);
        chip.setChipStrokeWidth(0f);
    }
}