/**
 * Pasarela de pagos (cliente): resumen del carrito, selección de método, validación
 * de los datos y envío a POST /pedidos/pagar. El servidor vuelve a validar todo,
 * recalcula precios/descuento y es quien aprueba o rechaza el pago.
 * Los datos de tarjeta NO se guardan en el navegador (solo viajan en la petición de pago).
 */
(function () {
  'use strict';

  const CLAVE_CARRITO = 'linksport_carrito';
  const $ = (id) => document.getElementById(id);
  const moneda = (n) => 'S/. ' + Number(n).toFixed(2);
  const RECARGO_PERSONALIZACION = 15;

  let items = [];
  try { items = JSON.parse(localStorage.getItem(CLAVE_CARRITO) || '[]'); } catch (e) { items = []; }
  if (!Array.isArray(items)) { items = []; }
  let checkoutReady = false;

  function crear(tag, clases, texto) {
    const el = document.createElement(tag);
    if (clases) { el.className = clases; }
    if (texto !== undefined) { el.textContent = texto; }
    return el;
  }

  // ---------------------------------------------------------------- resumen
  function renderResumen() {
    let subtotal = 0;
    let subtotalPrendas = 0;
    let unidadesElegibles = 0;
    const lista = $('resumenLista');
    lista.replaceChildren();
    items.forEach((i) => {
      subtotal += i.precio * i.cantidad;
      if (!i.enOferta) {
        subtotalPrendas += Number(i.precioBase) * i.cantidad;
        unidadesElegibles += i.cantidad;
      }
      const fila = crear('div', 'd-flex align-items-center gap-2 mb-2');
      const img = crear('img', 'carrito-img');
      img.src = i.imagen; img.alt = i.nombre;
      const info = crear('div', 'flex-grow-1 small');
      info.append(crear('div', 'fw-semibold', i.nombre), crear('div', 'text-muted', i.cantidad + ' × ' + moneda(i.precio)));
      if (i.nombrePersonalizado) {
        info.appendChild(crear('div', 'text-secondary', i.nombrePersonalizado + ' · #' + i.numeroPersonalizado));
      }
      if (i.talla || i.color) info.appendChild(crear('div', 'text-secondary', [i.talla, i.color].filter(Boolean).join(' · ')));
      fila.append(img, info, crear('div', 'fw-bold small', moneda(i.precio * i.cantidad)));
      lista.appendChild(fila);
    });
    const cupon = $('codigoCupon') ? $('codigoCupon').value.trim().toUpperCase() : '';
    let tasaCupon = 0;
    const esPedidoEquipo = $('pedidoEquipo').checked;
    if (cupon === 'BIENVENIDA10' && document.body.dataset.primeraCompra === 'true') tasaCupon = 10;
    if (cupon === 'ACTIVA15' && subtotalPrendas >= 150) tasaCupon = 15;
    if (cupon === 'EQUIPO20' && esPedidoEquipo && unidadesElegibles >= 10 && subtotalPrendas >= 500) tasaCupon = 20;
    const descuento = Math.round(subtotalPrendas * tasaCupon) / 100; // Estimado; el servidor valida elegibilidad y vigencia.
    const recogida = $('entregaRecojo') && $('entregaRecojo').checked;
    const distrito = $('distrito');
    const tarifa = (!recogida && distrito && distrito.selectedOptions[0])
      ? (parseFloat(distrito.selectedOptions[0].dataset.costo || '0') || 0) : 0;
    const envio = recogida || subtotalPrendas - descuento >= 250 ? 0 : tarifa;
    $('resSubtotal').textContent = moneda(subtotal);
    $('resDescuento').textContent = '- ' + moneda(descuento);
    $('resDescuentoLabel').textContent = tasaCupon ? ('Cupon estimado (' + tasaCupon + '%)') : (cupon ? 'Cupon por validar' : 'Sin cupon');
    $('resEnvio').textContent = recogida ? 'Recojo gratis'
      : (subtotalPrendas - descuento >= 250 ? 'Gratis' : (!distrito || !distrito.value ? 'Selecciona distrito' : moneda(envio)));
    $('resTotal').textContent = moneda(subtotal - descuento + envio);
    $('btnTotal').textContent = (subtotal - descuento + envio).toFixed(2);
  }

  // ---------------------------------------------------------------- método de pago
  const metodoActual = () => document.querySelector('input[name="metodo"]:checked').value;
  const esTarjeta = (m) => m === 'TARJETA_CREDITO' || m === 'TARJETA_DEBITO';

  function cambiarMetodo() {
    const m = metodoActual();
    $('panelTarjeta').classList.toggle('d-none', !esTarjeta(m));
    $('panelBilletera').classList.toggle('d-none', esTarjeta(m));
    limpiarErrores();

    const campo = $('identificadorBilletera');
    if (m === 'PAYPAL') {
      $('etiquetaBilletera').textContent = 'Correo de tu cuenta PayPal';
      campo.placeholder = 'tucorreo@ejemplo.com'; campo.inputMode = 'email'; campo.maxLength = 100;
      $('campoCodigo').classList.add('d-none');
      $('ayudaBilletera').textContent = 'Serás autorizado con tu cuenta PayPal (simulado).';
    } else if (m === 'TRANSFERENCIA') {
      $('etiquetaBilletera').textContent = 'Número de operación bancaria';
      campo.placeholder = 'Ej. 123456789'; campo.inputMode = 'numeric'; campo.maxLength = 20;
      $('campoCodigo').classList.add('d-none');
      $('ayudaBilletera').textContent = 'Modo demostración: ingresa un número de operación ficticio de 6 a 20 dígitos para simular la validación de transferencia.';
    } else if (m === 'YAPE' || m === 'PLIN') {
      $('etiquetaBilletera').textContent = 'Celular registrado en ' + (m === 'YAPE' ? 'Yape' : 'Plin');
      campo.placeholder = '9XXXXXXXX'; campo.inputMode = 'numeric'; campo.maxLength = 9;
      $('campoCodigo').classList.remove('d-none');
      $('ayudaBilletera').textContent = 'Abre tu app, genera el código de aprobación de 6 dígitos e ingrésalo aquí.';
    }
  }

  // ---------------------------------------------------------------- formato de campos
  const soloDigitos = (t) => (t || '').replace(/\D/g, '');

  function marcaTarjeta(num) {
    if (/^4/.test(num)) { return ['Visa', 'bi-credit-card-2-front']; }
    if (/^5[1-5]/.test(num)) { return ['Mastercard', 'bi-credit-card-2-front']; }
    if (/^3[47]/.test(num)) { return ['American Express', 'bi-credit-card-2-front']; }
    return ['', 'bi-credit-card-2-front'];
  }

  function activarFormatos() {
    $('numeroTarjeta').addEventListener('input', (e) => {
      const d = soloDigitos(e.target.value).slice(0, 19);
      e.target.value = d.replace(/(.{4})/g, '$1 ').trim();
      $('iconoMarca').title = marcaTarjeta(d)[0];
    });
    $('vencimiento').addEventListener('input', (e) => {
      let d = soloDigitos(e.target.value).slice(0, 4);
      if (d.length > 2) { d = d.slice(0, 2) + '/' + d.slice(2); }
      e.target.value = d;
    });
    $('cvv').addEventListener('input', (e) => { e.target.value = soloDigitos(e.target.value).slice(0, 4); });
    $('codigoAprobacion').addEventListener('input', (e) => { e.target.value = soloDigitos(e.target.value).slice(0, 6); });
    $('identificadorBilletera').addEventListener('input', (e) => {
      if (metodoActual() === 'TRANSFERENCIA') { e.target.value = soloDigitos(e.target.value).slice(0, 20); }
      else if (metodoActual() !== 'PAYPAL') { e.target.value = soloDigitos(e.target.value).slice(0, 9); }
    });
  }

  // ---------------------------------------------------------------- validación (cliente)
  function luhn(num) {
    let suma = 0, doble = false;
    for (let i = num.length - 1; i >= 0; i--) {
      let d = parseInt(num[i], 10);
      if (doble) { d *= 2; if (d > 9) { d -= 9; } }
      suma += d; doble = !doble;
    }
    return suma % 10 === 0;
  }

  function marcarError(id, mensaje) {
    const campo = $(id);
    if (!campo) { return; }
    campo.classList.add('is-invalid');
    const fb = campo.parentElement.querySelector('.invalid-feedback');
    if (fb && mensaje) { fb.textContent = mensaje; }
  }
  function limpiarErrores() {
    document.querySelectorAll('#formPago .is-invalid').forEach((c) => c.classList.remove('is-invalid'));
    document.querySelectorAll('.delivery-field.is-invalid').forEach((c) => c.classList.remove('is-invalid'));
    const alerta = $('alertaPago');
    alerta.classList.add('d-none');
  }
  function mostrarAlerta(texto) {
    const alerta = $('alertaPago');
    alerta.textContent = texto;
    alerta.classList.remove('d-none');
    alerta.scrollIntoView({ behavior: 'smooth', block: 'center' });
  }

  async function sincronizarCatalogo(confirmarCambios) {
    try {
      const respuesta = await fetch(document.body.dataset.ctx + 'api/productos', { credentials: 'same-origin' });
      if (!respuesta.ok) throw new Error('No se pudo verificar el catálogo. Inténtalo nuevamente.');
      const catalogo = await respuesta.json();
      const productos = new Map(catalogo.map((producto) => [Number(producto.id), producto]));
      let cambioPrecio = false;
      const problemas = [];

      items.forEach((item) => {
        const producto = productos.get(Number(item.id));
        if (!producto) { problemas.push('Un producto del carrito ya no está disponible.'); return; }
        const precioBase = Number(producto.precio);
        const anterior = Number(item.precioBase ?? (item.precio - (item.nombrePersonalizado ? RECARGO_PERSONALIZACION : 0)));
        if (!Number.isFinite(precioBase)) { problemas.push('No se pudo verificar el precio de ' + producto.nombre + '.'); return; }
        if (Math.abs(precioBase - anterior) > 0.001) cambioPrecio = true;

        item.precioBase = precioBase;
        item.precio = precioBase + (item.nombrePersonalizado ? RECARGO_PERSONALIZACION : 0);
      item.nombre = producto.nombre;
      item.enOferta = Boolean(producto.enOferta);
        const imagen = producto.imagenSrc || '';
        item.imagen = /^https?:\/\//i.test(imagen) ? imagen : '/' + imagen.replace(/^\/+/, '');
        const variantes = Array.isArray(producto.variantes) ? producto.variantes : [];
        const variante = item.varianteId == null ? null : variantes.find((v) => Number(v.id) === Number(item.varianteId));
        if ((item.varianteId != null && !variante) || (item.varianteId == null && variantes.length)) {
          problemas.push(producto.nombre + ': la talla o el color elegido ya no está disponible.');
        }
        else {
          const stockActual = variante ? Number(variante.stock) : Number(producto.stock);
          item.stock = stockActual;
          if (item.cantidad > stockActual) problemas.push(producto.nombre + ': quedan ' + stockActual + ' unidades para tu selección.');
        }
      });

      if (problemas.length) {
        guardarCarrito();
        renderResumen();
        mostrarAlerta(problemas.join(' '));
        return false;
      }
      guardarCarrito();
      renderResumen();
      if (confirmarCambios && cambioPrecio) {
        mostrarAlerta('El precio del catálogo cambió. Revisa el total actualizado y vuelve a confirmar el pedido.');
        return false;
      }
      return true;
    } catch (error) {
      mostrarAlerta(error.message || 'No se pudo verificar el catálogo. Inténtalo nuevamente.');
      return false;
    }
  }

  function guardarCarrito() {
    try { localStorage.setItem(CLAVE_CARRITO, JSON.stringify(items)); } catch (e) { /* ignorar */ }
  }

  /** Devuelve true si los datos son válidos; si no, marca los campos con is-invalid. */
  function validar() {
    limpiarErrores();
    let ok = true;
    const falla = (id, msg) => { marcarError(id, msg); ok = false; };
    const m = metodoActual();

    const esEquipo = $('pedidoEquipo').checked;
    if ($('entregaDelivery').checked) {
      if (!$('distrito').value) { falla('distrito', 'Selecciona tu distrito de Lima Metropolitana.'); }
      if ($('direccionEntrega').value.trim().length < 8) { falla('direccionEntrega', 'Ingresa una dirección completa (mínimo 8 caracteres).'); }
    }
    if (esEquipo) {
      const nombreEquipo = $('nombreEquipo').value.trim();
      const participantes = parseInt($('participantesEquipo').value, 10);
      const unidades = items.reduce((suma, i) => suma + (parseInt(i.cantidad, 10) || 0), 0);
      if (nombreEquipo.length < 2 || nombreEquipo.length > 80) {
        $('nombreEquipo').classList.add('is-invalid'); ok = false;
      } else { $('nombreEquipo').classList.remove('is-invalid'); }
      if (!Number.isInteger(participantes) || participantes < 2 || participantes > 100 || participantes > unidades) {
        $('participantesEquipo').classList.add('is-invalid'); ok = false;
      } else { $('participantesEquipo').classList.remove('is-invalid'); }
    }

    if (esTarjeta(m)) {
      if ($('titular').value.trim().length < 3) { falla('titular', 'Ingresa el nombre del titular.'); }
      const num = soloDigitos($('numeroTarjeta').value);
      if (num.length < 13 || num.length > 19 || !luhn(num)) { falla('numeroTarjeta', 'El número de tarjeta no es válido.'); }
      const venc = $('vencimiento').value;
      const mm = /^(0[1-9]|1[0-2])\/(\d{2})$/.exec(venc);
      if (!mm) { falla('vencimiento', 'Usa el formato MM/AA (ejemplo: 08/29).'); }
      else {
        const hoy = new Date();
        const anio = 2000 + parseInt(mm[2], 10), mes = parseInt(mm[1], 10);
        if (anio < hoy.getFullYear() || (anio === hoy.getFullYear() && mes < hoy.getMonth() + 1)) {
          falla('vencimiento', 'La tarjeta está vencida.');
        }
      }
      const largo = marcaTarjeta(num)[0] === 'American Express' ? 4 : 3;
      if (soloDigitos($('cvv').value).length !== largo) { falla('cvv', 'El CVV debe tener ' + largo + ' dígitos.'); }
    } else if (m === 'TRANSFERENCIA') {
      if (!/^\d{6,20}$/.test($('identificadorBilletera').value)) {
        falla('identificadorBilletera', 'Ingresa un número de operación de 6 a 20 dígitos.');
      }
    } else if (m === 'PAYPAL') {
      if (!/^[^@\s]+@[^@\s]+\.[^@\s]+$/.test($('identificadorBilletera').value.trim())) {
        falla('identificadorBilletera', 'Ingresa el correo de tu cuenta PayPal.');
      }
    } else {
      if (!/^9\d{8}$/.test($('identificadorBilletera').value)) {
        falla('identificadorBilletera', 'Ingresa un celular válido de 9 dígitos que empiece con 9.');
      }
      if (!/^\d{6}$/.test($('codigoAprobacion').value)) { falla('codigoAprobacion', 'El código tiene 6 dígitos.'); }
    }
    return ok;
  }

  // ---------------------------------------------------------------- envío del pago
  function armarPago() {
    const m = metodoActual();
    if (esTarjeta(m)) {
      return { metodo: m, titular: $('titular').value.trim(), numeroTarjeta: soloDigitos($('numeroTarjeta').value),
               vencimiento: $('vencimiento').value, cvv: $('cvv').value };
    }
    return { metodo: m, identificadorBilletera: $('identificadorBilletera').value.trim(),
             codigoAprobacion: (m === 'PAYPAL' || m === 'TRANSFERENCIA') ? null : $('codigoAprobacion').value };
  }

  function claveIdempotencia() {
    const clave = 'linksport.clavePedido';
    try {
      let valor = sessionStorage.getItem(clave);
      if (!valor) {
        valor = window.crypto && window.crypto.randomUUID ? window.crypto.randomUUID()
          : 'pedido-' + Date.now() + '-' + Math.random().toString(36).slice(2);
        sessionStorage.setItem(clave, valor);
      }
      return valor;
    } catch (e) { return 'pedido-' + Date.now(); }
  }

  async function pagar(evento) {
    evento.preventDefault();
    if (!validar()) { return; }
    if (!checkoutReady) {
      mostrarAlerta('No se pudo confirmar el precio y la disponibilidad del carrito. Actualiza la página e inténtalo nuevamente.');
      return;
    }

    const boton = $('btnConfirmarPago');
    const textoOriginal = boton.innerHTML;
    boton.disabled = true;

    if (!(await sincronizarCatalogo(true))) {
      boton.disabled = false;
      return;
    }

    boton.innerHTML = '<span class="spinner-border spinner-border-sm me-2" aria-hidden="true"></span>Procesando pago...';

    const cabeceras = { 'Content-Type': 'application/json' };
    const token = document.querySelector('meta[name="_csrf"]');
    const nombre = document.querySelector('meta[name="_csrf_header"]');
    if (token && nombre && token.content) { cabeceras[nombre.content] = token.content; }

    try {
      const respuesta = await fetch(document.body.dataset.ctx + 'pedidos/pagar', {
        method: 'POST', headers: cabeceras, credentials: 'same-origin',
        body: JSON.stringify({
          items: items.map((i) => ({ productoId: Number(i.id), cantidad: i.cantidad,
            nombrePersonalizado: i.nombrePersonalizado || null, numeroPersonalizado: i.numeroPersonalizado ?? null,
            varianteId: i.varianteId == null ? null : Number(i.varianteId) })),
          pago: armarPago(),
          pedidoEquipo: $('pedidoEquipo').checked,
          nombreEquipo: $('pedidoEquipo').checked ? $('nombreEquipo').value.trim() : null,
          participantesEquipo: $('pedidoEquipo').checked ? parseInt($('participantesEquipo').value, 10) : null,
          claveIdempotencia: claveIdempotencia(),
          codigoCupon: $('codigoCupon').value.trim().toUpperCase() || null,
          tipoEntrega: $('entregaRecojo').checked ? 'RECOJO_TIENDA' : 'DELIVERY',
          distrito: $('entregaRecojo').checked ? null : ($('distrito').value || null),
          direccionEntrega: $('entregaRecojo').checked ? null : $('direccionEntrega').value.trim()
        })
      });

      if (respuesta.redirected || respuesta.status === 401) {
        mostrarAlerta('Tu sesión expiró. Inicia sesión nuevamente para pagar.');
        return;
      }
      if (respuesta.status === 403) {
        mostrarAlerta('Tu sesión cambió. Recarga la página e inténtalo otra vez.');
        return;
      }
      const datos = await respuesta.json().catch(() => ({}));
      if (!respuesta.ok) {
        if (datos.errores) { Object.entries(datos.errores).forEach(([campo, msg]) => marcarError(campo, msg)); }
        mostrarAlerta(datos.mensaje || 'No se pudo procesar el pago.');
        return;
      }
      mostrarExito(datos);
    } catch (e) {
      mostrarAlerta('Error de conexión con el servidor. Inténtalo nuevamente.');
    } finally {
      boton.disabled = !checkoutReady;
      boton.innerHTML = textoOriginal;
    }
  }

  function mostrarExito(v) {
    try { localStorage.removeItem(CLAVE_CARRITO); } catch (e) { /* ignorar */ }
    try { sessionStorage.removeItem('linksport.clavePedido'); } catch (e) { /* ignorar */ }
    $('okPedido').textContent = v.id;
    const pendiente = v.estadoPago === 'PENDIENTE';
    document.querySelector('#vistaExito h2').textContent = pendiente ? 'Transferencia pendiente de validación' : '¡Pago efectuado con éxito!';
    $('okFecha').textContent = new Date(v.fecha).toLocaleString('es-PE');
    $('okMetodo').textContent = v.metodoPago + (v.detallePago ? ' (' + v.detallePago + ')' : '');
    $('okReferencia').textContent = v.referenciaPago || '—';
    if (pendiente && v.reservaHasta) $('okReferencia').textContent += ' · Reserva hasta ' + new Date(v.reservaHasta).toLocaleString('es-PE');
    const entrega = v.tipoEntrega === 'RECOJO_TIENDA' ? 'Recojo en punto Link Sport · Lince · sin costo'
      : ('Delivery · ' + (v.distritoEntrega || 'Lima Metropolitana') + ' · S/. ' + Number(v.costoEnvio || 0).toFixed(2));
    $('okEntrega').textContent = entrega;
    if (v.pedidoEquipo) {
      $('okEquipo').textContent = 'Pedido colectivo · ' + v.nombreEquipo + ' · ' + v.participantesEquipo + ' integrantes';
      $('okEquipo').classList.remove('d-none');
    }
    $('okSubtotal').textContent = moneda(v.subtotal);
    $('okDescuento').textContent = '- ' + moneda(v.descuento);
    $('okTotal').textContent = moneda(v.total);
    $('vistaPago').classList.add('d-none');
    $('alertaPago').classList.add('d-none');
    $('vistaExito').classList.remove('d-none');
    window.scrollTo({ top: 0, behavior: 'smooth' });
  }

  // ---------------------------------------------------------------- inicio
  document.addEventListener('DOMContentLoaded', async () => {
    if (items.length === 0) { $('vistaVacia').classList.remove('d-none'); return; }
    $('vistaPago').classList.remove('d-none');
    renderResumen();
    checkoutReady = await sincronizarCatalogo(false);
    $('btnConfirmarPago').disabled = !checkoutReady;
    activarFormatos();
    cambiarMetodo();
    document.querySelectorAll('input[name="metodo"]').forEach((r) => r.addEventListener('change', cambiarMetodo));
    document.querySelectorAll('input[name="tipoEntrega"]').forEach((r) => r.addEventListener('change', () => {
      $('datosDelivery').classList.toggle('d-none', $('entregaRecojo').checked);
      renderResumen();
    }));
    $('distrito').addEventListener('change', renderResumen);
    $('distrito').addEventListener('change', () => $('distrito').classList.remove('is-invalid'));
    $('direccionEntrega').addEventListener('input', () => $('direccionEntrega').classList.remove('is-invalid'));
    $('formPago').addEventListener('submit', pagar);
    $('codigoCupon').addEventListener('input', renderResumen);
    $('pedidoEquipo').addEventListener('change', () => {
      $('datosEquipo').classList.toggle('d-none', !$('pedidoEquipo').checked);
      renderResumen();
    });
    ['nombreEquipo', 'participantesEquipo'].forEach((id) => $(id).addEventListener('input', (e) => e.target.classList.remove('is-invalid')));
  });
})();
