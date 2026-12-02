/**
 * Carrito de compras (offcanvas de Bootstrap).
 *  - Se guarda en localStorage: no se pierde al recargar la página.
 *  - Cada producto se identifica por su ID REAL (data-id).
 *  - Mantiene el carrito entre páginas; los descuentos se validan en checkout.
 *  - "Proceder al pago" lleva a /checkout (pasarela de pagos) si hay sesión iniciada.
 */
(function () {
  'use strict';

  const CLAVE = 'linksport_carrito';
  const MAX_POR_PRODUCTO = 20;
  const RECARGO_PERSONALIZACION = 15;
  let items = cargar();

  const $ = (id) => document.getElementById(id);
  const autenticado = () => document.body.dataset.auth === 'true';

  function cargar() {
    try {
      const datos = JSON.parse(localStorage.getItem(CLAVE) || '[]');
      return Array.isArray(datos) ? datos.map((i) => ({ ...i, clave: claveItem(i) })) : [];
    } catch (e) { return []; }
  }
  function claveItem(item) {
    return [String(item.id), item.varianteId || '', item.talla || '', item.color || '',
      item.nombrePersonalizado || '', item.numeroPersonalizado == null ? '' : String(item.numeroPersonalizado)].join('|');
  }
  function guardar() {
    try { localStorage.setItem(CLAVE, JSON.stringify(items)); } catch (e) { /* modo privado */ }
  }
  const moneda = (n) => 'S/. ' + Number(n).toFixed(2);

  function crear(etiqueta, clases, texto) {
    const el = document.createElement(etiqueta);
    if (clases) { el.className = clases; }
    if (texto !== undefined) { el.textContent = texto; }
    return el;
  }

  // ---------- Dibujo del carrito ----------
  function render() {
    const lista = $('carritoLista');
    if (!lista) { return; }
    lista.replaceChildren();

    if (items.length === 0) {
      const vacio = crear('div', 'text-center text-muted py-5');
      vacio.append(crear('i', 'bi bi-bag fs-1 d-block mb-2'), crear('p', 'mb-0', 'Tu carrito está vacío.'));
      lista.appendChild(vacio);
    }

    let subtotal = 0;
    let unidades = 0;
    items.forEach((item) => {
      subtotal += item.precio * item.cantidad;
      unidades += item.cantidad;

      const fila = crear('div', 'd-flex align-items-center gap-2 border-bottom py-2');
      const img = crear('img', 'carrito-img');
      img.src = item.imagen;
      img.alt = item.nombre;

      const info = crear('div', 'flex-grow-1');
      info.append(
        crear('div', 'small fw-semibold', item.nombre),
        crear('div', 'small text-danger fw-bold mb-1', moneda(item.precio))
      );
      if (item.nombrePersonalizado) {
        info.appendChild(crear('div', 'small text-secondary', item.nombrePersonalizado + ' · #' + item.numeroPersonalizado));
      }
      if (item.talla || item.color) info.appendChild(crear('div', 'small text-secondary', [item.talla, item.color].filter(Boolean).join(' · ')));
      const grupo = crear('div', 'btn-group btn-group-sm');
      const menos = crear('button', 'btn btn-outline-secondary', '−');
      const cant = crear('span', 'btn btn-light disabled fw-bold', String(item.cantidad));
      const mas = crear('button', 'btn btn-outline-secondary', '+');
      menos.type = 'button'; mas.type = 'button';
      menos.setAttribute('aria-label', 'Quitar una unidad');
      mas.setAttribute('aria-label', 'Agregar una unidad');
      menos.addEventListener('click', () => cambiarCantidad(item.clave || claveItem(item), -1));
      mas.addEventListener('click', () => cambiarCantidad(item.clave || claveItem(item), 1));
      grupo.append(menos, cant, mas);
      info.appendChild(grupo);

      const borrar = crear('button', 'btn btn-sm btn-outline-secondary');
      borrar.type = 'button';
      borrar.setAttribute('aria-label', 'Eliminar del carrito');
      borrar.appendChild(crear('i', 'bi bi-trash'));
      borrar.addEventListener('click', () => quitar(item.clave || claveItem(item)));

      fila.append(img, info, borrar);
      lista.appendChild(fila);
    });

    // En el carrito solo se muestra el subtotal; los cupones se validan en checkout.
    $('carritoSubtotal').textContent = moneda(subtotal);
    $('carritoTotal').textContent = moneda(subtotal);

    const burbuja = $('carritoContador');
    if (burbuja) {
      burbuja.textContent = unidades;
      burbuja.classList.toggle('d-none', unidades === 0);
    }
  }

  // ---------- Operaciones ----------
  function agregar(datos) {
    const stock = parseInt(datos.stockVariante == null ? datos.stock : datos.stockVariante, 10) || 0;
    const limite = Math.min(stock, MAX_POR_PRODUCTO);
    const nombrePersonalizado = (datos.nombrePersonalizado || '').trim().replace(/\s+/g, ' ').toUpperCase();
    const numeroPersonalizado = datos.numeroPersonalizado == null || datos.numeroPersonalizado === ''
      ? null : parseInt(datos.numeroPersonalizado, 10);
    if ((nombrePersonalizado && numeroPersonalizado == null) || (!nombrePersonalizado && numeroPersonalizado != null)) {
      window.LinkSport.toast('Para personalizar, completa el nombre y el número.', 'warning');
      return false;
    }
    if (nombrePersonalizado && (!/^[\p{L}\p{N} .'-]{2,16}$/u.test(nombrePersonalizado)
        || numeroPersonalizado < 0 || numeroPersonalizado > 99)) {
      window.LinkSport.toast('Usa un nombre de 2 a 16 caracteres y un número de 0 a 99.', 'warning');
      return false;
    }
    const varianteId = datos.varianteId ? String(datos.varianteId) : null;
    const talla = datos.talla || null;
    const color = datos.color || null;
    const clave = claveItem({ id: datos.id, varianteId, talla, color, nombrePersonalizado, numeroPersonalizado });
    const item = items.find((i) => (i.clave || claveItem(i)) === clave);
    if (item) {
      if (item.cantidad >= limite) {
        window.LinkSport.toast('Alcanzaste el máximo disponible de este producto.', 'warning');
        return false;
      }
      item.cantidad++;
    } else {
      const base = parseFloat(datos.precio);
      items.push({ id: datos.id, nombre: datos.nombre,
                   precio: base + (nombrePersonalizado ? RECARGO_PERSONALIZACION : 0), precioBase: base,
                   imagen: datos.imagen, cantidad: 1, stock: stock, clave, varianteId, talla, color,
                   enOferta: datos.enOferta === true,
                   nombrePersonalizado: nombrePersonalizado || null, numeroPersonalizado });
    }
    guardar(); render();
    return true;
  }

  function cambiarCantidad(clave, delta) {
    const item = items.find((i) => (i.clave || claveItem(i)) === clave);
    if (!item) { return; }
    const limite = Math.min(item.stock || MAX_POR_PRODUCTO, MAX_POR_PRODUCTO);
    const nueva = item.cantidad + delta;
    if (nueva > limite) {
      window.LinkSport.toast('No hay más unidades disponibles.', 'warning');
      return;
    }
    if (nueva <= 0) { quitar(clave); return; }
    item.cantidad = nueva;
    guardar(); render();
  }

  function quitar(clave) {
    items = items.filter((i) => (i.clave || claveItem(i)) !== clave);
    guardar(); render();
  }

  // ---------- Ventana modal de aviso ----------
  function mostrarModal(titulo, mensaje) {
    $('modalResultadoTitulo').textContent = titulo;
    $('modalResultadoCuerpo').textContent = mensaje;
    bootstrap.Modal.getOrCreateInstance($('modalResultado')).show();
  }

  // ---------- Ir a pagar ----------
  function irAPagar() {
    if (items.length === 0) {
      window.LinkSport.toast('Tu carrito está vacío.', 'warning');
      return;
    }
    if (!autenticado()) {
      bootstrap.Offcanvas.getOrCreateInstance($('carritoOffcanvas')).hide();
      mostrarModal('Ingresa a tu cuenta para continuar',
        'Inicia sesion o crea una cuenta para continuar. Tu carrito se conservara.');
      return;
    }
    window.location.href = document.body.dataset.ctx + 'checkout';
  }

  // ---------- Inicio ----------
  document.addEventListener('DOMContentLoaded', () => {
    render();

    document.addEventListener('change', (evento) => {
      const selector = evento.target.closest('.selector-variante');
      if (!selector) return;
      const tarjeta = selector.closest('.producto-card');
      const opcion = selector.selectedOptions[0];
      const aviso = tarjeta && tarjeta.querySelector('.btn-aviso-stock');
      if (aviso) {
        aviso.classList.toggle('d-none', !opcion || !opcion.value || parseInt(opcion.dataset.stock, 10) > 0);
        aviso.dataset.varianteId = opcion && opcion.value ? opcion.value : '';
      }
    });

    document.addEventListener('click', async (evento) => {
      const botonAviso = evento.target.closest('.btn-aviso-stock');
      if (!botonAviso || botonAviso.disabled) return;
      const token = document.querySelector('meta[name="_csrf"]');
      const header = document.querySelector('meta[name="_csrf_header"]');
      const headers = { 'Content-Type': 'application/json' };
      if (token && header) headers[header.content] = token.content;
      botonAviso.disabled = true;
      try {
        const respuesta = await fetch(document.body.dataset.ctx + 'avisos-stock', {
          method: 'POST', credentials: 'same-origin', headers,
          body: JSON.stringify({ varianteId: Number(botonAviso.dataset.varianteId) })
        });
        const datos = await respuesta.json().catch(() => ({}));
        if (!respuesta.ok) throw new Error(datos.mensaje || 'No se pudo guardar el aviso.');
        window.LinkSport.toast(datos.mensaje, 'success');
        botonAviso.textContent = 'Aviso guardado en tu perfil';
      } catch (error) {
        window.LinkSport.toast(error.message || 'No se pudo guardar el aviso.', 'warning');
        botonAviso.disabled = false;
      }
    });

    // Delegación de eventos: funciona con todas las tarjetas generadas por Thymeleaf
    document.addEventListener('click', (evento) => {
      const boton = evento.target.closest('.btn-agregar');
      if (!boton || boton.disabled) { return; }
      const d = boton.dataset;
      const tarjeta = boton.closest('.producto-card');
      const nombreInput = tarjeta && tarjeta.querySelector('.personalizacion-nombre');
      const numeroInput = tarjeta && tarjeta.querySelector('.personalizacion-numero');
      const selectorVariante = tarjeta && tarjeta.querySelector('.selector-variante');
      let variante = null;
      if (selectorVariante) {
        if (!selectorVariante.value) {
          window.LinkSport.toast('Selecciona talla y color para este producto.', 'warning');
          return;
        }
        variante = selectorVariante.selectedOptions[0];
        if (parseInt(variante.dataset.stock, 10) <= 0) {
          window.LinkSport.toast('Esa combinación está agotada. Elige otra talla o color.', 'warning');
          return;
        }
      }
      const agregado = agregar({ id: d.id, nombre: d.nombre, precio: d.precio, imagen: d.imagen, stock: d.stock,
        varianteId: variante ? variante.value : null,
        talla: variante ? variante.textContent.split(' · ')[0] : null,
        color: variante ? variante.textContent.split(' · ')[1] : null,
        stockVariante: variante ? variante.dataset.stock : null,
        enOferta: d.oferta === 'true',
        nombrePersonalizado: d.personalizable === 'true' && nombreInput ? nombreInput.value : null,
        numeroPersonalizado: d.personalizable === 'true' && numeroInput ? numeroInput.value : null });
      if (agregado) {
        window.LinkSport.toast('"' + d.nombre + '" se agregó al carrito.', 'dark');
      }
    });

    const btnPagar = $('btnPagar');
    if (btnPagar) { btnPagar.addEventListener('click', irAPagar); }
  });
})();
