function conectarFlota(formulario) {
    const filas = Array.from(document.querySelectorAll('tr[data-estado]'));
    const conteo = document.getElementById('conteo');
    const anterior = document.getElementById('anterior');
    const siguiente = document.getElementById('siguiente');
    const porPagina = 10;
    let pagina = 0;

    function mostrar() {
        const filtros = new FormData(formulario);
        const texto = filtros.get('texto').trim().toLowerCase();
        const visibles = filas.filter(({dataset}) =>
            dataset.texto.toLowerCase().includes(texto) &&
            (!filtros.get('estado') || dataset.estado === filtros.get('estado')) &&
            (!filtros.get('taller') || dataset.taller === filtros.get('taller'))
        );
        const inicio = pagina * porPagina;
        const seleccion = new Set(visibles.slice(inicio, inicio + porPagina));
        filas.forEach(fila => { fila.hidden = !seleccion.has(fila); });
        conteo.textContent = visibles.length
            ? `Mostrando ${inicio + 1}–${inicio + seleccion.size} de ${visibles.length} vehículos`
            : 'No se encontraron vehículos.';
        anterior.parentElement.hidden = visibles.length <= porPagina;
        anterior.disabled = pagina === 0;
        siguiente.disabled = inicio + porPagina >= visibles.length;
    }

    formulario.addEventListener('submit', evento => evento.preventDefault());
    formulario.addEventListener('input', () => { pagina = 0; mostrar(); });
    anterior.addEventListener('click', () => { pagina--; mostrar(); });
    siguiente.addEventListener('click', () => { pagina++; mostrar(); });
    mostrar();
}

const filtros = document.getElementById('filtros-flota');
if (filtros) conectarFlota(filtros);

const selector = document.querySelector('[data-vehiculo]');
if (selector) {
    function actualizarLectura() {
        const km = selector.selectedOptions[0]?.dataset.km;
        document.querySelector('[data-ultimo]').textContent = km ? `Última lectura: ${km} km` : '';
        const lectura = document.querySelector('[data-lectura]');
        if (lectura) lectura.min = km || '0';
        const ingreso = document.querySelector('[data-ingreso]');
        if (ingreso) {
            ingreso.value = km || '';
            ingreso.max = km || '';
        }
    }
    selector.addEventListener('change', actualizarLectura);
    actualizarLectura();
}
