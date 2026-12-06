const lista = document.getElementById('items');
const agregar = document.getElementById('agregar-item');
const total = document.getElementById('total-detalle');
const formato = new Intl.NumberFormat('es-PE', {style: 'currency', currency: 'PEN'});

function actualizar() {
    let centimos = 0;
    const filas = lista.querySelectorAll('.item-costo');
    for (const fila of filas) {
        const cantidad = Math.round(Number(fila.querySelector('[name="cantidad"]').value) * 100);
        const precio = Math.round(Number(fila.querySelector('[name="costoUnitario"]').value) * 100);
        centimos += Math.round(cantidad * precio / 100);
        fila.querySelector('button').disabled = filas.length === 1;
    }
    total.textContent = formato.format(centimos / 100);
}

agregar.addEventListener('click', () => {
    const fila = lista.firstElementChild.cloneNode(true);
    for (const input of fila.querySelectorAll('input')) input.value = input.defaultValue;
    lista.append(fila);
    fila.querySelector('input').focus();
    actualizar();
});
lista.addEventListener('click', evento => {
    if (evento.target.matches('.quitar-item')) {
        evento.target.closest('.item-costo').remove();
        actualizar();
    }
});
lista.addEventListener('input', actualizar);
actualizar();
