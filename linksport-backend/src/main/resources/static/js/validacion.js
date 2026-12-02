/**
 * Validación de formularios con Bootstrap (cliente) + utilidades compartidas.
 * Cualquier <form class="needs-validation" novalidate> se valida antes de enviarse.
 * La validación del servidor (Bean Validation) sigue siendo la que manda.
 */
window.LinkSport = window.LinkSport || {};

/** Muestra un toast (aviso temporal) de Bootstrap. tipo: success | danger | warning | dark */
window.LinkSport.toast = function (mensaje, tipo) {
  const contenedor = document.getElementById('toastContenedor');
  if (!contenedor || !window.bootstrap) { return; }
  const el = document.createElement('div');
  el.className = 'toast align-items-center border-0 text-bg-' + (tipo || 'dark');
  el.setAttribute('role', 'alert');
  el.setAttribute('aria-live', 'assertive');
  el.setAttribute('aria-atomic', 'true');

  const fila = document.createElement('div');
  fila.className = 'd-flex';
  const cuerpo = document.createElement('div');
  cuerpo.className = 'toast-body';
  cuerpo.textContent = mensaje;               // textContent: evita inyección de HTML
  const cerrar = document.createElement('button');
  cerrar.type = 'button';
  cerrar.className = 'btn-close btn-close-white me-2 m-auto';
  cerrar.setAttribute('data-bs-dismiss', 'toast');
  cerrar.setAttribute('aria-label', 'Cerrar');
  fila.append(cuerpo, cerrar);
  el.appendChild(fila);
  contenedor.appendChild(el);

  el.addEventListener('hidden.bs.toast', () => el.remove());
  new bootstrap.Toast(el, { delay: 3000 }).show();
};

document.addEventListener('DOMContentLoaded', () => {
  // Validación Bootstrap
  document.querySelectorAll('form.needs-validation').forEach((form) => {
    form.addEventListener('submit', (evento) => {
      if (!form.checkValidity()) {
        evento.preventDefault();
        evento.stopPropagation();
        form.classList.add('was-validated');
        return;
      }
    });
  });

  // Popovers de Bootstrap
  document.querySelectorAll('[data-bs-toggle="popover"]').forEach((el) => new bootstrap.Popover(el));

  // Tooltips de Bootstrap
  document.querySelectorAll('[data-bs-toggle="tooltip"]').forEach((el) => new bootstrap.Tooltip(el));
});
