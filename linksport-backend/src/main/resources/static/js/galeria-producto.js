document.addEventListener('click', (event) => {
  const control = event.target.closest('[data-galeria]');
  if (!control) return;

  const galeria = control.closest('.galeria-producto');
  const imagenes = [...galeria.querySelectorAll('.galeria-imagen')];
  const actual = imagenes.findIndex((imagen) => imagen.classList.contains('activa'));
  const delta = control.dataset.galeria === 'siguiente' ? 1 : -1;
  const siguiente = (actual + delta + imagenes.length) % imagenes.length;

  imagenes[actual]?.classList.remove('activa');
  imagenes[actual]?.classList.add('d-none');
  imagenes[siguiente].classList.remove('d-none');
  imagenes[siguiente].classList.add('activa');
  galeria.querySelector('.galeria-contador').textContent = `${siguiente + 1} / ${imagenes.length}`;
});
