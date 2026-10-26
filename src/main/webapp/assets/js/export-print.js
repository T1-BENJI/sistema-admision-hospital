/**
 * ============================================================================
 * UTILIDADES GLOBALES: EXPORTAR EXCEL + IMPRIMIR REPORTE OFICIAL
 * EsSalud - Red Asistencial Lambayeque | Chiclayo
 * export-print.js
 * ============================================================================
 */

// ====================== EXPORTAR A EXCEL ======================

/**
 * Exporta una tabla HTML a un archivo Excel (.xlsx) limpio.
 * Excluye automáticamente la columna de "Acciones" o "Botones".
 * @param {string} idTabla - ID del elemento <table>
 * @param {string} nombreArchivo - Nombre del archivo sin extensión
 */
function exportarTablaAExcel(idTabla, nombreArchivo) {
    const tabla = document.getElementById(idTabla);
    if (!tabla) {
        Swal.fire({ icon: 'warning', title: 'Sin datos', text: 'No se encontró la tabla para exportar.', timer: 2500 });
        return;
    }

    // Clonar tabla para limpiar sin afectar el DOM
    const tablaClonada = tabla.cloneNode(true);

    // Encontrar y eliminar columnas de "Acciones" / "Botones"
    const headers = tablaClonada.querySelectorAll('thead th, thead td');
    const colsAEliminar = [];
    headers.forEach((th, idx) => {
        const texto = (th.textContent || '').toLowerCase().trim();
        if (texto.includes('acción') || texto.includes('accion') || texto.includes('botón') || texto.includes('boton') || texto.includes('opciones') || texto.includes('operaciones') || texto === '') {
            colsAEliminar.push(idx);
        }
    });

    // Eliminar columnas en todas las filas (de derecha a izquierda para no alterar índices)
    colsAEliminar.reverse().forEach(colIdx => {
        tablaClonada.querySelectorAll('tr').forEach(fila => {
            const celdas = fila.querySelectorAll('th, td');
            if (celdas[colIdx]) celdas[colIdx].remove();
        });
    });

    // Limpiar HTML de los badges/botones dentro de celdas
    tablaClonada.querySelectorAll('td').forEach(td => {
        // Conservar solo texto
        const spans = td.querySelectorAll('span.badge, button, a.btn');
        spans.forEach(el => {
            td.textContent = el.textContent.trim();
        });
    });

    // Usar SheetJS para generar el Excel
    if (typeof XLSX === 'undefined') {
        alert('⚠️ La librería SheetJS no está cargada. Verifique la conexión a Internet.');
        return;
    }

    const wb = XLSX.utils.book_new();
    const ws = XLSX.utils.table_to_sheet(tablaClonada, { raw: false });

    // Estilos de columna (ancho automático)
    const rango = XLSX.utils.decode_range(ws['!ref'] || 'A1');
    const anchosCol = [];
    for (let c = rango.s.c; c <= rango.e.c; c++) {
        let maxAncho = 10;
        for (let r = rango.s.r; r <= rango.e.r; r++) {
            const cel = ws[XLSX.utils.encode_cell({ r, c })];
            if (cel && cel.v) {
                const len = String(cel.v).length;
                if (len > maxAncho) maxAncho = len;
            }
        }
        anchosCol.push({ wch: Math.min(maxAncho + 2, 40) });
    }
    ws['!cols'] = anchosCol;

    XLSX.utils.book_append_sheet(wb, ws, 'Reporte EsSalud');
    XLSX.writeFile(wb, (nombreArchivo || 'Reporte_EsSalud') + '_' + new Date().toISOString().slice(0, 10) + '.xlsx');

    // Notificación de éxito
    if (typeof Swal !== 'undefined') {
        Swal.fire({
            icon: 'success',
            title: '¡Exportado!',
            text: `Archivo "${nombreArchivo}.xlsx" descargado correctamente.`,
            timer: 2000,
            showConfirmButton: false
        });
    }
}

// ====================== IMPRIMIR REPORTE OFICIAL ======================

/**
 * Genera e imprime un reporte oficial con membrete institucional EsSalud.
 * Oculta sidebars, navbars y columnas de acciones durante la impresión.
 * @param {string} idContenedor - ID del contenedor de la tabla/sección
 * @param {string} tituloReporte - Título del reporte a imprimir
 */
function imprimirReporteOficial(idContenedor, tituloReporte) {
    const sesion = (typeof obtenerSesion === 'function') ? obtenerSesion() : null;
    const usuario = sesion ? (sesion.nombre + ' — ' + (sesion.rol || '')) : 'Usuario del Sistema';
    const ahora = new Date();
    const fechaEmision = ahora.toLocaleDateString('es-PE', { day: '2-digit', month: 'long', year: 'numeric' });
    const horaEmision = ahora.toLocaleTimeString('es-PE', { hour: '2-digit', minute: '2-digit' });

    const contenedor = document.getElementById(idContenedor);
    if (!contenedor) {
        if (typeof Swal !== 'undefined') {
            Swal.fire({ icon: 'warning', title: 'Sin contenido', text: 'No se encontró el contenedor para imprimir.' });
        }
        return;
    }

    // Clonar y limpiar la tabla para impresión
    const contenidoClonado = contenedor.cloneNode(true);

    // Eliminar columnas de "Acciones" del clon
    const headers = contenidoClonado.querySelectorAll('thead th, thead td');
    const colsAEliminar = [];
    headers.forEach((th, idx) => {
        const texto = (th.textContent || '').toLowerCase().trim();
        if (texto.includes('acción') || texto.includes('accion') || texto.includes('boton') || texto.includes('opciones')) {
            colsAEliminar.push(idx);
        }
    });
    colsAEliminar.reverse().forEach(colIdx => {
        contenidoClonado.querySelectorAll('tr').forEach(fila => {
            const celdas = fila.querySelectorAll('th, td');
            if (celdas[colIdx]) celdas[colIdx].remove();
        });
    });

    // Quitar botones internos en celdas
    contenidoClonado.querySelectorAll('button, a.btn, .btn-group').forEach(el => el.remove());

    const ventana = window.open('', '_blank', 'width=900,height=700');
    ventana.document.write(`
        <!DOCTYPE html>
        <html lang="es">
        <head>
            <meta charset="UTF-8">
            <title>${tituloReporte || 'Reporte'} — EsSalud</title>
            <style>
                * { margin: 0; padding: 0; box-sizing: border-box; }
                body { font-family: 'Arial', sans-serif; font-size: 11pt; color: #1a1a1a; }
                .membrete { border-bottom: 3px solid #005BAA; padding-bottom: 14px; margin-bottom: 18px; }
                .membrete-top { display: flex; justify-content: space-between; align-items: center; }
                .membrete-logo { font-size: 1.6rem; font-weight: 900; color: #005BAA; letter-spacing: -1px; }
                .membrete-subtitulo { font-size: 0.9rem; color: #475569; margin-top: 2px; }
                .membrete-sello { background: #003366; color: #fff; padding: 8px 16px; border-radius: 6px; font-size: 0.78rem; font-weight: 700; text-align: right; }
                .titulo-reporte { font-size: 1.25rem; font-weight: 700; color: #003366; margin-bottom: 4px; }
                .meta-reporte { font-size: 0.82rem; color: #64748b; margin-bottom: 16px; }
                table { width: 100%; border-collapse: collapse; font-size: 9.5pt; }
                thead th { background-color: #003366; color: #ffffff; padding: 8px 10px; text-align: left; font-weight: 700; border: 1px solid #002244; }
                tbody tr:nth-child(even) { background-color: #f1f5f9; }
                tbody tr:nth-child(odd) { background-color: #ffffff; }
                tbody td { padding: 7px 10px; border: 1px solid #cbd5e1; vertical-align: middle; }
                .firma-section { margin-top: 40px; display: flex; justify-content: space-between; }
                .firma-box { text-align: center; width: 200px; border-top: 1px solid #334155; padding-top: 8px; font-size: 0.82rem; color: #475569; }
                .footer-reporte { margin-top: 20px; border-top: 1px solid #e2e8f0; padding-top: 8px; font-size: 0.75rem; color: #94a3b8; text-align: center; }
                @media print {
                    body { font-size: 10pt; }
                    thead th { background-color: #003366 !important; color: #fff !important; -webkit-print-color-adjust: exact; }
                }
            </style>
        </head>
        <body>
            <div class="membrete">
                <div class="membrete-top">
                    <div>
                        <div class="membrete-logo">EsSalud</div>
                        <div class="membrete-subtitulo">Seguro Social de Salud del Perú<br>Red Asistencial Lambayeque | Chiclayo</div>
                    </div>
                    <div class="membrete-sello">
                        REPORTE OFICIAL<br>
                        Sistema de Admisión y Citas<br>
                        Red Lambayeque 2026
                    </div>
                </div>
            </div>
            <div class="titulo-reporte">${tituloReporte || 'Reporte del Sistema'}</div>
            <div class="meta-reporte">
                📅 Fecha de emisión: <strong>${fechaEmision}</strong> &nbsp;&bull;&nbsp;
                🕐 Hora: <strong>${horaEmision}</strong> &nbsp;&bull;&nbsp;
                👤 Emitido por: <strong>${usuario}</strong>
            </div>
            ${contenidoClonado.outerHTML}
            <div class="firma-section">
                <div class="firma-box">Responsable del Módulo<br><br>______________________</div>
                <div class="firma-box">Jefatura de Admisión<br><br>______________________</div>
                <div class="firma-box">Sello Institucional<br><br>______________________</div>
            </div>
            <div class="footer-reporte">
                © 2026 EsSalud - Red Prestacional Lambayeque | Sistema de Admisión y Citas Hospitalarias Chiclayo
                &nbsp;·&nbsp; Documento generado automáticamente — No requiere firma física
            </div>
        </body>
        </html>
    `);
    ventana.document.close();
    setTimeout(() => { ventana.focus(); ventana.print(); }, 400);
}

/**
 * Imprime una receta médica o historia clínica con formato oficial.
 * @param {string} pacienteNombre - Nombre del paciente
 * @param {string} pacienteDni - DNI del paciente
 * @param {Object} actoMedico - Datos del acto médico (diagnostico, tratamiento, receta, etc.)
 */
function imprimirRecetaMedica(pacienteNombre, pacienteDni, actoMedico) {
    const sesion = (typeof obtenerSesion === 'function') ? obtenerSesion() : null;
    const medico = sesion ? sesion.nombre : 'Médico Tratante';
    const ahora = new Date();
    const fecha = ahora.toLocaleDateString('es-PE', { day: '2-digit', month: 'long', year: 'numeric' });
    const hora = ahora.toLocaleTimeString('es-PE', { hour: '2-digit', minute: '2-digit' });

    const ventana = window.open('', '_blank', 'width=800,height=700');
    ventana.document.write(`
        <!DOCTYPE html>
        <html lang="es">
        <head>
            <meta charset="UTF-8">
            <title>Receta Médica — EsSalud</title>
            <style>
                * { margin: 0; padding: 0; box-sizing: border-box; }
                body { font-family: Arial, sans-serif; font-size: 11pt; color: #1a1a1a; padding: 20px; }
                .receta-header { border-bottom: 3px solid #005BAA; padding-bottom: 12px; margin-bottom: 16px; display: flex; justify-content: space-between; }
                .receta-logo { font-size: 2rem; font-weight: 900; color: #005BAA; }
                .receta-subtitulo { font-size: 0.85rem; color: #475569; }
                .receta-tipo { background: #003366; color: #fff; padding: 6px 14px; border-radius: 6px; font-weight: 700; font-size: 0.9rem; }
                .paciente-box { background: #f8fafc; border: 1px solid #e2e8f0; border-radius: 8px; padding: 12px 16px; margin-bottom: 16px; }
                .seccion-titulo { font-weight: 700; color: #003366; border-bottom: 1px solid #e2e8f0; padding-bottom: 4px; margin-bottom: 8px; font-size: 0.95rem; }
                .campo { margin-bottom: 10px; }
                .campo label { font-weight: 700; color: #475569; font-size: 0.82rem; display: block; }
                .campo p { border-bottom: 1px dashed #94a3b8; padding-bottom: 4px; min-height: 28px; font-size: 0.95rem; }
                .firma-medico { margin-top: 50px; text-align: right; }
                .firma-medico .linea { border-top: 1px solid #334155; padding-top: 6px; font-size: 0.82rem; display: inline-block; width: 220px; text-align: center; }
                @media print { body { padding: 10px; } }
            </style>
        </head>
        <body>
            <div class="receta-header">
                <div>
                    <div class="receta-logo">EsSalud</div>
                    <div class="receta-subtitulo">Red Asistencial Lambayeque | Chiclayo<br>Sistema de Admisión y Citas Médicas</div>
                </div>
                <div style="text-align:right;">
                    <div class="receta-tipo">📋 RECETA MÉDICA OFICIAL</div>
                    <div style="font-size:0.8rem;color:#64748b;margin-top:6px;">Fecha: ${fecha} — ${hora}</div>
                </div>
            </div>

            <div class="paciente-box">
                <div class="seccion-titulo">DATOS DEL PACIENTE</div>
                <div style="display:flex; gap:20px;">
                    <div style="flex:2;">👤 <strong>${pacienteNombre || '—'}</strong></div>
                    <div style="flex:1;">DNI: <strong>${pacienteDni || '—'}</strong></div>
                    <div style="flex:1;">Fecha: <strong>${fecha}</strong></div>
                </div>
            </div>

            <div class="campo">
                <div class="seccion-titulo">🔬 DIAGNÓSTICO (CIE-10)</div>
                <p>${actoMedico?.diagnostico || '—'}</p>
            </div>

            <div class="campo">
                <div class="seccion-titulo">💊 PRESCRIPCIÓN / TRATAMIENTO</div>
                <p style="min-height:60px; white-space:pre-wrap;">${actoMedico?.tratamiento || '—'}</p>
            </div>

            <div class="campo">
                <div class="seccion-titulo">🧪 INDICACIONES / OBSERVACIONES</div>
                <p style="min-height:40px; white-space:pre-wrap;">${actoMedico?.observaciones || '—'}</p>
            </div>

            ${actoMedico?.derivacion ? `
            <div class="campo">
                <div class="seccion-titulo">🏥 DERIVACIÓN</div>
                <p>${actoMedico.derivacion}</p>
            </div>` : ''}

            <div class="firma-medico">
                <div class="linea">
                    ${medico}<br>
                    <span style="color:#64748b;">Médico Tratante — EsSalud Chiclayo</span>
                </div>
            </div>
        </body>
        </html>
    `);
    ventana.document.close();
    setTimeout(() => { ventana.focus(); ventana.print(); }, 400);
}

// Exportar globalmente
window.exportarTablaAExcel = exportarTablaAExcel;
window.imprimirReporteOficial = imprimirReporteOficial;
window.imprimirRecetaMedica = imprimirRecetaMedica;
