/**
 * ============================================================================
 * PROYECTO: SISTEMA DE ADMISIÓN Y CITAS - ESSALUD CHICLAYO
 * RED PRESTACIONAL LAMBAYEQUE
 * ARCHIVO: consulta-medica.js
 * CONTROLADOR: Flujo de Consulta Médica (Carril 3 BPMN 2.0 Bizagi)
 * ============================================================================
 */

document.addEventListener('DOMContentLoaded', () => {
    inicializarConsultaMedica();
});

let citasList = [];
let pacienteActual = null;
let citaActual = null;

function inicializarConsultaMedica() {
    configurarEventosBuscador();
    configurarEventosAtencion();
    configurarFiltroMedico();
    cargarColaCitas();
}

/**
 * Carga la cola de citas médicas del día
 */
async function cargarColaCitas(medicoIdFiltro = null) {
    const contenedor = document.getElementById('contenedor-cola-citas');
    const badgeTotal = document.getElementById('badge-total-citas');

    if (!contenedor) return;

    try {
        citasList = await window.SupabaseAPI.obtenerCitasDelDia(null, medicoIdFiltro);
        if (badgeTotal) badgeTotal.textContent = `${citasList.length} citas`;

        if (!citasList || citasList.length === 0) {
            contenedor.innerHTML = `
                <div class="text-center py-4 text-muted">
                    <i class="far fa-calendar-check fa-2x mb-2 text-secondary"></i>
                    <p class="small mb-0">No hay citas pendientes programadas para este filtro.</p>
                </div>
            `;
            return;
        }

        let html = '';
        citasList.forEach((c, idx) => {
            const esEnAtencion = (c.estado === 'En atención' || c.estado === 'EN_ATENCION');
            const esFinalizada = (c.estado === 'Atendida' || c.estado === 'FINALIZADA' || c.estado === 'Finalizada' || c.estado === 'Finalizado');
            
            let badgeClass = 'badge-secondary';
            let badgeTexto = 'Pendiente';
            if (esEnAtencion) {
                badgeClass = 'badge-warning pulse-live font-weight-bold';
                badgeTexto = 'En Consultorio';
            } else if (esFinalizada) {
                badgeClass = 'badge-success font-weight-bold';
                badgeTexto = 'Finalizado';
            }

            html += `
                <div class="cita-item-card ${esEnAtencion ? 'en-atencion' : ''}" data-idx="${idx}" onclick="seleccionarCitaDeCola(${idx})">
                    <div class="d-flex justify-content-between align-items-center mb-1">
                        <span class="badge badge-primary px-2 py-1 font-weight-bold">${c.turno || ('T-' + String(idx + 1).padStart(2, '0'))}</span>
                        <span class="badge ${badgeClass}">${badgeTexto}</span>
                    </div>
                    <div class="font-weight-bold text-dark small mb-1">${c.paciente_nombre}</div>
                    <div class="d-flex justify-content-between text-muted small">
                        <span><i class="fas fa-id-card mr-1"></i> ${c.dni}</span>
                        <span><i class="far fa-clock mr-1 text-primary"></i> ${c.hora}</span>
                    </div>
                </div>
            `;
        });

        contenedor.innerHTML = html;

        // Si hay citas y no hay paciente seleccionado, seleccionar la primera pendiente
        if (!pacienteActual && citasList.length > 0) {
            seleccionarCitaDeCola(0);
        }

    } catch (err) {
        console.error("Error al cargar citas del día:", err);
        contenedor.innerHTML = `<div class="alert alert-danger py-2 small">Error al conectar con la cola de citas.</div>`;
    }
}

/**
 * Selecciona una cita de la cola
 */
function seleccionarCitaDeCola(idx) {
    if (!citasList || !citasList[idx]) return;

    // Resaltar tarjeta seleccionada
    document.querySelectorAll('.cita-item-card').forEach((el, i) => {
        el.classList.toggle('active', i === idx);
    });

    const cita = citasList[idx];
    citaActual = cita;

    pacienteActual = {
        usuario_id: cita.paciente_id,
        id_paciente: cita.paciente_id,
        dni: cita.dni,
        nombre_completo: cita.paciente_nombre,
        telefono: cita.telefono,
        fecha_nacimiento: cita.fecha_nacimiento,
        historial_medico_base: cita.antecedentes || 'Sin antecedentes patológicos crónicos reportados.',
        tipo_seguro: '+SEGURO (Regular Titular)',
        centro_adscripcion: 'Hospital Nacional Almanzor Aguinaga Asenjo'
    };

    mostrarDatosPaciente(pacienteActual);
    cargarHistorialClinico(pacienteActual.usuario_id, pacienteActual.dni);

    // Configurar motivo en el formulario
    const txtMotivo = document.getElementById('atencion-motivo');
    if (txtMotivo && cita.motivo_consulta) {
        txtMotivo.value = cita.motivo_consulta;
    }

    // Actualizar estado del botón de llamar y finalizar
    const btnLlamar = document.getElementById('btn-llamar-paciente');
    const estadoTexto = document.getElementById('llamado-estado-texto');
    const btnFinalizar = document.getElementById('btn-finalizar-atencion');

    if (btnLlamar) {
        btnLlamar.disabled = false;
        if (cita.estado === 'En atención') {
            actualizarBannerEstado('EN CONSULTORIO', 'warning', `Paciente ${cita.paciente_nombre} en atención médica en Consultorio 104`);
            if (btnFinalizar) btnFinalizar.disabled = false;
        } else if (cita.estado === 'Atendida' || cita.estado === 'Finalizada' || cita.estado === 'Finalizado') {
            actualizarBannerEstado('FINALIZADO', 'success', 'Cita médica atendida y finalizada con éxito');
            if (btnFinalizar) btnFinalizar.disabled = true;
        } else {
            actualizarBannerEstado('PENDIENTE', 'secondary', `Paciente en sala de espera (${cita.turno || 'Turno'})`);
            if (btnFinalizar) btnFinalizar.disabled = false;
        }
    }
    if (estadoTexto) {
        estadoTexto.textContent = `Paciente listo para atención: ${cita.paciente_nombre} (${cita.turno || ''})`;
    }
}
window.seleccionarCitaDeCola = seleccionarCitaDeCola;

/**
 * Muestra los datos del paciente en el panel de antecedentes
 */
function mostrarDatosPaciente(pac) {
    const elNombre = document.getElementById('pac-nombre');
    const elDni = document.getElementById('pac-dni');
    const elTel = document.getElementById('pac-telefono');
    const elFn = document.getElementById('pac-fechanac');
    const elCob = document.getElementById('pac-cobertura');
    const elCentro = document.getElementById('pac-centro');
    const elGs = document.getElementById('pac-grupo-sang');
    const elNh = document.getElementById('pac-numero-historia');
    const elAlergias = document.getElementById('pac-alergias');
    const elAntecedentes = document.getElementById('pac-antecedentes');

    if (elNombre) elNombre.textContent = pac.nombre_completo || 'Paciente';
    if (elDni) elDni.textContent = pac.dni || '--';
    if (elTel) elTel.textContent = pac.telefono || 'No registrado';
    if (elFn) elFn.textContent = pac.fecha_nacimiento ? `${pac.fecha_nacimiento} (${calcularEdad(pac.fecha_nacimiento)} años)` : '--';
    if (elCob) elCob.textContent = pac.tipo_seguro || '+SEGURO Regular';
    if (elCentro) elCentro.textContent = pac.centro_adscripcion || 'H.N. Almanzor Aguinaga';
    if (elGs) elGs.textContent = pac.grupo_sanguineo || 'O+';
    if (elNh) elNh.textContent = pac.numero_historia || ('HC-' + (pac.dni || '00000000'));
    if (elAlergias) elAlergias.textContent = pac.alergias || 'Sin alergias reportadas.';
    
    // Antecedentes patológicos base desde DB
    const antecedentes = pac.enfermedades_cronicas || pac.historial_medico_base || pac.antecedentes || 'Sin antecedentes patológicos crónicos registrados.';
    if (elAntecedentes) elAntecedentes.textContent = antecedentes;
}

/**
 * Carga el historial de atenciones médicas previas desde 'detalle_historial_clinico'
 * Muestra indicador "Primera cita médica - Sin atenciones previas" si no registra consultas.
 */
async function cargarHistorialClinico(pacienteId, dni = null) {
    const contenedor = document.getElementById('contenedor-historial-previo');
    if (!contenedor) return;

    contenedor.innerHTML = `
        <div class="text-center py-3 text-muted">
            <div class="spinner-border spinner-border-sm text-primary mb-1"></div>
            <p class="small mb-0">Consultando historia clínica y cronograma en Supabase...</p>
        </div>
    `;

    try {
        const hcData = await window.SupabaseAPI.obtenerHistoriaClinica(dni, pacienteId);
        
        // Enriquecer ficha con datos de cabecera si están presentes
        if (hcData && hcData.cabecera) {
            const cab = hcData.cabecera;
            const elGs = document.getElementById('pac-grupo-sang');
            const elNh = document.getElementById('pac-numero-historia');
            const elAlergias = document.getElementById('pac-alergias');
            const elAntecedentes = document.getElementById('pac-antecedentes');

            if (elGs && cab.grupo_sanguineo) elGs.textContent = cab.grupo_sanguineo;
            if (elNh && cab.numero_historia) elNh.textContent = cab.numero_historia;
            if (elAlergias && cab.alergias) elAlergias.textContent = cab.alergias;
            if (elAntecedentes && cab.enfermedades_cronicas) elAntecedentes.textContent = cab.enfermedades_cronicas;
        }

        const historial = hcData ? (hcData.detalles || []) : [];

        if (hcData.esPrimeraCita || historial.length === 0) {
            contenedor.innerHTML = `
                <div class="alert alert-info py-4 text-center my-2 shadow-sm" style="background-color: #f0f7ff; border: 2px dashed #005BAA; border-radius: 8px;">
                    <i class="fas fa-folder-open fa-3x text-primary mb-2 d-block"></i>
                    <strong class="text-dark d-block h6 mb-1">Primera cita médica - Sin atenciones previas</strong>
                    <span class="text-muted small">No se registran atenciones clínicas previas en <code>detalle_historial_clinico</code>. Proceda con la evaluación y registro de la primera ficha médica ambulatoria.</span>
                </div>
            `;
            return;
        }

        let html = '<div class="list-group list-group-flush">';
        historial.forEach((h) => {
            const fechaHora = formatearFechaHora(h.fecha_atencion);
            const deriv = h.requiere_derivacion ? `<span class="badge badge-warning ml-2"><i class="fas fa-share mr-1"></i> Derivado a ${h.especialidad_derivada || 'Especialidad'}</span>` : '';

            html += `
                <div class="list-group-item px-0 py-2 border-bottom">
                    <div class="d-flex justify-content-between align-items-center mb-1">
                        <strong class="text-primary small"><i class="fas fa-calendar-check mr-1"></i> ${fechaHora}</strong>
                        <div>
                            <span class="badge badge-light border text-muted">${h.medico_nombre || 'Dr(a). Médico'}</span>
                            ${deriv}
                        </div>
                    </div>
                    <div class="small text-dark mb-1"><strong>Diagnóstico:</strong> ${h.diagnostico || 'Control de rutina'}</div>
                    <div class="small text-muted mb-1"><strong>Tratamiento:</strong> ${h.tratamiento || 'Indicaciones generales'}</div>
                    ${h.receta_indicaciones ? `<div class="small text-info"><strong>Receta:</strong> ${h.receta_indicaciones}</div>` : ''}
                </div>
            `;
        });
        html += '</div>';

        contenedor.innerHTML = html;

    } catch (err) {
        console.error("Error al cargar historial médico:", err);
        contenedor.innerHTML = `<div class="alert alert-danger py-2 small">Error al consultar el historial médico en Supabase.</div>`;
    }
}

/**
 * Configura los eventos del buscador de pacientes por DNI
 */
function configurarEventosBuscador() {
    const btnBuscar = document.getElementById('btn-buscar-paciente');
    const inputDni = document.getElementById('input-buscar-dni');

    if (btnBuscar && inputDni) {
        btnBuscar.addEventListener('click', async () => {
            const dni = inputDni.value.trim();
            if (dni.length < 8) {
                mostrarAlertaConsulta('Por favor ingrese un DNI válido de 8 dígitos.', 'warning');
                return;
            }

            btnBuscar.disabled = true;
            btnBuscar.innerHTML = '<i class="fas fa-spinner fa-spin"></i>';

            // Modo b: Buscar directamente si ya está en la cola de citas del día
            const idxEnCola = citasList.findIndex(c => String(c.dni).trim() === dni);
            if (idxEnCola !== -1) {
                seleccionarCitaDeCola(idxEnCola);
                mostrarAlertaConsulta(`Asegurado encontrado en la cola de turnos: ${citasList[idxEnCola].paciente_nombre}. Cita cargada directamente para llamado.`, 'success');
                btnBuscar.disabled = false;
                btnBuscar.innerHTML = '<i class="fas fa-search"></i>';
                return;
            }

            try {
                const pac = await window.SupabaseAPI.buscarPacientePorDni(dni);
                if (pac) {
                    pacienteActual = pac;
                    citaActual = {
                        id: null,
                        estado: 'En atención',
                        turno: 'T-DIR',
                        motivo_consulta: 'Atención médica ambulatoria directa por orden médica'
                    };
                    mostrarDatosPaciente(pacienteActual);
                    cargarHistorialClinico(pacienteActual.usuario_id, pacienteActual.dni);
                    actualizarBannerEstado('EN CONSULTORIO', 'warning', `Paciente ${pac.nombre_completo} ubicado en padrón para atención directa`);
                    document.getElementById('btn-llamar-paciente').disabled = false;
                    document.getElementById('btn-finalizar-atencion').disabled = false;
                    mostrarAlertaConsulta(`Asegurado encontrado: ${pac.nombre_completo}. Ficha e historial cargados.`, 'success');
                } else {
                    mostrarAlertaConsulta(`No se encontró ningún asegurado con el DNI ${dni}. Puede registrarlo en el módulo de Admisión.`, 'danger');
                }
            } catch (err) {
                console.error(err);
                mostrarAlertaConsulta('Error al buscar paciente.', 'danger');
            } finally {
                btnBuscar.disabled = false;
                btnBuscar.innerHTML = '<i class="fas fa-search"></i>';
            }
        });

        inputDni.addEventListener('keypress', (e) => {
            if (e.key === 'Enter') {
                e.preventDefault();
                btnBuscar.click();
            }
        });
    }

    const btnRecargar = document.getElementById('btn-recargar-historial');
    if (btnRecargar) {
        btnRecargar.addEventListener('click', () => {
            if (pacienteActual) {
                cargarHistorialClinico(pacienteActual.usuario_id, pacienteActual.dni);
            }
        });
    }
}

async function configurarFiltroMedico() {
    const selectMedico = document.getElementById('select-filtro-medico');
    if (selectMedico) {
        try {
            const medicos = await window.SupabaseAPI.obtenerMedicos();
            if (medicos && medicos.length > 0) {
                selectMedico.innerHTML = '<option value="" selected>-- Todos los Médicos de Turno --</option>' +
                    medicos.map(m => {
                        const nom = m.nombre_completo || `Dr(a). ${m.nombres || ''} ${m.apellidos || ''}`.trim();
                        const esp = m.especialidad_nombre || 'Medicina General';
                        const cmp = m.cmp || '';
                        return `<option value="${m.usuario_id}">${nom} (${esp} - ${cmp})</option>`;
                    }).join('');
            }
        } catch (e) {
            console.warn("Fallo al poblar select-filtro-medico:", e);
        }

        selectMedico.addEventListener('change', () => {
            const medicoId = selectMedico.value || null;
            cargarColaCitas(medicoId);
        });
    }
}

function seleccionarDniRapido(dni) {
    const inputDni = document.getElementById('input-buscar-dni');
    if (inputDni) {
        inputDni.value = dni;
        document.getElementById('btn-buscar-paciente').click();
    }
}
window.seleccionarDniRapido = seleccionarDniRapido;

function autocompletarDiagnostico(diag) {
    const txtDiag = document.getElementById('atencion-diagnostico');
    if (txtDiag) {
        txtDiag.value = diag;
        txtDiag.focus();
    }
}
window.autocompletarDiagnostico = autocompletarDiagnostico;

/**
 * Configura los eventos del formulario de atención y el botón de llamar
 */
function configurarEventosAtencion() {
    const btnLlamar = document.getElementById('btn-llamar-paciente');
    const switchDerivacion = document.getElementById('switch-derivacion');
    const seccionDerivacion = document.getElementById('seccion-derivacion');
    const formAtencion = document.getElementById('form-atencion-medica');
    const btnLimpiar = document.getElementById('btn-limpiar-formulario');

    // Botón "Llamar al Consultorio" (BPMN Carril 3 con Voz y Estado 'En atención')
    if (btnLlamar) {
        btnLlamar.addEventListener('click', async () => {
            if (!pacienteActual) {
                mostrarAlertaConsulta('Seleccione un paciente para realizar el llamado.', 'warning');
                return;
            }

            const nombre = pacienteActual.nombre_completo || 'Paciente Asegurado';
            
            // 1. Sintetizador de voz para el consultorio (Web Speech API)
            try {
                if ('speechSynthesis' in window) {
                    const mensajeVoz = new SpeechSynthesisUtterance(`Paciente ${nombre}, por favor acercarse al Consultorio 104.`);
                    mensajeVoz.lang = 'es-PE';
                    mensajeVoz.rate = 0.95;
                    window.speechSynthesis.speak(mensajeVoz);
                }
            } catch (e) {
                console.log("SpeechSynthesis no disponible:", e);
            }

            // 2. Actualizar estado de la cita en Supabase a 'En atención'
            if (citaActual && citaActual.id) {
                await window.SupabaseAPI.actualizarEstadoCita(citaActual.id, 'En atención');
                citaActual.estado = 'En atención';
            }

            // 3. Cambiar visualmente el estado del turno en la tarjeta activa de la cola
            const activeCard = document.querySelector('.cita-item-card.active');
            if (activeCard) {
                activeCard.classList.add('en-atencion');
                const badges = activeCard.querySelectorAll('.badge');
                if (badges.length > 1) {
                    badges[1].className = 'badge badge-warning pulse-live font-weight-bold';
                    badges[1].textContent = 'En Consultorio';
                }
            }

            // 4. Actualizar UI y Banner de atención médica central
            actualizarBannerEstado('EN CONSULTORIO', 'warning', `¡LLAMANDO A CONSULTORIO! Paciente: ${nombre} &bull; Consultorio 104`);
            document.getElementById('btn-finalizar-atencion').disabled = false;

            mostrarAlertaConsulta(`📢 Paciente <strong>${nombre}</strong> llamado al Consultorio 104. Estado del turno actualizado a: <strong>En Consultorio</strong>.`, 'warning');
        });
    }

    // Switch de Derivación Médica
    if (switchDerivacion && seccionDerivacion) {
        switchDerivacion.addEventListener('change', function() {
            if (this.checked) {
                seccionDerivacion.classList.remove('d-none');
            } else {
                seccionDerivacion.classList.add('d-none');
            }
        });
    }

    // Botón de Limpiar Formulario
    if (btnLimpiar) {
        btnLimpiar.addEventListener('click', () => {
            document.getElementById('atencion-motivo').value = '';
            const txtSintomas = document.getElementById('atencion-sintomas');
            if (txtSintomas) txtSintomas.value = '';
            document.getElementById('atencion-diagnostico').value = '';
            document.getElementById('atencion-tratamiento').value = '';
            document.getElementById('atencion-receta').value = '';
            if (switchDerivacion) {
                switchDerivacion.checked = false;
                seccionDerivacion.classList.add('d-none');
            }
        });
    }

    // Guardar Ficha en 'detalle_historial_clinico' y Finalizar Atención (BPMN Carril 3 - Pasos A a F)
    if (formAtencion) {
        formAtencion.addEventListener('submit', async (e) => {
            e.preventDefault();

            if (!pacienteActual) {
                mostrarAlertaConsulta('No hay ningún paciente activo en consulta.', 'warning');
                return;
            }

            const motivo = document.getElementById('atencion-motivo').value.trim();
            const sintomas = document.getElementById('atencion-sintomas') ? document.getElementById('atencion-sintomas').value.trim() : '';
            const diagnostico = document.getElementById('atencion-diagnostico').value.trim();
            const tratamiento = document.getElementById('atencion-tratamiento').value.trim();
            const receta = document.getElementById('atencion-receta').value.trim();
            const requiereDerivacion = switchDerivacion ? switchDerivacion.checked : false;
            const espDerivada = requiereDerivacion ? document.getElementById('select-especialidad-derivada').value : null;
            const medDerivado = requiereDerivacion ? document.getElementById('select-medico-derivado').value : null;
            const derivacionTexto = requiereDerivacion ? `${espDerivada} (${medDerivado})` : null;

            if (!diagnostico || !tratamiento || !receta) {
                mostrarAlertaConsulta('Por favor complete el diagnóstico, tratamiento y receta médica.', 'warning');
                return;
            }

            const btnFinalizar = document.getElementById('btn-finalizar-atencion');
            btnFinalizar.disabled = true;
            btnFinalizar.innerHTML = '<i class="fas fa-spinner fa-spin mr-2"></i> Guardando Ficha en Supabase...';

            try {
                // Registrar transaccionalmente en Supabase (Pasos A-F)
                const datosFicha = {
                    pacienteId: pacienteActual.usuario_id || pacienteActual.id_paciente,
                    dni: pacienteActual.dni,
                    medicoId: '457432b4-e6b1-4953-a9d4-7858dde46af2', // Dr. Juan Pérez
                    citaId: citaActual ? citaActual.id : null,
                    motivoConsulta: motivo || 'Consulta médica ambulatoria programada',
                    sintomas: sintomas || 'Sintomatología compatible con motivo de consulta',
                    diagnostico: diagnostico,
                    tratamiento: tratamiento,
                    recetaIndicaciones: receta,
                    requiereDerivacion: requiereDerivacion,
                    especialidadDerivada: derivacionTexto,
                    medicoNombre: 'Dr. Juan Pérez Mendoza',
                    especialidadNombre: 'Medicina General'
                };

                await window.SupabaseAPI.guardarAtencionMedica(datosFicha);

                // Poblar modal de comprobante de atención
                document.getElementById('constancia-paciente').textContent = pacienteActual.nombre_completo;
                document.getElementById('constancia-dni').textContent = pacienteActual.dni;
                document.getElementById('constancia-diagnostico').textContent = diagnostico;
                document.getElementById('constancia-tratamiento').textContent = tratamiento;
                document.getElementById('constancia-receta').textContent = receta;

                const constanciaDeriv = document.getElementById('constancia-derivacion');
                const pDeriv = document.getElementById('constancia-derivacion-p');
                if (requiereDerivacion && derivacionTexto) {
                    constanciaDeriv.textContent = `Derivado a ${derivacionTexto}`;
                    pDeriv.style.display = 'block';
                } else {
                    pDeriv.style.display = 'none';
                }

                // Abrir modal de éxito
                if (typeof $ !== 'undefined') {
                    $('#modalAtencionFinalizada').modal('show');
                }

                // Actualizar UI
                actualizarBannerEstado('FINALIZADO', 'success', `Atención médica finalizada con éxito para ${pacienteActual.nombre_completo}`);
                
                // Recargar historial del paciente para mostrar la consulta recién guardada
                cargarHistorialClinico(pacienteActual.usuario_id, pacienteActual.dni);

                // Actualizar la cola de citas respetando el filtro
                const selectMedico = document.getElementById('select-filtro-medico');
                cargarColaCitas(selectMedico ? selectMedico.value : null);

                mostrarAlertaConsulta('¡Atención médica registrada exitosamente en detalle_historial_clinico! Cita marcada como Finalizada.', 'success');

            } catch (err) {
                console.error(err);
                mostrarAlertaConsulta('Error al guardar la atención médica en la base de datos.', 'danger');
            } finally {
                btnFinalizar.disabled = false;
                btnFinalizar.innerHTML = '<i class="fas fa-check-circle mr-2"></i> Finalizar Atención y Guardar Ficha';
            }
        });
    }
}

function actualizarBannerEstado(badgeTexto, tipoAlert, textoDesc) {
    const banner = document.getElementById('banner-estado-atencion');
    const badge = document.getElementById('badge-estado-actual');
    const desc = document.getElementById('texto-estado-actual');

    if (banner) {
        banner.className = `alert alert-${tipoAlert} d-flex justify-content-between align-items-center mb-3 py-2`;
    }
    if (badge) {
        badge.className = `badge badge-${tipoAlert} px-3 py-2 font-weight-bold`;
        badge.textContent = badgeTexto;
    }
    if (desc) {
        desc.textContent = textoDesc;
    }
}

function mostrarAlertaConsulta(msg, tipo) {
    const alertBox = document.getElementById('alert-box-consulta');
    if (alertBox) {
        alertBox.className = `alert alert-${tipo} alert-dismissible fade show mb-3`;
        alertBox.innerHTML = `
            <i class="fas fa-info-circle mr-2"></i> ${msg}
            <button type="button" class="close" data-dismiss="alert">&times;</button>
        `;
        alertBox.classList.remove('d-none');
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

function formatearFechaHora(isoStr) {
    if (!isoStr) return 'Fecha actual';
    try {
        const d = new Date(isoStr);
        return d.toLocaleDateString('es-PE', {
            year: 'numeric',
            month: 'short',
            day: 'numeric',
            hour: '2-digit',
            minute: '2-digit'
        });
    } catch (e) {
        return isoStr;
    }
}

/**
 * MÓDULO 4: Visor del Historial Clínico Completo en Tiempo Real (Cabecera y Detalle Cronológico)
 */
async function verHistoriaClinicaModal(dni, pacienteId = null) {
    if (typeof $ !== 'undefined') {
        $('#modalHistoriaClinica').modal('show');
    }

    const nroHcEl = document.getElementById('hc-modal-numero');
    const pacEl = document.getElementById('hc-modal-paciente');
    const dniEl = document.getElementById('hc-modal-dni');
    const gsEl = document.getElementById('hc-modal-grupo-sang');
    const faEl = document.getElementById('hc-modal-fecha-apertura');
    const alEl = document.getElementById('hc-modal-alergias');
    const enfEl = document.getElementById('hc-modal-enfermedades');
    const contDetalles = document.getElementById('hc-modal-contenedor-detalles');
    const badgeTotal = document.getElementById('hc-modal-badge-total');

    if (contDetalles) {
        contDetalles.innerHTML = `
            <div class="text-center py-4 text-muted">
                <div class="spinner-border spinner-border-sm text-primary mb-2" role="status"></div>
                <p class="small mb-0">Consultando historia clínica y cronograma de atenciones...</p>
            </div>
        `;
    }

    try {
        const hcData = await window.SupabaseAPI.obtenerHistoriaClinica(dni, pacienteId);
        const cab = hcData.cabecera || {};
        const pac = hcData.paciente || {};
        const detalles = hcData.detalles || [];

        // 1. Poblar Cabecera
        if (nroHcEl) nroHcEl.textContent = cab.numero_historia || ('HC-' + (pac.dni || dni));
        if (pacEl) pacEl.textContent = pac.nombre_completo || 'Asegurado Titular';
        if (dniEl) dniEl.textContent = pac.dni || dni;
        if (gsEl) {
            gsEl.textContent = cab.grupo_sanguineo || 'O+';
            gsEl.className = 'badge badge-danger px-2 py-1 font-weight-bold';
        }
        if (faEl) faEl.textContent = cab.fecha_apertura ? formatearFechaHora(cab.fecha_apertura) : 'Fecha de acreditación';
        if (alEl) alEl.textContent = cab.alergias || 'Ninguna alergia registrada.';
        if (enfEl) enfEl.textContent = cab.enfermedades_cronicas || (pac.historial_medico_base || 'Sin antecedentes patológicos crónicos reportados.');

        if (badgeTotal) {
            badgeTotal.textContent = `${detalles.length} atenciones registradas`;
            badgeTotal.className = detalles.length > 0 ? 'badge badge-primary px-2 py-1' : 'badge badge-secondary px-2 py-1';
        }

        if (!contDetalles) return;

        if (hcData.esPrimeraCita || detalles.length === 0) {
            contDetalles.innerHTML = `
                <div class="alert alert-info py-4 px-4 text-center my-3 shadow-sm" style="background-color: #f0f7ff; border: 2px dashed #005BAA; border-radius: 10px;">
                    <i class="fas fa-folder-open fa-3x text-primary mb-3 d-block"></i>
                    <h5 class="font-weight-bold text-dark mb-2">Primera cita médica - Sin atenciones previas</h5>
                    <p class="text-muted mb-0">
                        El asegurado no registra consultas previas en <code>detalle_historial_clinico</code>.
                    </p>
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

            detalles.forEach(d => {
                const fStr = formatearFechaHora(d.fecha_atencion);
                const derivacionBadge = d.requiere_derivacion 
                    ? `<span class="badge badge-warning"><i class="fas fa-share mr-1"></i> ${d.especialidad_derivada || 'Derivado'}</span>`
                    : `<span class="badge badge-light border text-muted">No requerida</span>`;

                htmlTabla += `
                    <tr>
                        <td><strong class="text-primary">${fStr}</strong></td>
                        <td class="font-weight-600">${d.medico_nombre || 'Dr. Juan Pérez Mendoza'}</td>
                        <td><span class="badge badge-info">${d.especialidad_nombre || 'Medicina General'}</span></td>
                        <td><strong class="text-dark">${d.diagnostico || 'Evaluación médica'}</strong></td>
                        <td class="small">
                            <div class="text-dark font-weight-600">${d.tratamiento || 'Indicaciones terapéuticas'}</div>
                            ${d.receta_indicaciones ? `<div class="text-muted"><i class="fas fa-pills mr-1 text-info"></i> ${d.receta_indicaciones}</div>` : ''}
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
            contDetalles.innerHTML = `<div class="alert alert-danger py-2 small">Error al consultar el servidor de historias clínicas.</div>`;
        }
    }
}
window.verHistoriaClinicaModal = verHistoriaClinicaModal;

/**
 * Abre la historia clínica completa del paciente activo en consultorio
 */
function abrirHcPacienteActual() {
    if (!pacienteActual || !pacienteActual.dni) {
        mostrarAlertaConsulta('Seleccione un paciente de la cola o realice una búsqueda por DNI para ver su historia clínica.', 'warning');
        return;
    }
    verHistoriaClinicaModal(pacienteActual.dni, pacienteActual.usuario_id || pacienteActual.id_paciente);
}
window.abrirHcPacienteActual = abrirHcPacienteActual;
