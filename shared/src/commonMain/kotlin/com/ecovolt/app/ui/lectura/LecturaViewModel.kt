package com.ecovolt.app.ui.lectura

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ecovolt.app.data.remote.LecturaRegistrada
import com.ecovolt.app.data.remote.Resultado
import com.ecovolt.app.data.repository.CapturaLectura
import com.ecovolt.app.data.repository.LecturaRepository
import com.ecovolt.app.data.repository.ResultadoLectura
import com.ecovolt.app.model.Lectura
import com.ecovolt.app.model.LecturaPendiente
import com.ecovolt.app.model.MetodoLectura
import com.ecovolt.app.model.Recordatorios
import com.ecovolt.app.model.TipoLectura
import com.ecovolt.app.service.limiteCierreDeLaSemana
import com.ecovolt.app.service.noDespuesDe
import com.ecovolt.app.service.ExtractorLectura
import com.ecovolt.app.service.LectorMedidor
import com.ecovolt.app.service.PasadaOcr
import com.ecovolt.app.service.ResultadoCaptura
import com.ecovolt.app.service.Validador
import com.ecovolt.app.service.ahoraIso
import com.ecovolt.app.service.nuevoUuid
import com.ecovolt.app.service.numeroDeTexto
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// Pasos de la toma de lectura. El ViewModel decide el siguiente y la navegación lo muestra.
enum class PasoLectura { CONFIRMAR, ILEGIBLE, MANUAL, REVISAR, GUARDADA }

// Todo lo que las pantallas de lectura necesitan mostrar. Un solo estado para todo el flujo:
// así el número leído, la foto y el uuidCliente sobreviven al ir y venir entre pantallas.
class LecturaUiState(
    val recordatorios: Recordatorios? = null,       // estado de la semana (GET /recordatorios/pendientes)
    val anterior: Lectura? = null,                  // última lectura registrada (para comparar)
    val cargando: Boolean = false,
    val errorCarga: String? = null,
    val tipo: TipoLectura = TipoLectura.INICIO,
    val revisados: Set<Int> = emptySet(),           // consejos de "Antes de tomar la foto" ya marcados
    val leyendo: Boolean = false,                   // la cámara o el OCR están trabajando
    val uuidCliente: String = "",                   // uno por lectura; se conserva al reintentar
    val capturadaEn: String = "",
    val foto: ByteArray? = null,                    // JPG de 200 KB o menos: se envía con la lectura
    val candidatos: List<String> = emptyList(),     // números que encontró el OCR
    val metodo: MetodoLectura = MetodoLectura.MANUAL,
    val valor: String = "",
    val editandoValor: Boolean = false,             // "Editar" en la pantalla de confirmar
    val errorValor: String? = null,
    val guardando: Boolean = false,
    val mensaje: String? = null,                    // error para mostrar en la pantalla actual
    val motivoRevision: String? = null,             // por qué hay que revisar (local o de la API)
    val guardada: LecturaRegistrada? = null,        // respuesta de la API (pantalla de éxito)
    val guardadaSinEnvio: LecturaPendiente? = null, // sin conexión: quedó en el teléfono (pantalla de éxito)
    val pendientes: List<LecturaPendiente> = emptyList(), // cola sin conexión de esta persona
    val enviandoPendientes: Boolean = false,
    val mensajePendientes: String? = null,
    val exitoPendientes: Boolean = false
) {
    val valorNumero: Double? get() = numeroDeTexto(valor)?.takeIf { it > 0.0 && it < 100_000_000.0 }

    // Con qué se compara: la última pendiente de envío (es más reciente que cualquiera de la API) o la última registrada
    // (sin contar la misma lectura que se está corrigiendo: una atípica no se compara contra sí misma)
    val referencia: Lectura? get() = pendientes.lastOrNull { it.uuidCliente != uuidCliente }?.let {
        Lectura(id = 0, uuidCliente = it.uuidCliente, tipo = it.tipo, valorKwh = it.valorKwh, capturadaEn = it.capturadaEn, metodo = it.metodo)
    } ?: anterior
    val valorAnterior: Double? get() = referencia?.valorKwh

    // Después de una lectura de inicio sigue la de cierre: no se toma otra de inicio mientras siga abierto
    // el plazo del cierre de esa semana (viernes 20:00). Si venció sin cierre, se desbloquea.
    // La API también lo revisa (409 CIERRE_PENDIENTE). Cuenta la última pendiente de envío.
    val inicioBloqueado: Boolean get() = inicioBloqueadoEn(ahoraIso())

    // Hasta cuándo sigue bloqueado el inicio (null si no lo está)
    val limiteCierre: String? get() = referencia?.takeIf { it.tipo == TipoLectura.INICIO }?.let { limiteCierreDeLaSemana(it.capturadaEn) }

    fun inicioBloqueadoEn(ahora: String): Boolean {
        val limite = limiteCierre ?: return false
        return noDespuesDe(ahora, limite)
    }

    // Si el inicio está bloqueado, se propone el cierre
    fun conTipoValido(): LecturaUiState =
        if (inicioBloqueado && tipo == TipoLectura.INICIO) copy(tipo = TipoLectura.CIERRE) else this

    // Diferencia contra la última lectura mientras se escribe
    val diferencia: Double? get() {
        val numero = valorNumero ?: return null
        val previa = valorAnterior ?: return null
        return numero - previa
    }

    val esMenorQueAnterior: Boolean get() = (diferencia ?: 0.0) < 0.0

    fun copy(
        recordatorios: Recordatorios? = this.recordatorios,
        anterior: Lectura? = this.anterior,
        cargando: Boolean = this.cargando,
        errorCarga: String? = this.errorCarga,
        tipo: TipoLectura = this.tipo,
        revisados: Set<Int> = this.revisados,
        leyendo: Boolean = this.leyendo,
        uuidCliente: String = this.uuidCliente,
        capturadaEn: String = this.capturadaEn,
        foto: ByteArray? = this.foto,
        candidatos: List<String> = this.candidatos,
        metodo: MetodoLectura = this.metodo,
        valor: String = this.valor,
        editandoValor: Boolean = this.editandoValor,
        errorValor: String? = this.errorValor,
        guardando: Boolean = this.guardando,
        mensaje: String? = this.mensaje,
        motivoRevision: String? = this.motivoRevision,
        guardada: LecturaRegistrada? = this.guardada,
        guardadaSinEnvio: LecturaPendiente? = this.guardadaSinEnvio,
        pendientes: List<LecturaPendiente> = this.pendientes,
        enviandoPendientes: Boolean = this.enviandoPendientes,
        mensajePendientes: String? = this.mensajePendientes,
        exitoPendientes: Boolean = this.exitoPendientes
    ) = LecturaUiState(
        recordatorios, anterior, cargando, errorCarga, tipo, revisados, leyendo, uuidCliente, capturadaEn, foto,
        candidatos, metodo, valor, editandoValor, errorValor, guardando, mensaje, motivoRevision, guardada,
        guardadaSinEnvio, pendientes, enviandoPendientes, mensajePendientes, exitoPendientes
    )
}

private const val INICIO_BLOQUEADO = "Ya se tomó la lectura de inicio. Antes de otra de inicio, toma la de cierre."
private const val MENOR_QUE_ANTERIOR = "La lectura es menor a la anterior. Revísala antes de guardar."

class LecturaViewModel(
    private val lector: LectorMedidor,
    private val repository: LecturaRepository
) : ViewModel() {

    private val _estado = MutableStateFlow(LecturaUiState())
    val estado: StateFlow<LecturaUiState> = _estado.asStateFlow()

    init {
        cargar()
        // Cola sin conexión: se actualiza sola. Si se envió alguna, se recargan los recordatorios.
        viewModelScope.launch {
            repository.pendientes().collect { lista ->
                val antes = _estado.value.pendientes.size
                _estado.update { it.copy(pendientes = lista).conTipoValido() }
                if (lista.size < antes) cargar()
            }
        }
        viewModelScope.launch {
            repository.enviando.collect { enviando -> _estado.update { it.copy(enviandoPendientes = enviando) } }
        }
    }

    // Recordatorios de la semana y última lectura. Propone el tipo que falta (primero el vencido).
    fun cargar() {
        if (_estado.value.cargando) return
        viewModelScope.launch {
            _estado.update { it.copy(cargando = true, errorCarga = null) }
            val recordatorios = repository.recordatorios()
            val ultimas = repository.ultimas()
            _estado.update { actual ->
                // Sin internet se usa lo último que se cargó
                val datos = (recordatorios as? Resultado.Exito)?.datos ?: actual.recordatorios ?: repository.recordatoriosGuardados()
                val error = listOf(recordatorios, ultimas).firstNotNullOfOrNull { mensajeDe(it) }
                actual.copy(
                    cargando = false,
                    recordatorios = datos,
                    anterior = (ultimas as? Resultado.Exito)?.datos?.ultima ?: actual.anterior ?: repository.ultimasGuardadas()?.ultima,
                    tipo = datos?.siguiente?.tipo ?: actual.tipo,
                    errorCarga = error
                ).conTipoValido()
            }
        }
    }

    private fun mensajeDe(r: Resultado<*>): String? = when (r) {
        is Resultado.Exito, is Resultado.NoAutenticado -> null
        is Resultado.Rechazo -> r.mensaje
        is Resultado.SinConexion -> r.mensaje
    }

    fun elegirTipo(tipo: TipoLectura) {
        _estado.update { if (tipo == TipoLectura.INICIO && it.inicioBloqueado) it else it.copy(tipo = tipo) }
    }

    fun alternarRevisado(indice: Int) {
        _estado.update {
            it.copy(revisados = if (indice in it.revisados) it.revisados - indice else it.revisados + indice)
        }
    }

    // Empieza una lectura nueva: uuidCliente nuevo y sin datos de la anterior
    private fun reiniciarCaptura(metodo: MetodoLectura) {
        _estado.update {
            it.copy(
                uuidCliente = nuevoUuid(), capturadaEn = ahoraIso(), foto = null, candidatos = emptyList(),
                metodo = metodo, valor = "", editandoValor = false, errorValor = null, mensaje = null,
                motivoRevision = null, guardada = null, guardadaSinEnvio = null
            )
        }
    }

    // 1) Foto  2) OCR en el teléfono  3) Si se encontró un número → confirmar; si no → "No pudimos leer la foto"
    fun tomarFoto(irA: (PasoLectura) -> Unit) {
        val actual = _estado.value
        if (actual.leyendo || actual.guardando) return
        reiniciarCaptura(MetodoLectura.OCR)
        _estado.update { it.copy(leyendo = true) }

        lector.capturar { resultado ->
            when (resultado) {
                is ResultadoCaptura.Texto -> {
                    // La lectura anterior ayuda a elegir: el medidor solo avanza
                    val pasadas = resultado.pasadas.ifEmpty { listOf(PasadaOcr.deTexto(resultado.texto)) }
                    val candidatos = ExtractorLectura.candidatos(pasadas, _estado.value.valorAnterior)
                    _estado.update {
                        it.copy(
                            leyendo = false,
                            capturadaEn = ahoraIso(),
                            foto = resultado.foto,
                            candidatos = candidatos,
                            valor = candidatos.firstOrNull() ?: "",
                            metodo = MetodoLectura.OCR
                        )
                    }
                    irA(if (candidatos.isEmpty()) PasoLectura.ILEGIBLE else PasoLectura.CONFIRMAR)
                }
                ResultadoCaptura.Cancelado -> _estado.update { it.copy(leyendo = false) }
                is ResultadoCaptura.Error -> _estado.update { it.copy(leyendo = false, mensaje = resultado.mensaje) }
            }
        }
    }

    // "Capturar a mano" desde el inicio o desde "No pudimos leer la foto" (si hay foto, se conserva)
    fun iniciarManual() {
        val conservarFoto = _estado.value.foto
        reiniciarCaptura(MetodoLectura.MANUAL)
        _estado.update { it.copy(foto = conservarFoto) }
    }

    // "Corregir": el número se escribe a mano y la lectura queda como captura manual
    fun corregirNumero() {
        _estado.update {
            it.copy(metodo = MetodoLectura.MANUAL, editandoValor = false, errorValor = null, mensaje = null, motivoRevision = null)
        }
    }

    // "Corregir lectura" en Revisar lectura: el valor atípico se descarta (deja de estar "Por confirmar")
    // y el número corregido lo reemplaza; se compara contra la lectura anterior real, no contra él.
    fun corregirLectura() {
        val uuid = _estado.value.uuidCliente
        if (uuid.isNotEmpty()) repository.descartarPendiente(uuid)
        _estado.update {
            it.copy(
                metodo = MetodoLectura.MANUAL, editandoValor = true, errorValor = null, mensaje = null, motivoRevision = null,
                pendientes = it.pendientes.filterNot { p -> p.uuidCliente == uuid }
            )
        }
    }

    fun alternarEdicion() {
        _estado.update { it.copy(editandoValor = !it.editandoValor) }
    }

    fun alCambiarValor(valor: String) {
        if (valor.length > 12 || !valor.all { it.isDigit() || it == '.' || it == ',' }) return
        // Si se cambia el número que leyó el OCR, ya no es "de la foto"
        _estado.update {
            it.copy(
                valor = valor, errorValor = null, mensaje = null,
                metodo = if (it.metodo == MetodoLectura.OCR && valor !in it.candidatos) MetodoLectura.MANUAL else it.metodo
            )
        }
    }

    fun usarCandidato(candidato: String) {
        _estado.update { it.copy(valor = candidato, errorValor = null, editandoValor = false, metodo = MetodoLectura.OCR) }
    }

    // "Guardar lectura". Nunca se guarda un valor sin que la persona lo vea: este botón es la confirmación.
    // Si es menor que la última lectura, primero se pasa por "Revisar lectura".
    fun guardar(irA: (PasoLectura) -> Unit) {
        val actual = _estado.value
        if (actual.leyendo || actual.guardando) return

        val error = errorDeValor(actual.valor)
        if (error != null || actual.valorNumero == null) {
            _estado.update { it.copy(errorValor = error ?: "Revisa el número.", editandoValor = true) }
            return
        }
        if (actual.esMenorQueAnterior) {
            _estado.update { it.copy(motivoRevision = MENOR_QUE_ANTERIOR, mensaje = null) }
            irA(PasoLectura.REVISAR)
            return
        }
        enviar(confirmada = false, irA = irA)
    }

    // "Sí, es correcta" en Revisar lectura: se reenvía la misma lectura (mismo uuidCliente) confirmada
    fun confirmarAtipica(irA: (PasoLectura) -> Unit) {
        if (_estado.value.guardando) return
        enviar(confirmada = true, irA = irA)
    }

    private fun errorDeValor(valor: String): String? {
        if (valor.isBlank()) return "Escribe o elige el número del medidor."
        val numero = numeroDeTexto(valor) ?: return "Escribe solo números (puedes usar un punto decimal)."
        if (kotlin.math.abs(numero * 100 - kotlin.math.round(numero * 100)) > 1e-6) return "Usa máximo 2 decimales."
        return Validador.validarLectura(numero.toString())
    }

    private fun enviar(confirmada: Boolean, irA: (PasoLectura) -> Unit) {
        val actual = _estado.value
        val valor = actual.valorNumero ?: return
        if (actual.tipo == TipoLectura.INICIO && actual.inicioBloqueado) {
            _estado.update { it.copy(mensaje = INICIO_BLOQUEADO) }
            return
        }
        val captura = CapturaLectura(
            uuidCliente = actual.uuidCliente.ifEmpty { nuevoUuid() },
            tipo = actual.tipo,
            valorKwh = valor,
            metodo = actual.metodo,
            capturadaEn = actual.capturadaEn.ifEmpty { ahoraIso() },
            foto = actual.foto
        )
        viewModelScope.launch {
            _estado.update { it.copy(guardando = true, mensaje = null, uuidCliente = captura.uuidCliente, capturadaEn = captura.capturadaEn) }
            when (val r = repository.registrar(captura, confirmada)) {
                is ResultadoLectura.Guardada -> {
                    _estado.update {
                        it.copy(
                            guardando = false, guardada = r.registro, anterior = r.registro.lectura, foto = null,
                            candidatos = emptyList(), valor = "", motivoRevision = null, revisados = emptySet()
                        )
                    }
                    irA(PasoLectura.GUARDADA)
                    cargar()
                }
                is ResultadoLectura.Atipica -> {
                    _estado.update { it.copy(guardando = false, motivoRevision = r.motivo) }
                    irA(PasoLectura.REVISAR)
                }
                is ResultadoLectura.Rechazada -> _estado.update {
                    it.copy(guardando = false, mensaje = r.campos["valorKwh"] ?: r.mensaje)
                }
                // La navegación ya regresa al login (ApiClient avisa que la sesión venció)
                ResultadoLectura.SesionVencida -> _estado.update { it.copy(guardando = false) }
                // Sin conexión: quedó en el teléfono y se enviará después (pantalla de éxito con el aviso)
                ResultadoLectura.Pendiente -> {
                    val sinEnvio = LecturaPendiente(
                        captura.uuidCliente, captura.tipo, captura.valorKwh, captura.metodo, captura.capturadaEn,
                        confirmada, com.ecovolt.app.model.EstadoPendiente.PENDIENTE, null
                    )
                    _estado.update {
                        it.copy(
                            guardando = false, guardada = null, guardadaSinEnvio = sinEnvio, foto = null,
                            candidatos = emptyList(), valor = "", motivoRevision = null, revisados = emptySet()
                        )
                    }
                    irA(PasoLectura.GUARDADA)
                }
            }
        }
    }

    // ---------------------------------------------------------------- Pendientes de envío

    // Botón "Enviar pendientes"
    fun enviarPendientes() {
        if (_estado.value.enviandoPendientes) return
        viewModelScope.launch {
            _estado.update { it.copy(mensajePendientes = null) }
            val r = repository.enviarPendientes()
            _estado.update { it.copy(mensajePendientes = r.mensaje, exitoPendientes = r.exito) }
        }
    }

    // Lectura atípica que estaba en la cola: "Sí, es correcta" la reenvía confirmada
    fun confirmarPendiente(uuidCliente: String) {
        viewModelScope.launch {
            val r = repository.confirmarPendiente(uuidCliente)
            _estado.update { it.copy(mensajePendientes = r.mensaje, exitoPendientes = r.exito) }
        }
    }

    fun descartarPendiente(uuidCliente: String) {
        repository.descartarPendiente(uuidCliente)
        _estado.update { it.copy(mensajePendientes = null) }
    }
}
