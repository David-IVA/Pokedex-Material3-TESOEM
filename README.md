# Pokédex Nacional con Material Design 3 y Material You

**Alumno:** David Israel Velázquez Aguilar  
**Institución:** Tecnológico de Estudios Superiores del Oriente del Estado de México (TESOEM)  
**Asignatura:** Diseño y Desarrollo de Interfaces Móviles · 7.º Semestre  

## Documentación del Proyecto
* [Descargar Documentación Completa (Investigación, Arquitectura, Wireframes y Capturas)](./MEJORAS A POKEDEX.pdf)

## Mejoras Implementadas sobre el Proyecto Base
1. **Interfaz y Tematización Pokédex (Material 3 + Material You):** Cabecera roja inspirada en la Pokédex clásica del anime con mensaje *"BIENVENIDO ENTRENADOR(A)"*, etiqueta de generación/región y `Chip` elementales coloreados dinámicamente mediante roles tonales de Material 3 (`MaterialColors`).
2. **Filtrado Multicriterio y Llenado Dinámico del Spinner:** Incorporación de selectores encadenados por **Generación (I–IX)** y **Tipo Elemental (18 tipos)** sincronizados con el buscador de texto normalizado.
3. **Caché Local Offline-First (`PokedexCacheManager`):** Persistencia local en `getCacheDir()` en formato JSON con expiración (TTL de 24 horas) para carga instantánea sin conexión y actualización manual desde la barra superior.