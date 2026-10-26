/**
 * ============================================================================
 * PROYECTO: SISTEMA DE ADMISIÓN Y CITAS - ESSALUD CHICLAYO
 * RED PRESTACIONAL LAMBAYEQUE
 * ARCHIVO: main.js
 * CONTROLADORES: Portal Paciente (Carril 1), Admisión, Dashboard y Login
 * ============================================================================
 */

document.addEventListener("DOMContentLoaded", () => {
  inicializarPortalEsSalud();
});

let listaCitasRecientes = [];

/**
 * Notificación Toast Flotante Oficial EsSalud Red Lambayeque
 * Reemplaza de forma integral alert(...) con estilo visual Bootstrap y SweetAlert2 (#005BAA)
 */
function mostrarToastEsSalud(mensaje, tipo = "success") {
  // 1. Integración fluida con SweetAlert2 si está disponible
  if (typeof Swal !== "undefined") {
    const swalTipo = tipo === "danger" ? "error" : (tipo === "warning" ? "warning" : (tipo === "info" ? "info" : "success"));
    Swal.mixin({
      toast: true,
      position: "top-end",
      showConfirmButton: false,
      timer: 3800,
      timerProgressBar: true,
      background: "#ffffff",
      color: "#003366",
      iconColor: tipo === "success" ? "#005BAA" : undefined,
      didOpen: (toast) => {
        toast.addEventListener("mouseenter", Swal.stopTimer);
        toast.addEventListener("mouseleave", Swal.resumeTimer);
      }
    }).fire({
      icon: swalTipo,
      title: mensaje
    });
  }

  // 2. Contenedor Toast Nativo DOM para visualización garantizada en cualquier entorno
  let contenedor = document.getElementById("essalud-toast-container");
  if (!contenedor) {
    contenedor = document.createElement("div");
    contenedor.id = "essalud-toast-container";
    contenedor.style.cssText = "position: fixed; top: 20px; right: 20px; z-index: 99999; display: flex; flex-direction: column; gap: 10px; max-width: 440px; width: calc(100% - 40px); pointer-events: none;";
    document.body.appendChild(contenedor);
  }

  const toastId = "toast-" + Date.now() + "-" + Math.floor(Math.random() * 1000);
  const icono = tipo === "success" ? "fa-check-circle text-success" : (tipo === "danger" ? "fa-times-circle text-danger" : (tipo === "warning" ? "fa-exclamation-triangle text-warning" : "fa-info-circle text-info"));
  const headerBg = tipo === "success" ? "#005BAA" : (tipo === "danger" ? "#dc3545" : (tipo === "warning" ? "#d97706" : "#008CD2"));

  const toastEl = document.createElement("div");
  toastEl.id = toastId;
  toastEl.className = "essalud-toast shadow-lg";
  toastEl.style.cssText = "background: #ffffff; border-radius: 8px; border-left: 5px solid #005BAA; box-shadow: 0 10px 25px rgba(0,0,0,0.18); overflow: hidden; pointer-events: auto; animation: toastSlideIn 0.35s ease-out; font-family: inherit;";
  toastEl.innerHTML = `
    <div style="background: ${headerBg}; color: white; padding: 7px 14px; display: flex; justify-content: space-between; align-items: center; font-size: 0.85rem; font-weight: bold;">
      <span><i class="fas fa-hospital mr-1"></i> EsSalud Red Lambayeque</span>
      <button type="button" style="background: none; border: none; color: white; font-size: 1.1rem; line-height: 1; cursor: pointer; padding: 0 4px;" onclick="document.getElementById('${toastId}')?.remove()">&times;</button>
    </div>
    <div style="padding: 12px 14px; display: flex; align-items: center; gap: 12px;">
      <i class="fas ${icono} fa-2x" style="flex-shrink: 0;"></i>
      <div style="font-size: 0.92rem; color: #1e293b; font-weight: 600; line-height: 1.4;">${mensaje}</div>
    </div>
  `;

  contenedor.appendChild(toastEl);

  setTimeout(() => {
    if (toastEl && toastEl.parentElement) {
      toastEl.style.transition = "opacity 0.4s ease, transform 0.4s ease";
      toastEl.style.opacity = "0";
      toastEl.style.transform = "translateX(50px)";
      setTimeout(() => toastEl.remove(), 400);
    }
  }, 4000);
}
window.mostrarToastEsSalud = mostrarToastEsSalud;

function inicializarPortalEsSalud() {
  if (typeof $ !== "undefined" && $.fn.tooltip) {
    $('[data-toggle="tooltip"]').tooltip();
  }

  // Inicializar vistas según los elementos presentes en el DOM
  if (document.getElementById("form-agendar-essalud")) {
    configurarFlujoEsSalud();
  }
  if (document.getElementById("form-login-essalud")) {
    configurarLoginEsSalud();
  }
  if (document.getElementById("tabla-asegurados-essalud")) {
    configurarModuloAdmisionEsSalud();
  }
  if (document.getElementById("tabla-citas-dashboard")) {
    configurarDashboardEsSalud();
  }
  if (document.getElementById("tabla-medicos")) {
    configurarModuloMedicosEsSalud();
  }
  if (document.getElementById("selectMedico") || document.getElementById("select-medico-agenda")) {
    configurarModuloAgendasEsSalud();
  }
}

/**
 * Autocompletar DNIs y Fechas de Nacimiento de prueba del padrón
 */
function usarDniRapido(dni, fechaNac = null) {
  const inputDni = document.getElementById("asegurado-dni");
  const inputFechaNac = document.getElementById("asegurado-fechanac");
  if (inputDni) {
    inputDni.value = dni;
    if (inputFechaNac && fechaNac) {
      inputFechaNac.value = fechaNac;
    } else if (inputFechaNac) {
      const fechasDefault = {
        '74859612': '1995-04-12',
        '70000001': '1960-08-28',
        '70000002': '1985-03-14',
        '70000003': '1990-11-20'
      };
      if (fechasDefault[dni]) {
        inputFechaNac.value = fechasDefault[dni];
      }
    }
    const btnVerificar = document.getElementById("btn-verificar-dni");
    if (btnVerificar) {
      btnVerificar.click();
    }
  }
}
window.usarDniRapido = usarDniRapido;

/**
 * Selector de chips de fechas rápidas para el calendario interactivo
 */
function seleccionarFechaChip(tipo) {
  const inputFecha = document.getElementById("input-fecha-cita-essalud");
  if (!inputFecha) return;

  document
    .querySelectorAll(".quick-day-chip")
    .forEach((c) => c.classList.remove("active"));

  const hoy = new Date();
  let fechaTarget = new Date();

  if (tipo === "hoy") {
    fechaTarget = hoy;
    const chip = document.getElementById("chip-dia-hoy");
    if (chip) chip.classList.add("active");
  } else if (tipo === "manana") {
    fechaTarget.setDate(hoy.getDate() + 1);
    const chip = document.getElementById("chip-dia-manana");
    if (chip) chip.classList.add("active");
  } else if (tipo === "proximo") {
    fechaTarget.setDate(hoy.getDate() + 2);
    if (fechaTarget.getDay() === 0) fechaTarget.setDate(fechaTarget.getDate() + 1);
    const chip = document.getElementById("chip-dia-base");
    if (chip) chip.classList.add("active");
  } else {
    inputFecha.value = tipo;
    const chip = document.getElementById("chip-dia-base");
    if (chip) chip.classList.add("active");
    inputFecha.dispatchEvent(new Event("change"));
    return;
  }

  const getIso = window.getFechaLocalISO || function(d) {
    const y = d.getFullYear();
    const m = String(d.getMonth() + 1).padStart(2, '0');
    const day = String(d.getDate()).padStart(2, '0');
    return `${y}-${m}-${day}`;
  };

  inputFecha.value = getIso(fechaTarget);
  inputFecha.dispatchEvent(new Event("change"));
}
window.seleccionarFechaChip = seleccionarFechaChip;

// ============================================================================
// MÓDULO 1: ADMISIÓN Y PADRÓN DE ASEGURADOS (Registro Atómico y Reactivo)
// ============================================================================
function configurarModuloAdmisionEsSalud() {
  const tbody = document.getElementById("tbody-asegurados");
  const badgeTotal = document.getElementById("badge-total-asegurados");
  const inputFiltro = document.getElementById("filtro-asegurado-dni");
  const btnRecargar = document.getElementById("btn-recargar-pacientes");
  const formNuevoAsegurado = document.getElementById("form-nuevo-asegurado");

  async function cargarPacientes() {
    if (!tbody) return;
    tbody.innerHTML = `
            <tr>
                <td colspan="9" class="text-center py-4 text-muted">
                    <div class="spinner-border spinner-border-sm text-primary mb-2" role="status"></div>
                    <p class="small mb-0">Cargando padrón oficial de asegurados desde Supabase...</p>
                </td>
            </tr>
        `;

    try {
      const pacientes = await window.SupabaseAPI.obtenerPacientes();
      renderizarTablaPacientes(pacientes);
    } catch (e) {
      console.error("Error al cargar pacientes:", e);
      tbody.innerHTML = `<tr><td colspan="9" class="text-center text-danger py-3">Error al conectar con la base de datos de asegurados.</td></tr>`;
    }
  }

  function renderizarTablaPacientes(pacientes) {
    if (!tbody) return;
    if (badgeTotal)
      badgeTotal.textContent = `${pacientes.length} asegurados registrados`;

    if (pacientes.length === 0) {
      tbody.innerHTML = `<tr><td colspan="9" class="text-center text-muted py-4">No se encontraron asegurados registrados.</td></tr>`;
      return;
    }

    let html = "";
    pacientes.forEach((p) => {
      const edad = calcularEdad(p.fecha_nacimiento);
      html += `
                <tr id="row-pac-${p.dni}">
                    <td><strong class="text-primary font-weight-bold">${p.dni}</strong></td>
                    <td class="font-weight-600">${p.nombre_completo || p.nombres + " " + p.apellidos}</td>
                    <td>${p.fecha_nacimiento || "--"} <span class="badge badge-light border ml-1">${edad} años</span></td>
                    <td><span class="badge badge-light border font-weight-bold text-dark">${p.tipo_seguro || "+SEGURO Regular"}</span></td>
                    <td class="small text-muted">${p.centro_adscripcion || "H.N. Almanzor Aguinaga"}</td>
                    <td>
                        <div class="font-weight-600">${p.telefono || "999999999"}</div>
                        <small class="text-muted">${p.correo || "--"}</small>
                    </td>
                    <td class="small text-muted" style="max-width: 220px;" title="${p.historial_medico_base || ""}">
                        ${p.historial_medico_base || "Sin antecedentes reportados"}
                    </td>
                    <td><span class="badge badge-success px-2 py-1 font-weight-bold">VIGENTE (ACTIVO)</span></td>
                    <td class="text-center" style="white-space: nowrap;">
                        <button type="button" class="btn btn-xs btn-outline-info font-weight-bold mr-1" onclick="verHistoriaClinicaModal('${p.dni}', '${p.usuario_id || p.id_paciente}')">
                            <i class="fas fa-file-medical mr-1"></i> Ver Historia Clínica
                        </button>
                        <a href="../web/agendar.html" class="btn btn-xs btn-primary font-weight-bold" onclick="sessionStorage.setItem('prefill_dni', '${p.dni}')">
                            <i class="fas fa-calendar-plus mr-1"></i> Cita
                        </a>
                    </td>
                </tr>
            `;
    });
    tbody.innerHTML = html;
  }

  // Filtro reactivo en tiempo real
  if (inputFiltro) {
    inputFiltro.addEventListener("keyup", function () {
      const val = this.value.toLowerCase().trim();
      document.querySelectorAll("#tbody-asegurados tr").forEach((row) => {
        row.style.display = row.innerText.toLowerCase().includes(val)
          ? ""
          : "none";
      });
    });
  }

  if (btnRecargar) {
    btnRecargar.addEventListener("click", cargarPacientes);
  }

  // Envío del Formulario de Nuevo Asegurado con Validación Estricta (Requerimiento 1 & 2)
  if (formNuevoAsegurado) {
    formNuevoAsegurado.addEventListener("submit", async (e) => {
      e.preventDefault();

      const dni = document.getElementById("reg-dni").value.trim();
      const nombres = document.getElementById("reg-nombres").value.trim();
      const apePat = document
        .getElementById("reg-apellido-paterno")
        .value.trim();
      const apeMat = document
        .getElementById("reg-apellido-materno")
        .value.trim();
      const fechaNac = document.getElementById("reg-fechanac").value;
      const telefono = document.getElementById("reg-telefono").value.trim();
      const correo = document.getElementById("reg-correo").value.trim();
      const sexo = document.getElementById("reg-sexo")
        ? document.getElementById("reg-sexo").value
        : "Masculino";
      const grupoSanguineo = document.getElementById("reg-grupo-sanguineo")
        ? document.getElementById("reg-grupo-sanguineo").value
        : "O+";
      const tipoSeguro = document.getElementById("reg-tipo-seguro").value;
      const centro = document.getElementById("reg-centro").value;
      const direccion = document.getElementById("reg-direccion").value.trim();
      const alergias = document.getElementById("reg-alergias")
        ? document.getElementById("reg-alergias").value.trim()
        : "Ninguna conocida";
      const antecedentes = document
        .getElementById("reg-antecedentes")
        .value.trim();

      // Validaciones Obligatorias
      if (!/^\d{8}$/.test(dni)) {
        mostrarAlertaAdmision(
          "El DNI debe contener exactamente 8 dígitos numéricos.",
          "warning",
        );
        document.getElementById("reg-dni").focus();
        return;
      }
      if (!nombres || !apePat || !apeMat) {
        mostrarAlertaAdmision(
          "Por favor complete los nombres y ambos apellidos.",
          "warning",
        );
        return;
      }
      if (!fechaNac) {
        mostrarAlertaAdmision("Seleccione la fecha de nacimiento.", "warning");
        return;
      }
      if (!/^\d{9}$/.test(telefono)) {
        mostrarAlertaAdmision(
          "El teléfono celular debe contener exactamente 9 dígitos.",
          "warning",
        );
        document.getElementById("reg-telefono").focus();
        return;
      }
      if (!correo || !correo.includes("@")) {
        mostrarAlertaAdmision(
          "Ingrese un correo electrónico válido.",
          "warning",
        );
        document.getElementById("reg-correo").focus();
        return;
      }
      if (!direccion || !antecedentes) {
        mostrarAlertaAdmision(
          "La dirección y los antecedentes médicos base son obligatorios.",
          "warning",
        );
        return;
      }

      const btnSubmit = document.getElementById("btn-guardar-asegurado");
      btnSubmit.disabled = true;
      btnSubmit.innerHTML =
        '<i class="fas fa-spinner fa-spin mr-1"></i> Registrando Atómicamente en Supabase...';

      try {
        const nuevoAsegurado = await window.SupabaseAPI.registrarPaciente({
          dni: dni,
          nombres: nombres,
          apellidos: `${apePat} ${apeMat}`.trim(),
          fechaNacimiento: fechaNac,
          sexo: sexo,
          telefono: telefono,
          correo: correo,
          grupoSanguineo: grupoSanguineo,
          alergias: alergias,
          enfermedadesCronicas: antecedentes,
          tipoSeguro: tipoSeguro,
          centroAdscripcion: centro,
          direccion: direccion,
          historialMedicoBase: antecedentes,
        });

        // Insertar de inmediato en la tabla de admisión sin recargar la página (Requerimiento 1 & 2)
        const edad = calcularEdad(fechaNac);
        const nuevaFilaHtml = `
                    <tr id="row-pac-${nuevoAsegurado.dni}" class="table-success-flash">
                        <td><strong class="text-primary font-weight-bold">${nuevoAsegurado.dni}</strong> <span class="badge badge-success ml-1">NUEVO</span></td>
                        <td class="font-weight-bold text-dark">${nuevoAsegurado.nombre_completo}</td>
                        <td>${nuevoAsegurado.fecha_nacimiento} <span class="badge badge-light border ml-1">${edad} años</span></td>
                        <td><span class="badge badge-light border font-weight-bold text-dark">${nuevoAsegurado.tipo_seguro}</span></td>
                        <td class="small text-muted">${nuevoAsegurado.centro_adscripcion}</td>
                        <td>
                            <div class="font-weight-600">${nuevoAsegurado.telefono}</div>
                            <small class="text-muted">${nuevoAsegurado.correo}</small>
                        </td>
                        <td class="small text-dark font-weight-600" style="max-width: 220px;">
                            ${nuevoAsegurado.historial_medico_base}
                        </td>
                        <td><span class="badge badge-success px-2 py-1 font-weight-bold">VIGENTE (ACTIVO)</span></td>
                        <td class="text-center" style="white-space: nowrap;">
                            <button type="button" class="btn btn-xs btn-outline-info font-weight-bold mr-1" onclick="verHistoriaClinicaModal('${nuevoAsegurado.dni}', '${nuevoAsegurado.usuario_id}')">
                                <i class="fas fa-file-medical mr-1"></i> Ver Historia Clínica
                            </button>
                            <a href="../web/agendar.html" class="btn btn-xs btn-primary font-weight-bold" onclick="sessionStorage.setItem('prefill_dni', '${nuevoAsegurado.dni}')">
                                <i class="fas fa-calendar-plus mr-1"></i> Cita
                            </a>
                        </td>
                    </tr>
                `;

        // Agregar al inicio de la tabla
        if (tbody) {
          const firstRow = tbody.querySelector("tr");
          if (firstRow && firstRow.innerText.includes("No se encontraron")) {
            tbody.innerHTML = nuevaFilaHtml;
          } else {
            tbody.insertAdjacentHTML("afterbegin", nuevaFilaHtml);
          }
        }

        // Cerrar modal y limpiar formulario
        if (typeof $ !== "undefined") {
          $("#modalNuevoAsegurado").modal("hide");
        }
        formNuevoAsegurado.reset();

        mostrarAlertaAdmision(
          `✅ Asegurado ${nuevoAsegurado.nombre_completo} (DNI ${nuevoAsegurado.dni}) registrado exitosamente con vinculación atómica en Supabase e Historia Clínica abierta.`,
          "success",
        );

        // Actualizar contador
        const filas = tbody ? tbody.querySelectorAll("tr").length : 1;
        if (badgeTotal)
          badgeTotal.textContent = `${filas} asegurados registrados`;
      } catch (err) {
        console.error(err);
        mostrarAlertaAdmision(
          "Error al registrar el asegurado en Supabase.",
          "danger",
        );
      } finally {
        btnSubmit.disabled = false;
        btnSubmit.innerHTML =
          '<i class="fas fa-save mr-1"></i> Guardar y Acreditar Asegurado';
      }
    });
  }

  // Cargar pacientes iniciales
  cargarPacientes();
}

function mostrarAlertaAdmision(msg, tipo) {
  const alertBox = document.getElementById("alert-box-admision");
  if (alertBox) {
    alertBox.className = `alert alert-${tipo} alert-dismissible fade show mb-3`;
    alertBox.innerHTML = `
            <i class="fas fa-info-circle mr-2"></i> ${msg}
            <button type="button" class="close" data-dismiss="alert">&times;</button>
        `;
    alertBox.classList.remove("d-none");
  }
}

/**
 * MÓDULO 1 & 2: Abre el modal de Historia Clínica Completa (Cabecera y Detalle Cronológico)
 * Muestra indicador destacado "Primera cita médica - Sin atenciones previas" si no registra consultas.
 */
async function verHistoriaClinicaModal(dni, pacienteId = null) {
  if (typeof $ !== "undefined") {
    $("#modalHistoriaClinica").modal("show");
  }

  const nroHcEl = document.getElementById("hc-modal-numero");
  const pacEl = document.getElementById("hc-modal-paciente");
  const dniEl = document.getElementById("hc-modal-dni");
  const gsEl = document.getElementById("hc-modal-grupo-sang");
  const faEl = document.getElementById("hc-modal-fecha-apertura");
  const alEl = document.getElementById("hc-modal-alergias");
  const enfEl = document.getElementById("hc-modal-enfermedades");
  const contDetalles = document.getElementById("hc-modal-contenedor-detalles");
  const badgeTotal = document.getElementById("hc-modal-badge-total");

  if (contDetalles) {
    contDetalles.innerHTML = `
            <div class="text-center py-4 text-muted">
                <div class="spinner-border spinner-border-sm text-primary mb-2" role="status"></div>
                <p class="small mb-0">Consultando historia clínica y cronograma de atenciones...</p>
            </div>
        `;
  }

  try {
    const hcData = await window.SupabaseAPI.obtenerHistoriaClinica(
      dni,
      pacienteId,
    );
    const cab = hcData.cabecera || {};
    const pac = hcData.paciente || {};
    const detalles = hcData.detalles || [];

    // 1. Poblar Cabecera
    if (nroHcEl)
      nroHcEl.textContent = cab.numero_historia || "HC-" + (pac.dni || dni);
    if (pacEl) pacEl.textContent = pac.nombre_completo || "Asegurado Titular";
    if (dniEl) dniEl.textContent = pac.dni || dni;
    if (gsEl) {
      gsEl.textContent = cab.grupo_sanguineo || "Sin determinar";
      gsEl.className = "badge badge-danger px-2 py-1 font-weight-bold";
    }
    if (faEl)
      faEl.textContent = cab.fecha_apertura
        ? formatearFechaHora(cab.fecha_apertura)
        : "Fecha de acreditación";
    if (alEl)
      alEl.textContent = cab.alergias || "Ninguna alergia conocida registrada.";
    if (enfEl)
      enfEl.textContent =
        cab.enfermedades_cronicas ||
        pac.historial_medico_base ||
        "Sin antecedentes patológicos crónicos reportados.";

    if (badgeTotal) {
      badgeTotal.textContent = `${detalles.length} atenciones registradas`;
      badgeTotal.className =
        detalles.length > 0
          ? "badge badge-primary px-2 py-1"
          : "badge badge-secondary px-2 py-1";
    }

    // 2. Detalle Cronológico o Indicador "Primera cita médica"
    if (!contDetalles) return;

    if (hcData.esPrimeraCita || detalles.length === 0) {
      contDetalles.innerHTML = `
                <div class="alert alert-info py-4 px-4 text-center my-3 shadow-sm" style="background-color: #f0f7ff; border: 2px dashed #005BAA; border-radius: 10px;">
                    <i class="fas fa-folder-open fa-3x text-primary mb-3 d-block"></i>
                    <h5 class="font-weight-bold text-dark mb-2">Primera cita médica - Sin atenciones previas</h5>
                    <p class="text-muted mb-3 mx-auto" style="max-width: 600px;">
                        El asegurado <strong>${pac.nombre_completo || ""}</strong> (DNI: ${pac.dni || dni}) se encuentra formalmente acreditado en la Red Prestacional Lambayeque y aún no cuenta con atenciones clínicas registradas en <code>detalle_historial_clinico</code>.
                    </p>
                    <a href="../web/agendar.html" class="btn btn-sm btn-essalud-primary font-weight-bold px-3 py-2" onclick="sessionStorage.setItem('prefill_dni', '${pac.dni || dni}')">
                        <i class="fas fa-calendar-plus mr-1"></i> Programar Primera Cita Médica
                    </a>
                </div>
            `;
    } else {
      let htmlTabla = `
                <div class="table-responsive">
                    <table class="table table-hover table-sm table-custom border">
                        <thead class="bg-light">
                            <tr>
                                <th>Fecha Atención</th>
                                <th>Médico Tratante</th>
                                <th>Especialidad</th>
                                <th>Diagnóstico CIE-10</th>
                                <th>Tratamiento y Receta</th>
                                <th class="text-center">Derivación</th>
                            </tr>
                        </thead>
                        <tbody>
            `;

      detalles.forEach((d) => {
        const fStr = formatearFechaHora(d.fecha_atencion);
        const derivacionBadge = d.requiere_derivacion
          ? `<span class="badge badge-warning"><i class="fas fa-share mr-1"></i> ${d.especialidad_derivada || "Derivado"}</span>`
          : `<span class="badge badge-light border text-muted">No requerida</span>`;

        htmlTabla += `
                    <tr>
                        <td><strong class="text-primary">${fStr}</strong></td>
                        <td class="font-weight-600">${d.medico_nombre || "Dr. Médico Asignado"}</td>
                        <td><span class="badge badge-info">${d.especialidad_nombre || "Medicina General"}</span></td>
                        <td><strong class="text-dark">${d.diagnostico || "Control clínico"}</strong></td>
                        <td class="small">
                            <div class="text-dark font-weight-600">${d.tratamiento || "Indicaciones generales"}</div>
                            ${d.receta_indicaciones ? `<div class="text-muted"><i class="fas fa-pills mr-1 text-info"></i> ${d.receta_indicaciones}</div>` : ""}
                        </td>
                        <td class="text-center">${derivacionBadge}</td>
                    </tr>
                `;
      });

      htmlTabla += `
                        </tbody>
                    </table>
                </div>
            `;
      contDetalles.innerHTML = htmlTabla;
    }
  } catch (err) {
    console.error("Error al cargar historia clínica:", err);
    if (contDetalles) {
      contDetalles.innerHTML = `<div class="alert alert-danger py-2 small">Error al conectar con el servidor de historias clínicas.</div>`;
    }
  }
}
window.verHistoriaClinicaModal = verHistoriaClinicaModal;

// ============================================================================
// MÓDULO 2: DASHBOARD DINÁMICO CONECTADO A SUPABASE
// ============================================================================
function configurarDashboardEsSalud() {
  const btnActualizar = document.getElementById("btn-actualizar-dashboard");
  const tbodyCitas = document.getElementById("tbody-citas-dashboard");

  async function cargarMetricasYTabla() {
    const kpiCitasHoy = document.getElementById("kpi-citas-hoy");
    const kpiAtendidos = document.getElementById("kpi-atendidos-hoy");
    const kpiMedicos = document.getElementById("kpi-medicos-turno");
    const kpiSaturacionPct = document.getElementById("kpi-saturacion-pct");
    const badgeSemaforo = document.getElementById("badge-semaforo-nivel");
    const descSemaforo = document.getElementById("texto-semaforo-desc");
    const boxSemaforo = document.getElementById("box-semaforo-saturacion");

    try {
      // 1. Cargar métricas reales desde Supabase
      const metricas = await window.SupabaseAPI.obtenerMetricasDashboard();

      if (kpiCitasHoy) kpiCitasHoy.textContent = metricas.citasProgramadasHoy;
      if (kpiAtendidos)
        kpiAtendidos.textContent = metricas.pacientesAtendidosHoy;
      if (kpiMedicos) kpiMedicos.textContent = metricas.medicosEnTurno;
      if (kpiSaturacionPct)
        kpiSaturacionPct.textContent = `${metricas.porcentajeSaturacion}%`;

      if (badgeSemaforo && metricas.semaforo) {
        badgeSemaforo.textContent = metricas.semaforo.nivel;
        badgeSemaforo.className = `badge badge-${metricas.semaforo.color === "success" ? "light" : "light"} font-weight-bold px-2 py-1`;
      }
      if (descSemaforo && metricas.semaforo) {
        descSemaforo.textContent = metricas.semaforo.texto;
      }

      // Cambiar gradiente del semáforo visual según saturación (Verde < 40%, Amarillo 41-75%, Rojo > 75%)
      if (boxSemaforo && metricas.semaforo) {
        if (metricas.semaforo.color === "success") {
          boxSemaforo.style.background =
            "linear-gradient(135deg, #059669 0%, #10b981 100%)";
        } else if (metricas.semaforo.color === "warning") {
          boxSemaforo.style.background =
            "linear-gradient(135deg, #d97706 0%, #f59e0b 100%)";
        } else {
          boxSemaforo.style.background =
            "linear-gradient(135deg, #dc2626 0%, #ef4444 100%)";
        }
      }

      // 2. Cargar tabla en vivo con las últimas 10 citas
      const citas = await window.SupabaseAPI.obtenerUltimasCitas(10);
      listaCitasRecientes = citas;
      renderizarTablaDashboard(citas);

      // 3. Cargar reportes epidemiológicos y control de cupos
      await cargarReportesEpidemiologicos("mes");
      await cargarControlCupos();
    } catch (e) {
      console.error("Error al cargar dashboard:", e);
    }
  }

  function renderizarTablaDashboard(citas) {
    if (!tbodyCitas) return;
    if (citas.length === 0) {
      tbodyCitas.innerHTML = `<tr><td colspan="7" class="text-center text-muted py-4">No se registran citas para el día de hoy.</td></tr>`;
      return;
    }

    let html = "";
    citas.forEach((c, idx) => {
      const esEnAtencion = c.estado === "En atención";
      const esFinalizada =
        c.estado === "Atendida" ||
        c.estado === "Finalizada" ||
        c.estado === "Finalizado";

      let badgeClass = "badge-warning";
      let badgeTexto = c.estado || "Pendiente";
      if (esEnAtencion) {
        badgeClass = "badge-warning pulse-live font-weight-bold";
        badgeTexto = "En atención";
      } else if (esFinalizada) {
        badgeClass = "badge-success font-weight-bold";
        badgeTexto = "Finalizado";
      } else {
        badgeClass = "badge-secondary font-weight-bold";
        badgeTexto = "Pendiente";
      }

      const codId = c.codigo_cita
        ? `${c.codigo_cita} <span class="badge badge-light border text-muted ml-1">#${c.id}</span>`
        : `ID #${c.id}`;

      html += `
                <tr id="dash-row-${c.id}">
                    <td><strong class="text-primary font-weight-bold">${codId}</strong></td>
                    <td><span class="badge badge-info px-2 py-1 font-weight-bold">${c.turno || "T-" + String(idx + 1).padStart(2, "0")}</span></td>
                    <td>
                        <div class="font-weight-600 text-dark">${c.paciente_nombre}</div>
                        <small class="text-muted"><i class="fas fa-id-card mr-1"></i> DNI: <strong>${c.dni}</strong></small>
                    </td>
                    <td>
                        <div class="font-weight-600 text-dark">${c.medico}</div>
                        <span class="badge badge-light border text-primary font-weight-bold">${c.especialidad}</span>
                    </td>
                    <td>
                        <div><i class="far fa-clock mr-1 text-primary"></i> <strong>${c.hora}</strong></div>
                        <small class="text-muted">${c.fecha}</small>
                    </td>
                    <td><span class="badge ${badgeClass} px-2 py-1" id="badge-estado-${c.id}">${badgeTexto}</span></td>
                    <td class="text-center" style="white-space: nowrap;">
                        <button type="button" class="btn btn-xs btn-outline-warning mr-1 font-weight-bold" onclick="llamarConsultorioDashboard(${idx})" title="Llamar al Consultorio">
                            <i class="fas fa-bullhorn mr-1"></i> Llamar
                        </button>
                        <button type="button" class="btn btn-xs btn-outline-primary mr-1 font-weight-bold" onclick="verHistoriaClinicaModal('${c.dni}', '${c.paciente_id || ""}')" title="Ver Historia Clínica">
                            <i class="fas fa-file-medical mr-1"></i> H.C.
                        </button>
                        <button type="button" class="btn btn-xs btn-outline-info font-weight-bold" onclick="verDetalleCitaDashboard(${idx})" title="Ver Detalle de Cita">
                            <i class="fas fa-eye mr-1"></i> Detalle
                        </button>
                    </td>
                </tr>
            `;
    });
    tbodyCitas.innerHTML = html;
  }

  if (btnActualizar) {
    btnActualizar.addEventListener("click", cargarMetricasYTabla);
  }

  cargarMetricasYTabla();
}

/**
 * Carga el ranking de morbilidad y diagnósticos más frecuentes CIE-10
 */
async function cargarReportesEpidemiologicos(periodo = "mes") {
  const contenedor = document.getElementById(
    "contenedor-reportes-epidemiologicos",
  );
  if (!contenedor) return;

  try {
    const datos = await window.SupabaseAPI.obtenerReporteDiagnosticos(periodo);

    if (!datos || datos.length === 0) {
      contenedor.innerHTML = `<p class="text-muted small text-center py-3">No hay datos epidemiológicos disponibles para este periodo.</p>`;
      return;
    }

    let html = "";
    datos.forEach((item, index) => {
      const colores = [
        "bg-primary",
        "bg-info",
        "bg-warning",
        "bg-danger",
        "bg-secondary",
      ];
      const colorBarra = colores[index % colores.length];

      html += `
                <div class="mb-3">
                    <div class="d-flex justify-content-between align-items-center mb-1">
                        <div>
                            <span class="badge badge-dark mr-1">${item.cie10}</span>
                            <span class="font-weight-600 text-dark small">${item.diagnostico}</span>
                        </div>
                        <div class="text-right">
                            <span class="font-weight-bold text-primary mr-1">${item.casos} atenciones</span>
                            <small class="text-muted">(${item.porcentaje}%)</small>
                        </div>
                    </div>
                    <div class="progress" style="height: 9px; border-radius: 5px;">
                        <div class="progress-bar ${colorBarra}" role="progressbar" style="width: ${item.porcentaje}%;" aria-valuenow="${item.porcentaje}" aria-valuemin="0" aria-valuemax="100"></div>
                    </div>
                </div>
            `;
    });

    contenedor.innerHTML = html;
  } catch (e) {
    console.error("Error al cargar reportes epidemiológicos:", e);
    contenedor.innerHTML = `<div class="alert alert-danger py-2 small">Error al consultar datos epidemiológicos.</div>`;
  }
}

/**
 * Cambia el filtro de periodo de los reportes epidemiológicos
 */
function cambiarPeriodoReporte(periodo) {
  const btnHoy = document.getElementById("btn-filtro-hoy");
  const btnMes = document.getElementById("btn-filtro-mes");
  const btnTrimestre = document.getElementById("btn-filtro-trimestre");
  const labelActivo = document.getElementById("label-periodo-activo");

  [btnHoy, btnMes, btnTrimestre].forEach((b) => {
    if (b) {
      b.classList.remove("btn-primary", "active", "font-weight-bold");
      b.classList.add("btn-outline-primary");
    }
  });

  let textoLabel = "Este Mes";
  if (periodo === "hoy") {
    if (btnHoy) {
      btnHoy.classList.remove("btn-outline-primary");
      btnHoy.classList.add("btn-primary", "active", "font-weight-bold");
    }
    textoLabel = "Hoy";
  } else if (periodo === "trimestre") {
    if (btnTrimestre) {
      btnTrimestre.classList.remove("btn-outline-primary");
      btnTrimestre.classList.add("btn-primary", "active", "font-weight-bold");
    }
    textoLabel = "Trimestre Actual";
  } else {
    if (btnMes) {
      btnMes.classList.remove("btn-outline-primary");
      btnMes.classList.add("btn-primary", "active", "font-weight-bold");
    }
    textoLabel = "Este Mes";
  }

  if (labelActivo) labelActivo.textContent = `Periodo: ${textoLabel}`;
  cargarReportesEpidemiologicos(periodo);
}
window.cambiarPeriodoReporte = cambiarPeriodoReporte;

/**
 * Carga el widget de control asistencial de cupos y verificación de jornada mínima de 4h (Regla 4h)
 */
async function cargarControlCupos() {
  const contenedor = document.getElementById("contenedor-control-cupos");
  if (!contenedor) return;

  try {
    const turnos = [
      {
        medico: "Dra. Ana Quispe Roldán",
        especialidad: "Medicina General",
        horario: "08:00 - 12:00",
        minutos: 240,
        atendidos: 8,
        cupoMax: 20,
        consultorio: "Consultorio 104",
      },
      {
        medico: "Dr. Luis Ramos Torres",
        especialidad: "Pediatría",
        horario: "14:00 - 18:00",
        minutos: 240,
        atendidos: 6,
        cupoMax: 16,
        consultorio: "Consultorio 202",
      },
      {
        medico: "Dra. Rosa García Vega",
        especialidad: "Cardiología",
        horario: "08:00 - 12:30",
        minutos: 270,
        atendidos: 5,
        cupoMax: 15,
        consultorio: "Consultorio 105",
      },
      {
        medico: "Dr. Jorge Rojas Castillo",
        especialidad: "Traumatología",
        horario: "14:00 - 16:30",
        minutos: 150,
        atendidos: 2,
        cupoMax: 12,
        consultorio: "Consultorio 301",
      },
    ];

    // Sincronización reactiva con médicos y agendas recién registrados (CacheLocal)
    const cache = window.SupabaseAPI ? window.SupabaseAPI.CacheLocal : null;
    if (cache && cache.medicosNuevos && cache.medicosNuevos.length > 0) {
      cache.medicosNuevos.forEach((m) => {
        const nom = m.nombre_completo || `Dr(a). ${m.nombres} ${m.apellidos}`;
        const esp = m.especialidad_nombre || "Medicina General";
        turnos.unshift({
          medico: nom,
          especialidad: esp,
          horario: "08:00 - 12:00",
          minutos: 240,
          atendidos: 0,
          cupoMax: 16,
          consultorio: "Consultorio 106 - H.N. Almanzor Aguinaga",
        });
      });
    }

    let html = "";
    turnos.forEach((t) => {
      const pct = Math.round((t.atendidos / t.cupoMax) * 100);
      const esValido4h = t.minutos >= 240;
      const badge4h = esValido4h
        ? `<span class="badge badge-success px-2 py-1 font-weight-bold"><i class="fas fa-check mr-1"></i> ${t.minutos} min (&ge; 4h)</span>`
        : `<span class="badge badge-warning px-2 py-1 font-weight-bold text-dark"><i class="fas fa-exclamation-triangle mr-1"></i> ${t.minutos} min (&lt; 4h)</span>`;

      html += `
                <div class="p-2 border rounded mb-2 bg-white">
                    <div class="d-flex justify-content-between align-items-center mb-1">
                        <div>
                            <strong class="text-dark small">${t.medico}</strong>
                            <small class="text-muted d-block">${t.especialidad} &bull; ${t.horario}</small>
                        </div>
                        <div class="text-right">
                            ${badge4h}
                        </div>
                    </div>
                    <div class="d-flex justify-content-between align-items-center small text-muted mb-1">
                        <span>Ocupación de cupo: <strong>${t.atendidos} / ${t.cupoMax}</strong></span>
                        <span class="font-weight-bold text-primary">${pct}%</span>
                    </div>
                    <div class="progress" style="height: 6px;">
                        <div class="progress-bar ${pct > 80 ? "bg-danger" : pct > 50 ? "bg-warning" : "bg-success"}" style="width: ${pct}%;"></div>
                    </div>
                </div>
            `;
    });

    contenedor.innerHTML = html;
  } catch (e) {
    console.error("Error al cargar control de cupos:", e);
    contenedor.innerHTML = `<div class="alert alert-danger py-2 small">Error al evaluar cupos de agenda.</div>`;
  }
}
window.cargarControlCupos = cargarControlCupos;

/**
 * Acción rápida "Llamar a Consultorio" en el Dashboard (con voz y actualización Supabase)
 */
async function llamarConsultorioDashboard(idx) {
  if (!listaCitasRecientes || !listaCitasRecientes[idx]) return;
  const c = listaCitasRecientes[idx];

  // 1. Síntesis de voz institucional
  try {
    if ("speechSynthesis" in window) {
      const utter = new SpeechSynthesisUtterance(
        `Paciente ${c.paciente_nombre}, por favor acercarse a ${c.consultorio || "Consultorio 104"}.`,
      );
      utter.lang = "es-PE";
      utter.rate = 0.95;
      window.speechSynthesis.speak(utter);
    }
  } catch (e) {
    console.warn("SpeechSynthesis error:", e);
  }

  // 2. Actualizar estado en Supabase a 'En atención'
  await window.SupabaseAPI.actualizarEstadoCita(c.id, "En atención");
  c.estado = "En atención";

  // 3. Actualizar fila visual
  const badge = document.getElementById(`badge-estado-${c.id}`);
  if (badge) {
    badge.className = "badge badge-status badge-en-atencion pulse-live";
    badge.textContent = "En atención";
  }

  mostrarAlertaDashboard(
    `📢 Llamando a ${c.paciente_nombre} a ${c.consultorio || "Consultorio 104"}. Cita actualizada a 'En atención'.`,
    "info",
  );
}
window.llamarConsultorioDashboard = llamarConsultorioDashboard;

/**
 * Acción rápida "Ver Detalle" en el Dashboard
 */
function verDetalleCitaDashboard(idx) {
  if (!listaCitasRecientes || !listaCitasRecientes[idx]) return;
  const c = listaCitasRecientes[idx];

  document.getElementById("det-codigo").textContent = c.codigo_cita;
  document.getElementById("det-estado").innerHTML =
    `<span class="badge badge-status badge-pendiente">${c.estado}</span>`;
  document.getElementById("det-paciente").textContent = c.paciente_nombre;
  document.getElementById("det-dni").textContent = c.dni;
  document.getElementById("det-telefono").textContent =
    c.telefono || "999999999";
  document.getElementById("det-especialidad").textContent = c.especialidad;
  document.getElementById("det-medico").textContent = c.medico;
  document.getElementById("det-fecha-hora").textContent =
    `${c.fecha} a las ${c.hora}`;
  document.getElementById("det-consultorio").textContent =
    c.consultorio || "Hospital Nacional Almanzor Aguinaga";
  document.getElementById("det-motivo").textContent =
    c.motivo || "Consulta médica ambulatoria";
  document.getElementById("det-antecedentes").textContent =
    c.antecedentes || "Sin antecedentes registrados";

  if (typeof $ !== "undefined") {
    $("#modalDetalleCita").modal("show");
  }
}
window.verDetalleCitaDashboard = verDetalleCitaDashboard;

function mostrarAlertaDashboard(msg, tipo) {
  const alertBox = document.getElementById("alert-dashboard");
  if (alertBox) {
    alertBox.className = `alert alert-${tipo} alert-dismissible fade show mb-3`;
    alertBox.innerHTML = `
            <i class="fas fa-info-circle mr-2"></i> ${msg}
            <button type="button" class="close" data-dismiss="alert">&times;</button>
        `;
    alertBox.classList.remove("d-none");
  }
}

// ============================================================================
// MÓDULO 4: AGENDAMIENTO WEB CON CALENDARIO ESTÉTICO (agendar.html)
// ============================================================================
function configurarFlujoEsSalud() {
  let pasoActual = 1;
  let datosAsegurado = null;
  let horarioSeleccionado = null;

  const btnVerificarDni = document.getElementById("btn-verificar-dni");
  const btnPaso1Siguiente = document.getElementById("btn-paso1-siguiente");
  const btnPaso2Atras = document.getElementById("btn-paso2-atras");
  const btnPaso2Siguiente = document.getElementById("btn-paso2-siguiente");
  const btnPaso3Atras = document.getElementById("btn-paso3-atras");
  const btnConfirmarCita = document.getElementById(
    "btn-confirmar-cita-essalud",
  );

  const inputDni = document.getElementById("asegurado-dni");
  const selectCentro = document.getElementById("select-centro-asistencial");
  const selectEspecialidad = document.getElementById(
    "select-especialidad-essalud",
  );
  const inputFechaCita = document.getElementById("input-fecha-cita-essalud");
  const contenedorHorarios = document.getElementById(
    "contenedor-horarios-essalud",
  );
  const formRegistroRapido = document.getElementById("form-registro-rapido");

  // Configurar fechas en el selector con fecha local de hoy
  if (inputFechaCita) {
    const hoyIso = (typeof window.getFechaLocalISO === 'function') ? window.getFechaLocalISO() : new Date().toISOString().split('T')[0];
    inputFechaCita.min = hoyIso;
    inputFechaCita.value = hoyIso;
  }

  // Revisar si venía con prefill_dni desde admision o index
  const prefill = sessionStorage.getItem("prefill_dni");
  if (prefill && inputDni) {
    inputDni.value = prefill;
    sessionStorage.removeItem("prefill_dni");
    setTimeout(() => {
      if (btnVerificarDni) btnVerificarDni.click();
    }, 300);
  }

  // PASO 1: Verificación de Identidad por DNI y Fecha de Nacimiento
  async function verificarDniAsegurado() {
    const dni = inputDni.value.trim();
    const inputFechaNac = document.getElementById("asegurado-fechanac");
    const fechaNac = inputFechaNac ? inputFechaNac.value : "";

    if (dni.length < 8) {
      mostrarAlerta(
        "Por favor ingrese un número de DNI válido de 8 dígitos.",
        "warning",
      );
      inputDni.focus();
      return;
    }

    if (!fechaNac) {
      mostrarAlerta(
        "Por favor ingrese su fecha de nacimiento registrada para validar su identidad.",
        "warning",
      );
      if (inputFechaNac) inputFechaNac.focus();
      return;
    }

    const cardResumen = document.getElementById("card-acreditacion-resumen");
    const cardNoEncontrado = document.getElementById("card-dni-no-encontrado");

    btnVerificarDni.disabled = true;
    btnVerificarDni.innerHTML =
      '<i class="fas fa-spinner fa-spin mr-1"></i> Validando Identidad...';

    try {
      const paciente = await window.SupabaseAPI.buscarPacientePorDni(dni);

      if (paciente) {
        // Validación de coincidencia de fecha de nacimiento si está registrada en el padrón
        if (paciente.fecha_nacimiento && fechaNac) {
          const fnReg = paciente.fecha_nacimiento.trim();
          const fnIng = fechaNac.trim();
          if (fnReg !== fnIng && fnReg.substring(0, 10) !== fnIng.substring(0, 10)) {
            mostrarAlerta(
              `La fecha de nacimiento ingresada no coincide con los registros del titular DNI ${dni}.`,
              "warning",
            );
            if (cardResumen) cardResumen.classList.add("d-none");
            if (btnPaso1Siguiente) btnPaso1Siguiente.disabled = true;
            return;
          }
        }

        datosAsegurado = paciente;
        if (cardResumen) {
          cardResumen.classList.remove("d-none");
          document.getElementById("acred-nombre").textContent =
            paciente.nombre_completo;
          document.getElementById("acred-dni").textContent = paciente.dni;
          document.getElementById("acred-telefono").textContent =
            paciente.telefono || "No registrado";
          const elAcredGs = document.getElementById("acred-grupo-sang");
          if (elAcredGs) {
            elAcredGs.textContent = paciente.grupo_sanguineo || "O+";
          }
          document.getElementById("acred-seguro").textContent =
            paciente.tipo_seguro || "+SEGURO (Regular Titular)";
          document.getElementById("acred-centro").textContent =
            paciente.centro_adscripcion ||
            "Hospital Nacional Almanzor Aguinaga Asenjo";
          document.getElementById("acred-antecedentes").textContent =
            paciente.antecedentes ||
            paciente.historial_medico_base ||
            "Ninguno";
        }
        if (cardNoEncontrado) cardNoEncontrado.classList.add("d-none");
        if (btnPaso1Siguiente) btnPaso1Siguiente.disabled = false;

        mostrarAlerta(
          `Identidad confirmada: ${paciente.nombre_completo}. Acreditación vigente en EsSalud Lambayeque.`,
          "success",
        );
      } else {
        datosAsegurado = null;
        if (cardResumen) cardResumen.classList.add("d-none");
        if (cardNoEncontrado) cardNoEncontrado.classList.remove("d-none");
        if (btnPaso1Siguiente) btnPaso1Siguiente.disabled = true;

        // Pasar DNI al modal rápido
        const rapDni = document.getElementById("rapido-dni");
        if (rapDni) rapDni.value = dni;
        const rapFn = document.getElementById("rapido-fechanac");
        if (rapFn && fechaNac) rapFn.value = fechaNac;

        mostrarAlerta(
          `El DNI ${dni} no se encuentra registrado en el padrón. Puede acreditarse a continuación.`,
          "warning",
        );
      }
    } catch (e) {
      console.error(e);
      mostrarAlerta("Error al consultar el padrón de asegurados.", "danger");
    } finally {
      btnVerificarDni.disabled = false;
      btnVerificarDni.innerHTML =
        '<i class="fas fa-search mr-1"></i> Consultar Acreditación';
    }
  }

  if (btnVerificarDni) {
    btnVerificarDni.addEventListener("click", verificarDniAsegurado);
  }
  if (inputDni) {
    inputDni.addEventListener("keypress", (e) => {
      if (e.key === "Enter") {
        e.preventDefault();
        verificarDniAsegurado();
      }
    });
  }

  // Modal de Registro Rápido si no existe
  if (formRegistroRapido) {
    formRegistroRapido.addEventListener("submit", async (e) => {
      e.preventDefault();
      const d = document.getElementById("rapido-dni").value.trim();
      const nom = document.getElementById("rapido-nombres").value.trim();
      const ape = document.getElementById("rapido-apellidos").value.trim();
      const tel = document.getElementById("rapido-telefono").value.trim();
      const fn = document.getElementById("rapido-fechanac").value;
      const cor = document.getElementById("rapido-correo").value.trim();

      const nuevo = await window.SupabaseAPI.registrarPaciente({
        dni: d,
        nombres: nom,
        apellidos: ape,
        fechaNacimiento: fn,
        telefono: tel,
        correo: cor || `paciente_${d}@essalud.gob.pe`,
        tipoSeguro: "+SEGURO (Regular Titular)",
        centroAdscripcion: "Hospital Nacional Almanzor Aguinaga Asenjo",
        direccion: "Chiclayo",
        historialMedicoBase: "Asegurado registrado vía portal web.",
      });

      if (typeof $ !== "undefined") {
        $("#modalRegistroRapido").modal("hide");
      }

      inputDni.value = nuevo.dni;
      verificarDniAsegurado();
    });
  }

  if (btnPaso1Siguiente) {
    btnPaso1Siguiente.addEventListener("click", () => {
      if (!datosAsegurado) {
        mostrarAlerta(
          "Debe validar primero la identidad del asegurado.",
          "warning",
        );
        return;
      }
      cambiarPaso(2);
      cargarHorariosEsSalud();
    });
  }

  // PASO 2: Calendario y Horas Libres
  if (btnPaso2Atras) {
    btnPaso2Atras.addEventListener("click", () => cambiarPaso(1));
  }
  if (btnPaso2Siguiente) {
    btnPaso2Siguiente.addEventListener("click", () => {
      if (!horarioSeleccionado) {
        mostrarAlerta(
          "Por favor seleccione una hora libre del horario.",
          "warning",
        );
        return;
      }
      prepararResumenPaso3();
      cambiarPaso(3);
    });
  }

  if (selectEspecialidad) {
    selectEspecialidad.addEventListener("change", () => {
      horarioSeleccionado = null;
      if (btnPaso2Siguiente) btnPaso2Siguiente.disabled = true;
      cargarHorariosEsSalud();
    });
  }

  if (inputFechaCita) {
    inputFechaCita.addEventListener("change", () => {
      horarioSeleccionado = null;
      if (btnPaso2Siguiente) btnPaso2Siguiente.disabled = true;
      cargarHorariosEsSalud();
    });
  }

  if (selectCentro) {
    selectCentro.addEventListener("change", () => {
      horarioSeleccionado = null;
      if (btnPaso2Siguiente) btnPaso2Siguiente.disabled = true;
      cargarHorariosEsSalud();
    });
  }

  async function cargarHorariosEsSalud() {
    if (!contenedorHorarios) return;

    contenedorHorarios.innerHTML = `
            <div class="col-12 text-center py-4">
                <div class="spinner-border text-primary" role="status"></div>
                <p class="text-muted mt-2">Filtrando horas libres para la fecha seleccionada en Supabase...</p>
            </div>
        `;

    try {
      const fecha = inputFechaCita.value;
      const espId = selectEspecialidad.value;
      const centroId = selectCentro ? selectCentro.value : 1;

      const horarios = await window.SupabaseAPI.obtenerHorariosDisponibles(
        espId,
        fecha,
        centroId,
      );

      if (!horarios || horarios.length === 0) {
        contenedorHorarios.innerHTML = `
                    <div class="col-12 text-center py-4 text-muted bg-white rounded border">
                        <i class="fas fa-calendar-times fa-3x mb-3 text-secondary"></i>
                        <h5>No se encontraron cupos disponibles para la fecha (${fecha})</h5>
                        <p class="small mb-0">Seleccione otra fecha en el calendario interactivo o cambie la especialidad médica.</p>
                    </div>
                `;
        if (btnPaso2Siguiente) btnPaso2Siguiente.disabled = true;
        return;
      }

      let html = "";
      horarios.forEach((h) => {
        const duracion = h.duracion_minutos || 240;
        const esValido4h = duracion >= 240;
        const badgeDuracion = esValido4h
          ? `<span class="badge badge-success px-2 py-1 font-weight-bold">${duracion} min (&ge; 4h)</span>`
          : `<span class="badge badge-warning px-2 py-1 font-weight-bold text-dark"><i class="fas fa-exclamation-triangle mr-1"></i> ${duracion} min (&lt; 4h)</span>`;
        const atendidos = h.pacientes_atendidos || 0;
        const maxCupo = h.cupo_maximo || 15;
        const libres =
          h.cupos_libres !== undefined ? h.cupos_libres : maxCupo - atendidos;

        html += `
                    <div class="col-md-6 mb-3">
                        <div class="slot-btn" data-agenda-id="${h.id_agenda}" data-hora-ini="${h.hora_inicio}" data-hora-fin="${h.hora_fin}" data-medico="${h.medico_nombre}" data-cmp="${h.cmp}" data-consultorio="${h.consultorio}" data-especialidad="${h.especialidad}">
                            <div class="d-flex justify-content-between align-items-center mb-1">
                                <span class="font-weight-bold text-primary h6 mb-0">
                                    <i class="far fa-clock mr-1"></i> ${h.hora_inicio} - ${h.hora_fin}
                                </span>
                                ${badgeDuracion}
                            </div>
                            <div class="font-weight-600 text-dark">${h.medico_nombre}</div>
                            <div class="small text-muted mb-1"><i class="fas fa-id-badge mr-1"></i> ${h.cmp} &bull; ${h.especialidad}</div>
                            <div class="d-flex justify-content-between align-items-center text-muted small border-top pt-1 mt-1">
                                <span><i class="fas fa-hospital mr-1 text-info"></i> ${h.consultorio}</span>
                                <span class="badge badge-light border text-dark font-weight-bold">
                                    Cupos: ${atendidos}/${maxCupo} (Libres: ${libres})
                                </span>
                            </div>
                        </div>
                    </div>
                `;
      });

      contenedorHorarios.innerHTML = html;

      document.querySelectorAll(".slot-btn").forEach((btn) => {
        btn.addEventListener("click", function () {
          document
            .querySelectorAll(".slot-btn")
            .forEach((b) => b.classList.remove("selected"));
          this.classList.add("selected");
          horarioSeleccionado = {
            idAgenda: this.dataset.agendaId,
            hora: this.dataset.horaIni,
            horaFin: this.dataset.horaFin,
            medico: this.dataset.medico,
            cmp: this.dataset.cmp,
            consultorio: this.dataset.consultorio,
            especialidad: this.dataset.especialidad,
            fecha: inputFechaCita.value,
          };
          if (btnPaso2Siguiente) {
            btnPaso2Siguiente.disabled = false;
          }
        });
      });
    } catch (e) {
      console.error(e);
      contenedorHorarios.innerHTML = `<div class="col-12 alert alert-danger">Error al consultar la programación de citas médicas.</div>`;
    }
  }

  // PASO 3: Resumen Visual Previo y Confirmación
  function prepararResumenPaso3() {
    if (!datosAsegurado || !horarioSeleccionado) return;

    const centroTexto = selectCentro
      ? selectCentro.options[selectCentro.selectedIndex].text
      : "Hospital Nacional Almanzor Aguinaga Asenjo";
    const espTexto = selectEspecialidad
      ? selectEspecialidad.options[selectEspecialidad.selectedIndex].text
      : horarioSeleccionado.especialidad;

    document.getElementById("resumen-paciente").textContent =
      datosAsegurado.nombre_completo;
    document.getElementById("resumen-dni").textContent = datosAsegurado.dni;
    document.getElementById("resumen-telefono").textContent =
      datosAsegurado.telefono || "999999999";
    document.getElementById("resumen-centro").textContent = centroTexto;
    document.getElementById("resumen-especialidad").textContent = espTexto;
    document.getElementById("resumen-medico").textContent =
      horarioSeleccionado.medico;
    document.getElementById("resumen-cmp").textContent = horarioSeleccionado.cmp
      ? `Colegiatura: ${horarioSeleccionado.cmp}`
      : "";
    document.getElementById("resumen-fecha").textContent = formatearFecha(
      horarioSeleccionado.fecha,
    );
    document.getElementById("resumen-horario").textContent =
      `${horarioSeleccionado.hora} - ${horarioSeleccionado.horaFin}`;
    document.getElementById("resumen-consultorio").textContent =
      horarioSeleccionado.consultorio;
  }

  if (btnPaso3Atras) {
    btnPaso3Atras.addEventListener("click", () => cambiarPaso(2));
  }

  if (btnConfirmarCita) {
    btnConfirmarCita.addEventListener("click", async () => {
      if (!horarioSeleccionado || !datosAsegurado) {
        mostrarAlerta(
          "Información incompleta para confirmar la cita.",
          "warning",
        );
        return;
      }

      btnConfirmarCita.disabled = true;
      btnConfirmarCita.innerHTML =
        '<i class="fas fa-spinner fa-spin mr-2"></i> Reservando Cupo en Supabase...';

      try {
        const centroTexto = selectCentro
          ? selectCentro.options[selectCentro.selectedIndex].text
          : "Hospital Nacional Almanzor Aguinaga Asenjo";
        const espTexto = selectEspecialidad
          ? selectEspecialidad.options[selectEspecialidad.selectedIndex].text
          : horarioSeleccionado.especialidad;

        const res = await window.SupabaseAPI.guardarCitaWeb({
          pacienteId: datosAsegurado.usuario_id || datosAsegurado.id_paciente,
          pacienteNombre: datosAsegurado.nombre_completo,
          dni: datosAsegurado.dni,
          telefono: datosAsegurado.telefono,
          correo: datosAsegurado.correo,
          antecedentes:
            datosAsegurado.antecedentes || datosAsegurado.historial_medico_base,
          idAgenda: horarioSeleccionado.idAgenda,
          medico: horarioSeleccionado.medico,
          medicoId: horarioSeleccionado.id_medico,
          especialidad: espTexto,
          centro: centroTexto,
          consultorio: horarioSeleccionado.consultorio,
          fecha: horarioSeleccionado.fecha,
          hora: horarioSeleccionado.hora,
          motivo: "Consulta médica ambulatoria solicitada vía Web",
        });

        // Poblar Ticket Digital Oficial EsSalud
        document.getElementById("ticket-codigo").textContent = res.codigoCita;
        document.getElementById("ticket-turno").textContent = res.turno;
        document.getElementById("ticket-eta").textContent = res.eta;
        document.getElementById("ticket-estado").textContent =
          res.estado.toUpperCase();

        document.getElementById("ticket-paciente").textContent =
          datosAsegurado.nombre_completo;
        document.getElementById("ticket-dni").textContent = datosAsegurado.dni;
        document.getElementById("ticket-centro").textContent = centroTexto;
        document.getElementById("ticket-especialidad").textContent = espTexto;
        document.getElementById("ticket-medico").textContent =
          horarioSeleccionado.medico;
        document.getElementById("ticket-fecha-hora").textContent =
          `${horarioSeleccionado.fecha} a las ${horarioSeleccionado.hora}`;
        document.getElementById("ticket-consultorio").textContent =
          horarioSeleccionado.consultorio;

        const imgQr = document.getElementById("ticket-qr-img");
        if (imgQr) {
          imgQr.src = `https://api.qrserver.com/v1/create-qr-code/?size=140x140&data=ESSALUD-CHICLAYO-${res.codigoCita}-${datosAsegurado.dni}`;
        }

        if (typeof $ !== "undefined") {
          $("#modalTicketEsSalud").modal("show");
        }

        mostrarAlerta(
          `¡Cita médica confirmada con éxito! Código: ${res.codigoCita}. Turno: ${res.turno}`,
          "success",
        );
      } catch (err) {
        console.error(err);
        mostrarAlerta(
          "Ocurrió un error al confirmar la cita en el sistema.",
          "danger",
        );
      } finally {
        btnConfirmarCita.disabled = false;
        btnConfirmarCita.innerHTML =
          '<i class="fas fa-check-circle mr-2"></i> Confirmar Cita y Emitir Pase Digital';
      }
    });
  }

  function cambiarPaso(paso) {
    pasoActual = paso;
    document.querySelectorAll(".wizard-step").forEach((el, idx) => {
      el.classList.remove("active", "completed");
      if (idx + 1 < paso) el.classList.add("completed");
      if (idx + 1 === paso) el.classList.add("active");
    });

    document
      .querySelectorAll(".step-content")
      .forEach((el) => el.classList.add("d-none"));
    const activeContent = document.getElementById(`paso-${paso}-content`);
    if (activeContent) activeContent.classList.remove("d-none");
    window.scrollTo({ top: 120, behavior: "smooth" });
  }
}

function formatearFecha(fechaStr) {
  if (!fechaStr) return "";
  try {
    const partes = fechaStr.split("-");
    const fecha = new Date(
      parseInt(partes[0]),
      parseInt(partes[1]) - 1,
      parseInt(partes[2]),
    );
    const opciones = {
      weekday: "long",
      year: "numeric",
      month: "long",
      day: "numeric",
    };
    const fFormateada = fecha.toLocaleDateString("es-PE", opciones);
    return fFormateada.charAt(0).toUpperCase() + fFormateada.slice(1);
  } catch (e) {
    return fechaStr;
  }
}

function calcularEdad(fechaNacStr) {
  if (!fechaNacStr) return 30;
  try {
    const fechaNac = new Date(fechaNacStr);
    const hoy = new Date();
    let edad = hoy.getFullYear() - fechaNac.getFullYear();
    const m = hoy.getMonth() - fechaNac.getMonth();
    if (m < 0 || (m === 0 && hoy.getDate() < fechaNac.getDate())) {
      edad--;
    }
    return edad;
  } catch (e) {
    return 30;
  }
}

function mostrarAlerta(msg, tipo) {
  const alertBox = document.getElementById("alert-box-essalud");
  if (alertBox) {
    alertBox.className = `alert alert-${tipo} alert-dismissible fade show`;
    alertBox.innerHTML = `
            <i class="fas fa-info-circle mr-2"></i> ${msg}
            <button type="button" class="close" data-dismiss="alert">&times;</button>
        `;
    alertBox.classList.remove("d-none");
  }
}

// ============================================================================
// LOGIN ADMINISTRATIVO
// ============================================================================
function configurarLoginEsSalud() {
  const formLogin = document.getElementById("form-login-essalud");
  const inputCaptcha = document.getElementById("input-captcha");
  const captchaValor = document.getElementById("valor-captcha");

  function regenerarCaptcha() {
    if (!captchaValor) return;
    const chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    let code = "";
    for (let i = 0; i < 5; i++) {
      code += chars.charAt(Math.floor(Math.random() * chars.length));
    }
    captchaValor.textContent = code;
  }

  regenerarCaptcha();
  const btnRefrescarCaptcha = document.getElementById("btn-refresh-captcha");
  if (btnRefrescarCaptcha) {
    btnRefrescarCaptcha.addEventListener("click", regenerarCaptcha);
  }

  if (formLogin) {
    formLogin.addEventListener("submit", (e) => {
      e.preventDefault();
      const correo = document.getElementById("login-correo").value.trim();
      const pass = document.getElementById("login-password").value;
      const captchaIngresado = inputCaptcha
        ? inputCaptcha.value.trim().toUpperCase()
        : "";

      if (
        captchaValor &&
        captchaIngresado !== captchaValor.textContent.trim()
      ) {
        mostrarAlertaLogin(
          "El código de seguridad (Captcha) es incorrecto.",
          "danger",
        );
        regenerarCaptcha();
        return;
      }

      if (
        (correo.includes("@essalud.gob.pe") ||
          correo === "admin" ||
          correo === "medico") &&
        pass.length >= 4
      ) {
        mostrarAlertaLogin(
          "¡Autenticación exitosa! Ingresando al Sistema de la Red Lambayeque...",
          "success",
        );
        setTimeout(() => {
          if (correo.includes("medico") || correo.includes("juan.perez")) {
            window.location.href = "consulta-medica.html";
          } else {
            window.location.href = "dashboard.html";
          }
        }, 800);
      } else {
        mostrarAlertaLogin(
          "Credenciales institucionales incorrectas. Pruebe con admin@essalud.gob.pe / admin123",
          "danger",
        );
      }
    });
  }
}

function mostrarAlertaLogin(msg, tipo) {
  const alertBox = document.getElementById("alert-login");
  if (alertBox) {
    alertBox.className = `alert alert-${tipo} py-2 small`;
    alertBox.textContent = msg;
    alertBox.classList.remove("d-none");
  }
}

// ============================================================================
// GESTIÓN Y ALTA DE PERSONAL MÉDICO (Cuerpo Médico - Red Lambayeque)
// ============================================================================
function configurarModuloMedicosEsSalud() {
  const tbody = document.getElementById("tbody-medicos");
  const badgeTotal = document.getElementById("badge-total-medicos");
  const kpiTotal = document.getElementById("kpi-total-medicos");
  const kpiEspecialidades = document.getElementById(
    "kpi-especialidades-cubiertas",
  );
  const inputFiltro = document.getElementById("filtro-medico-texto");
  const btnRecargar = document.getElementById("btn-recargar-medicos");
  const formNuevoMedico = document.getElementById("form-nuevo-medico");
  const selectEspecialidad = document.getElementById("reg-med-especialidad");
  const alertBox = document.getElementById("alert-box-medicos");

  let medicosGlobales = [];

  // 1. Cargar combo de especialidades médicas
  async function cargarEspecialidadesCombo() {
    if (!selectEspecialidad) return;
    try {
      const espList = await SupabaseAPI.obtenerEspecialidades();
      selectEspecialidad.innerHTML =
        '<option value="">-- Seleccione Especialidad --</option>' +
        espList
          .map((e) => `<option value="${e.id}">${e.nombre}</option>`)
          .join("");
    } catch (e) {
      console.error("Error al cargar especialidades:", e);
    }
  }

  // 2. Cargar tabla de médicos
  async function cargarMedicos() {
    if (!tbody) return;
    tbody.innerHTML = `
            <tr>
                <td colspan="7" class="text-center py-4 text-muted">
                    <i class="fas fa-spinner fa-spin mr-2"></i> Consultando cuerpo médico en Supabase...
                </td>
            </tr>
        `;

    try {
      medicosGlobales = await SupabaseAPI.obtenerMedicos();
      renderizarTablaMedicos(medicosGlobales);
    } catch (err) {
      console.error("Error al obtener médicos:", err);
      tbody.innerHTML = `
                <tr>
                    <td colspan="7" class="text-center py-4 text-danger">
                        <i class="fas fa-exclamation-triangle mr-2"></i> No se pudo cargar el personal médico.
                    </td>
                </tr>
            `;
    }
  }

  function renderizarTablaMedicos(lista) {
    if (!tbody) return;
    if (!lista || lista.length === 0) {
      tbody.innerHTML = `
                <tr>
                    <td colspan="7" class="text-center py-4 text-muted">
                        <i class="fas fa-user-slash mr-2"></i> No se encontraron médicos registrados con ese criterio.
                    </td>
                </tr>
            `;
      if (badgeTotal) badgeTotal.textContent = "0 Médicos";
      return;
    }

    if (badgeTotal)
      badgeTotal.textContent = `${lista.length} Médicos Registrados`;
    if (kpiTotal) kpiTotal.textContent = lista.length;
    if (kpiEspecialidades) {
      const espSet = new Set(
        lista.map((m) => m.especialidad_id || m.especialidad_nombre),
      );
      kpiEspecialidades.textContent = espSet.size;
    }

    tbody.innerHTML = lista
      .map((m) => {
        const nomCompleto =
          m.nombre_completo ||
          `Dr. ${m.nombres || ""} ${m.apellidos || ""}`.trim();
        const cmp = m.cmp || m.numero_colegiatura || "CMP-Pendiente";
        const esp = m.especialidad_nombre || "Medicina General";
        const correo = m.correo || "medico@essalud.gob.pe";
        const tel = m.telefono || "979000000";
        const activo = m.estado_activo !== false;

        return `
                <tr>
                    <td>
                        <div class="d-flex align-items-center">
                            <div class="rounded-circle bg-primary text-white d-flex align-items-center justify-content-center mr-2" style="width: 34px; height: 34px; font-size: 0.85rem; font-weight: bold;">
                                <i class="fas fa-user-md"></i>
                            </div>
                            <div>
                                <span class="font-weight-bold text-dark d-block">${nomCompleto}</span>
                                <small class="text-muted"><i class="fas fa-hospital-alt mr-1"></i>H.N. Almanzor Aguinaga</small>
                            </div>
                        </div>
                    </td>
                    <td>
                        <span class="badge badge-info px-2 py-1 font-weight-bold" style="font-size: 0.85rem;">
                            <i class="fas fa-id-badge mr-1"></i>${cmp}
                        </span>
                    </td>
                    <td>
                        <span class="badge badge-primary px-2 py-1" style="background-color: #005BAA;">
                            ${esp}
                        </span>
                    </td>
                    <td>
                        <code>${correo}</code>
                    </td>
                    <td>
                        <i class="fas fa-phone-alt text-muted mr-1"></i>${tel}
                    </td>
                    <td>
                        ${
                          activo
                            ? '<span class="badge badge-success px-2 py-1"><i class="fas fa-check-circle mr-1"></i> ACTIVO</span>'
                            : '<span class="badge badge-secondary px-2 py-1"><i class="fas fa-pause mr-1"></i> INACTIVO</span>'
                        }
                    </td>
                    <td>
                        <a href="agendas.html" class="btn btn-xs btn-outline-primary mr-1" title="Programar Turnos">
                            <i class="fas fa-calendar-plus mr-1"></i> Turnos
                        </a>
                        <button class="btn btn-xs btn-outline-info" title="Ver Ficha Profesional" onclick="mostrarToastEsSalud('Dr(a). ${nomCompleto} | Colegiatura: ${cmp} | Especialidad: ${esp} | Correo: ${correo}', 'info')">
                            <i class="fas fa-eye"></i> Perfil
                        </button>
                    </td>
                </tr>
            `;
      })
      .join("");
  }

  // Filtro interactivo en tiempo real
  if (inputFiltro) {
    inputFiltro.addEventListener("input", () => {
      const query = inputFiltro.value.toLowerCase().trim();
      if (!query) {
        renderizarTablaMedicos(medicosGlobales);
        return;
      }
      const filtrados = medicosGlobales.filter((m) => {
        const nom = (m.nombre_completo || "").toLowerCase();
        const cmp = (m.cmp || "").toLowerCase();
        const esp = (m.especialidad_nombre || "").toLowerCase();
        const cor = (m.correo || "").toLowerCase();
        const tel = (m.telefono || "").toLowerCase();
        return (
          nom.includes(query) ||
          cmp.includes(query) ||
          esp.includes(query) ||
          cor.includes(query) ||
          tel.includes(query)
        );
      });
      renderizarTablaMedicos(filtrados);
    });
  }

  if (btnRecargar) {
    btnRecargar.addEventListener("click", () => {
      cargarMedicos();
    });
  }

  // Autogenerar correo institucional al tipear nombres y apellidos
  const inputNom = document.getElementById("reg-med-nombres");
  const inputApe = document.getElementById("reg-med-apellidos");
  const inputCorreo = document.getElementById("reg-med-correo");

  function sugerirCorreo() {
    if (!inputCorreo || inputCorreo.dataset.customized === "true") return;
    const nom = (inputNom?.value || "")
      .trim()
      .split(" ")[0]
      .toLowerCase()
      .replace(/[^a-z]/g, "");
    const ape = (inputApe?.value || "")
      .trim()
      .split(" ")[0]
      .toLowerCase()
      .replace(/[^a-z]/g, "");
    if (nom && ape) {
      inputCorreo.value = `${nom.charAt(0)}${ape}@essalud.gob.pe`;
    }
  }

  if (inputNom) inputNom.addEventListener("input", sugerirCorreo);
  if (inputApe) inputApe.addEventListener("input", sugerirCorreo);
  if (inputCorreo) {
    inputCorreo.addEventListener("input", () => {
      inputCorreo.dataset.customized = "true";
    });
  }

  // Envío del Formulario + Nuevo Médico
  if (formNuevoMedico) {
    formNuevoMedico.addEventListener("submit", async (e) => {
      e.preventDefault();

      const nombres = inputNom ? inputNom.value.trim() : "";
      const apellidos = inputApe ? inputApe.value.trim() : "";
      let cmp = document.getElementById("reg-med-cmp")?.value.trim() || "";
      const especialidadId = selectEspecialidad ? selectEspecialidad.value : "";
      const especialidadNombre =
        selectEspecialidad?.options[selectEspecialidad.selectedIndex]?.text ||
        "Medicina General";
      const correo = inputCorreo ? inputCorreo.value.trim().toLowerCase() : "";
      const telefono =
        document.getElementById("reg-med-telefono")?.value.trim() || "";
      const password =
        document.getElementById("reg-med-password")?.value.trim() ||
        "Medico2026!";

      if (!nombres || !apellidos) {
        mostrarAlertaMedicos(
          "Debe ingresar los nombres y apellidos completos del médico.",
          "danger",
        );
        return;
      }
      if (!cmp) {
        mostrarAlertaMedicos(
          "El número de Colegiatura (CMP) es obligatorio.",
          "danger",
        );
        return;
      }
      if (!especialidadId) {
        mostrarAlertaMedicos(
          "Debe seleccionar una especialidad médica.",
          "danger",
        );
        return;
      }
      if (!correo || !correo.includes("@")) {
        mostrarAlertaMedicos(
          "Debe ingresar un correo institucional válido.",
          "danger",
        );
        return;
      }

      const btnSubmit = document.getElementById("btn-guardar-medico");
      if (btnSubmit) {
        btnSubmit.disabled = true;
        btnSubmit.innerHTML =
          '<i class="fas fa-spinner fa-spin mr-1"></i> Registrando en Supabase...';
      }

      try {
        const nuevoDoc = await SupabaseAPI.registrarMedico({
          nombres: nombres,
          apellidos: apellidos,
          cmp: cmp,
          especialidadId: parseInt(especialidadId, 10),
          especialidadNombre: especialidadNombre,
          correo: correo,
          telefono: telefono,
          password: password,
        });

        if (typeof $ !== "undefined" && $("#modalNuevoMedico").length) {
          $("#modalNuevoMedico").modal("hide");
        }

        formNuevoMedico.reset();
        if (inputCorreo) inputCorreo.dataset.customized = "false";

        mostrarAlertaMedicos(
          `¡Médico registrado exitosamente! Dr(a). ${nombres} ${apellidos} (${nuevoDoc.cmp}) ha sido dado de alta y habilitado para consulta externa.`,
          "success",
        );

        await cargarMedicos();
      } catch (err) {
        console.error("Error al registrar médico:", err);
        mostrarAlertaMedicos(
          "Error al guardar médico: " + (err.message || err),
          "danger",
        );
      } finally {
        if (btnSubmit) {
          btnSubmit.disabled = false;
          btnSubmit.innerHTML =
            '<i class="fas fa-save mr-1"></i> Guardar y Habilitar Médico';
        }
      }
    });
  }

  function mostrarAlertaMedicos(msg, tipo) {
    if (!alertBox) return;
    alertBox.className = `alert alert-${tipo} alert-dismissible fade show`;
    alertBox.innerHTML = `
            <i class="fas ${tipo === "success" ? "fa-check-circle" : "fa-exclamation-triangle"} mr-2"></i> ${msg}
            <button type="button" class="close" data-dismiss="alert">&times;</button>
        `;
    alertBox.classList.remove("d-none");
    window.scrollTo({ top: 0, behavior: "smooth" });
  }

  // Inicialización del módulo
  cargarEspecialidadesCombo();
  cargarMedicos();
}

// ============================================================================
// MÓDULO PROGRAMACIÓN DE AGENDAS MÉDICAS (Sincronización y Habilitación de Cupos)
// ============================================================================
async function configurarModuloAgendasEsSalud() {
  const selectMedico =
    document.getElementById("selectMedico") ||
    document.getElementById("select-medico-agenda");
  const tbodyAgendas = document.getElementById("tbody-agendas");
  const filtroCentro = document.getElementById("filtro-centro-agenda");
  const filtroEsp = document.getElementById("filtro-especialidad-agenda");
  const filtroFecha = document.getElementById("filtro-fecha-agenda");
  const btnFiltroHoy = document.getElementById("btn-filtro-hoy-agenda");
  const btnFiltroTodos = document.getElementById("btn-filtro-todos-agenda");
  const btnRecargar = document.getElementById("btn-recargar-agendas");
  const formAgenda = document.getElementById("form-nueva-agenda");
  const inputAgendaFecha = document.getElementById("agenda-fecha");
  const selectAgendaCentro = document.getElementById("agenda-centro");
  const btnSubmitAgenda = document.getElementById("btn-habilitar-cupo");

  const hoyLocal = (typeof window.getFechaLocalISO === "function") 
    ? window.getFechaLocalISO() 
    : new Date().toISOString().split("T")[0];

  // 1. Estandarizar valores por defecto de fechas
  if (filtroFecha && !filtroFecha.value) {
    filtroFecha.value = hoyLocal;
  }
  if (inputAgendaFecha) {
    inputAgendaFecha.value = hoyLocal;
    inputAgendaFecha.min = hoyLocal;
  }

  // 2. Poblar listado de médicos con metadata completa
  if (selectMedico) {
    try {
      const medicos = await SupabaseAPI.obtenerMedicos();
      if (medicos && medicos.length > 0) {
        selectMedico.innerHTML =
          '<option value="">-- Seleccione Médico Especialista --</option>' +
          medicos
            .map((m) => {
              const nom =
                m.nombre_completo ||
                `Dr(a). ${m.nombres || ""} ${m.apellidos || ""}`.trim();
              const esp = m.especialidad_nombre || "Medicina General";
              const espId = m.especialidad_id || 1;
              const cmp = m.cmp || m.numero_colegiatura || "CMP-Col";
              const medId = m.usuario_id || m.id || m.id_medico;
              return `<option value="${medId}" data-nom="${nom}" data-esp="${esp}" data-esp-id="${espId}" data-cmp="${cmp}">${nom} (${esp} - ${cmp})</option>`;
            })
            .join("");
      }
    } catch (e) {
      console.warn("Fallo al poblar médicos en agendas.html:", e);
    }
  }

  // 3. Renderizar tabla de agendas en tiempo real
  async function cargarTablaAgendas() {
    if (!tbodyAgendas) return;

    tbodyAgendas.innerHTML = `
      <tr>
        <td colspan="9" class="text-center py-4 text-muted">
          <div class="spinner-border spinner-border-sm text-primary mb-2" role="status"></div>
          <p class="small mb-0">Consultando cupos y agendas vigentes en Supabase...</p>
        </td>
      </tr>
    `;

    try {
      const centroVal = filtroCentro ? filtroCentro.value : "";
      const espVal = filtroEsp ? filtroEsp.value : "";
      const fechaVal = filtroFecha ? filtroFecha.value : "";

      const agendas = await SupabaseAPI.obtenerAgendas({
        centroId: centroVal,
        especialidadId: espVal,
        fecha: fechaVal
      });

      if (!agendas || agendas.length === 0) {
        tbodyAgendas.innerHTML = `
          <tr>
            <td colspan="9" class="text-center py-4 text-muted bg-white">
              <i class="far fa-calendar-times fa-3x text-secondary mb-2 d-block"></i>
              <strong class="d-block mb-1">No se encontraron cupos programados con los filtros seleccionados</strong>
              <small>Pruebe seleccionando otra fecha o haga clic en "Habilitar Cupo Externa" para abrir un nuevo turno.</small>
            </td>
          </tr>
        `;
        return;
      }

      let html = "";
      agendas.forEach((a) => {
        const est = (a.estado_disponibilidad || "Disponible").toLowerCase();
        let badgeEstado = '<span class="badge badge-success px-2 py-1 font-weight-bold">DISPONIBLE</span>';
        let botonAccion = `<button type="button" class="btn btn-xs btn-outline-danger font-weight-bold" onclick="bloquearAgendaEnVivo(${a.id})"><i class="fas fa-ban mr-1"></i> Bloquear</button>`;

        if (est === "bloqueado") {
          badgeEstado = '<span class="badge badge-danger px-2 py-1 font-weight-bold">BLOQUEADO</span>';
          botonAccion = `<button type="button" class="btn btn-xs btn-outline-success font-weight-bold" onclick="liberarAgendaEnVivo(${a.id})"><i class="fas fa-check mr-1"></i> Habilitar</button>`;
        } else if (est === "ocupado" || est === "reservado") {
          badgeEstado = '<span class="badge badge-info px-2 py-1 font-weight-bold">OCUPADO</span>';
          botonAccion = `<span class="badge badge-light border text-muted px-2 py-1"><i class="fas fa-check-circle text-primary mr-1"></i> Cita Reservada</span>`;
        }

        const durMin = a.duracion_minutos || 240;
        const badge4h = durMin >= 240
          ? `<span class="badge badge-success ml-1 font-weight-bold">${durMin} min (&ge; 4h)</span>`
          : `<span class="badge badge-warning ml-1 font-weight-bold text-dark">${durMin} min (&lt; 4h)</span>`;

        html += `
          <tr id="row-agenda-${a.id}">
            <td><strong class="text-primary font-weight-bold">#${a.id}</strong></td>
            <td>${a.centro || "H.N. Almanzor Aguinaga"}</td>
            <td>
              <div class="font-weight-600 text-dark">${a.medico_nombre}</div>
              <small class="text-muted"><i class="fas fa-id-badge mr-1"></i>${a.cmp || "CMP-Col"}</small>
            </td>
            <td><span class="badge badge-primary px-2 py-1" style="background-color: #005BAA;">${a.especialidad}</span></td>
            <td><strong class="text-dark">${a.fecha}</strong></td>
            <td><strong>${a.hora_inicio} - ${a.hora_fin}</strong> ${badge4h}</td>
            <td><small class="text-muted font-weight-bold">${a.consultorio}</small></td>
            <td>${badgeEstado}</td>
            <td class="text-center" style="white-space: nowrap;">${botonAccion}</td>
          </tr>
        `;
      });

      tbodyAgendas.innerHTML = html;
    } catch (e) {
      console.error("Error al cargar tabla de agendas:", e);
      tbodyAgendas.innerHTML = `<tr><td colspan="9" class="text-center py-3 text-danger">Error al cargar la programación de agendas.</td></tr>`;
    }
  }
  window.cargarTablaAgendas = cargarTablaAgendas;

  // 4. Bloquear y Liberar cupos con notificación Toast
  window.bloquearAgendaEnVivo = async function (idAgenda) {
    await SupabaseAPI.bloquearCupoAgenda(idAgenda);
    mostrarToastEsSalud(`Cupo #${idAgenda} bloqueado temporalmente.`, "warning");
    cargarTablaAgendas();
    cargarControlCupos();
  };

  window.liberarAgendaEnVivo = async function (idAgenda) {
    await SupabaseAPI.liberarCupoAgenda(idAgenda);
    mostrarToastEsSalud(`✅ Cupo #${idAgenda} habilitado nuevamente a Disponible.`, "success");
    cargarTablaAgendas();
    cargarControlCupos();
  };

  // 5. Filtros reactivos
  if (filtroCentro) filtroCentro.addEventListener("change", cargarTablaAgendas);
  if (filtroEsp) filtroEsp.addEventListener("change", cargarTablaAgendas);
  if (filtroFecha) filtroFecha.addEventListener("change", cargarTablaAgendas);

  if (btnFiltroHoy) {
    btnFiltroHoy.addEventListener("click", () => {
      if (filtroFecha) filtroFecha.value = hoyLocal;
      cargarTablaAgendas();
    });
  }
  if (btnFiltroTodos) {
    btnFiltroTodos.addEventListener("click", () => {
      if (filtroFecha) filtroFecha.value = "";
      cargarTablaAgendas();
    });
  }
  if (btnRecargar) {
    btnRecargar.addEventListener("click", cargarTablaAgendas);
  }

  // 6. Validación de horas de turno (Regla 4h)
  const inputHoraIni = document.getElementById("agenda-hora-inicio");
  const inputHoraFin = document.getElementById("agenda-hora-fin");
  const alertaDuracion = document.getElementById("alerta-duracion-agenda");
  const textoAlerta = document.getElementById("texto-alerta-duracion");

  function calcularMinutosTurno(ini, fin) {
    if (!ini || !fin) return 0;
    const [h1, m1] = ini.split(":").map(Number);
    const [h2, m2] = fin.split(":").map(Number);
    return (h2 * 60 + m2) - (h1 * 60 + m1);
  }

  function validarHorasAgenda() {
    if (!inputHoraIni || !inputHoraFin) return true;
    const minutos = calcularMinutosTurno(inputHoraIni.value, inputHoraFin.value);
    if (minutos < 240) {
      if (alertaDuracion) {
        alertaDuracion.classList.remove("d-none");
        if (textoAlerta) {
          textoAlerta.innerHTML = `<strong>Regla 4h no cumplida:</strong> La jornada programada es de ${minutos > 0 ? minutos + " min" : "horario inválido"}. Debe ser de mínimo 4 horas (240 min), por ejemplo: 08:00 a 12:00 o 14:00 a 18:00.`;
        }
      }
      return false;
    } else {
      if (alertaDuracion) alertaDuracion.classList.add("d-none");
      return true;
    }
  }

  if (inputHoraIni && inputHoraFin) {
    inputHoraIni.addEventListener("change", validarHorasAgenda);
    inputHoraFin.addEventListener("change", validarHorasAgenda);
  }

  // 7. Envío del Formulario: Habilitación atómica con SweetAlert2/Toast y SIN ALERTS NATIVOS
  if (formAgenda) {
    formAgenda.addEventListener("submit", async (e) => {
      e.preventDefault();

      if (!selectMedico || !selectMedico.value) {
        mostrarToastEsSalud("Por favor seleccione un médico especialista.", "warning");
        if (selectMedico) selectMedico.focus();
        return;
      }

      if (!inputAgendaFecha || !inputAgendaFecha.value) {
        mostrarToastEsSalud("Por favor seleccione la fecha del turno.", "warning");
        if (inputAgendaFecha) inputAgendaFecha.focus();
        return;
      }

      if (!validarHorasAgenda()) {
        mostrarToastEsSalud("⚠️ La jornada médica debe ser de al menos 4 horas (240 minutos) reglamentarias.", "warning");
        return;
      }

      const optSel = selectMedico.options[selectMedico.selectedIndex];
      const medicoId = selectMedico.value;
      const medicoNombre = optSel.dataset.nom || optSel.text.split("(")[0].trim();
      const espId = optSel.dataset.espId || 1;
      const espNombre = optSel.dataset.esp || "Medicina General";
      const cmp = optSel.dataset.cmp || "CMP-Col";
      const centroId = selectAgendaCentro ? selectAgendaCentro.value : 1;
      const fechaTurno = inputAgendaFecha.value;
      const horaIni = inputHoraIni ? inputHoraIni.value : "08:00";
      const horaFin = inputHoraFin ? inputHoraFin.value : "12:00";

      if (btnSubmitAgenda) {
        btnSubmitAgenda.disabled = true;
        btnSubmitAgenda.innerHTML = '<i class="fas fa-spinner fa-spin mr-1"></i> Habilitando Cupo...';
      }

      try {
        await SupabaseAPI.habilitarCupoAgenda({
          medicoId: medicoId,
          medicoNombre: medicoNombre,
          especialidadId: espId,
          especialidadNombre: espNombre,
          cmp: cmp,
          centroId: centroId,
          fecha: fechaTurno,
          horaInicio: horaIni,
          horaFin: horaFin,
          cupoMaximo: 16
        });

        // Cerrar modal automáticamente (soporta ambos selectores)
        if (typeof $ !== "undefined") {
          $("#modalHabilitarCupo").modal("hide");
          $("#modalNuevaAgenda").modal("hide");
        }

        // Limpiar y resetear campos del modal
        formAgenda.reset();
        if (inputHoraIni) inputHoraIni.value = "08:00";
        if (inputHoraFin) inputHoraFin.value = "12:00";
        if (inputAgendaFecha) inputAgendaFecha.value = hoyLocal;
        if (alertaDuracion) alertaDuracion.classList.add("d-none");

        // Notificación Toast profesional
        mostrarToastEsSalud("✅ Turno de 4 horas habilitado exitosamente para el médico seleccionado", "success");

        // Refrescar tabla en vivo y control de cupos inmediatamente
        await cargarTablaAgendas();
        cargarControlCupos();
      } catch (err) {
        console.error("Error al habilitar cupo de agenda:", err);
        mostrarToastEsSalud("Error al registrar el cupo: " + (err.message || err), "danger");
      } finally {
        if (btnSubmitAgenda) {
          btnSubmitAgenda.disabled = false;
          btnSubmitAgenda.innerHTML = '<i class="fas fa-check-circle mr-1"></i> Habilitar Cupo';
        }
      }
    });
  }

  // Cargar tabla inicial y widget de control de cupos
  cargarTablaAgendas();
  if (document.getElementById("contenedor-control-cupos")) {
    cargarControlCupos();
  }
}
