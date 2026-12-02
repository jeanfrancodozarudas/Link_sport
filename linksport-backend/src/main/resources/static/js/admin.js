/* Modal de confirmación para eliminar productos (Bootstrap modal). */
document.addEventListener('DOMContentLoaded', () => {
  const modal = document.getElementById('modalEliminar');
  if (!modal) { return; }
  modal.addEventListener('show.bs.modal', (evento) => {
    const boton = evento.relatedTarget;
    modal.querySelector('input[name="id"]').value = boton.dataset.id;
    modal.querySelector('#nombreProductoEliminar').textContent = boton.dataset.nombre;
  });
});
