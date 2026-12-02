/* Modal de bienvenida: se muestra al abrir la tienda a visitantes SIN sesión (una vez por visita). */
document.addEventListener('DOMContentLoaded', () => {
  const el = document.getElementById('modalPromo');   // solo existe si el usuario no inició sesión
  if (!el || !window.bootstrap) { return; }

  const CLAVE = 'linksport_promo_multimarca_v1';
  try { if (sessionStorage.getItem(CLAVE) === '1') { return; } } catch (e) { /* sin storage: se muestra */ }

  el.addEventListener('hidden.bs.modal', () => {
    try { sessionStorage.setItem(CLAVE, '1'); } catch (e) { /* ignorar */ }
  });
  setTimeout(() => bootstrap.Modal.getOrCreateInstance(el).show(), 800);
});
