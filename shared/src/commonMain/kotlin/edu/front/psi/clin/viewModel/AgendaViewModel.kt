package edu.front.psi.clin.ui.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation3.runtime.NavBackStack
import edu.front.psi.clin.api.*
import edu.front.psi.clin.model.*
import edu.front.psi.clin.model.enums.AgendaStatus
import edu.front.psi.clin.model.enums.DiaSemana
import edu.front.psi.clin.navigation.AgendaRotas
import edu.front.psi.clin.ui.componentes.CampoValidado
import edu.front.psi.clin.utils.MaskUtils
import edu.front.psi.clin.utils.dataIsoParte
import edu.front.psi.clin.utils.duracaoEmMinutos
import edu.front.psi.clin.utils.formatarDataIsoParaBrasileira
import edu.front.psi.clin.utils.formatarHora
import edu.front.psi.clin.utils.horaCurtaIsoParte
import edu.front.psi.clin.utils.horaEmMinutos
import edu.front.psi.clin.utils.toLocalDateOrNull
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock

data class HorarioAgendamento(
    val inicio: String,
    val fim: String
)

class AgendaViewModel(
    private val mandarMensagem: (String) -> Unit
) : ViewModel() {

    private val httpClient = httpClientManager()
    private val agendaApi = AgendaAPI(httpClient)
    private val pacienteApi = PacienteAPI(httpClient)
    private val psicologoApi = PsicologoAPI(httpClient)
    private val salaApi = SalaAtendimentoAPI(httpClient)
    private val tipoAtendimentoApi = TipoAtendimentoAPI(httpClient)
    private val convenioAPI = ConvenioAPI(httpClient)
    private val horarioDisponivelApi = HorarioDisponivelAPI(httpClient)
    private val bloqueioAgendaApi = BloqueioAgendaAPI(httpClient)

    private val _agendamentos = MutableStateFlow<List<Agenda>>(emptyList())
    val agendamentos = _agendamentos.asStateFlow()

    private val _filtro = MutableStateFlow("")
    val filtro = _filtro.asStateFlow()

    private val _pacientes = MutableStateFlow<List<Paciente>>(emptyList())
    val pacientes = _pacientes.asStateFlow()

    private val _psicologos = MutableStateFlow<List<Psicologo>>(emptyList())
    val psicologos = _psicologos.asStateFlow()

    private val _salas = MutableStateFlow<List<SalaAtendimento>>(emptyList())
    val salas = _salas.asStateFlow()

    private val _tiposAtendimento = MutableStateFlow<List<TipoAtendimento>>(emptyList())
    val tiposAtendimento = _tiposAtendimento.asStateFlow()

    private val _convenios = MutableStateFlow<List<Convenio>>(emptyList())
    val convenios = _convenios.asStateFlow()

    private val _horariosDisponiveis = MutableStateFlow<List<HorarioDisponivel>>(emptyList())
    val horariosDisponiveis = _horariosDisponiveis.asStateFlow()

    private val _bloqueios = MutableStateFlow<List<BloqueioAgenda>>(emptyList())

    private val _psicologoFiltro = MutableStateFlow("Todos")
    val psicologoFiltro = _psicologoFiltro.asStateFlow()

    private val _statusFiltro = MutableStateFlow("Todos")
    val statusFiltro = _statusFiltro.asStateFlow()

    private var carregamentoDadosFormulario: Job? = null

    var salvando by mutableStateOf(false)
        private set

    fun filtrarPorStatus(status: String) {
        _statusFiltro.value = status
    }

    fun filtrarPorPsicologo(nome: String) {
        _psicologoFiltro.value = nome
    }

    fun atualizarDisponibilidade() {
        viewModelScope.launch {
            try {
                _horariosDisponiveis.value = horarioDisponivelApi.carregar()
                _bloqueios.value = bloqueioAgendaApi.carregar()
                _agendamentos.value = agendaApi.carregar()
            } catch (e: Exception) {
                mandarMensagem(e.mensagemParaUsuario("Erro ao atualizar a disponibilidade"))
            }
        }
    }

    init {
        carregarDadosFormulario()
    }

    fun carregarDadosFormulario() {
        if (carregamentoDadosFormulario?.isActive == true) return

        carregamentoDadosFormulario = viewModelScope.launch {
            try {
                _agendamentos.value = agendaApi.carregar()
                val pacientesAtualizados = pacienteApi.carregar()
                _pacientes.value = pacientesAtualizados
                if (
                    id.value.isEmpty() &&
                    pacienteId != null &&
                    pacientesAtualizados.none { it.id == pacienteId && it.ativo }
                ) {
                    pacienteId = null
                    erroPaciente = false
                }
                _psicologos.value = psicologoApi.carregar()
                _salas.value = salaApi.carregar()
                _tiposAtendimento.value = tipoAtendimentoApi.carregar()
                _convenios.value = convenioAPI.carregar()
                _horariosDisponiveis.value = horarioDisponivelApi.carregar()
                _bloqueios.value = bloqueioAgendaApi.carregar()
            } catch (e: Exception) {
                mandarMensagem(e.mensagemParaUsuario("Erro ao carregar dados do servidor"))
            } finally {
                carregamentoDadosFormulario = null
            }
        }
    }

    fun atualizarFiltro(novoFiltro: String) {
        _filtro.value = novoFiltro
    }

    val agendamentosFiltrados = combine(
        _agendamentos,
        _filtro,
        _psicologoFiltro,
        _statusFiltro
    ) { agendamentos, filtro, psicologoFiltro, statusFiltro ->
        agendamentos.filter { item ->
            val filtroTexto =
                filtro.isBlank() ||
                    item.observacoes?.contains(filtro, true) == true ||
                    item.status.rotulo.contains(filtro, true) ||
                    item.status.name.contains(filtro, true)

            val filtroPsicologo =
                psicologoFiltro == "Todos" ||
                    _psicologos.value.firstOrNull {
                        it.nome == psicologoFiltro
                    }?.id == item.psicologoId

            val filtroStatus =
                statusFiltro == "Todos" ||
                    item.status.name.equals(statusFiltro, true) ||
                    item.status.rotulo.equals(statusFiltro, true)

            filtroTexto && filtroPsicologo && filtroStatus
        }
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList()
    )

    val backStack = NavBackStack<AgendaRotas>(
        AgendaRotas.Listagem
    )

    val id = mutableStateOf("")
    var pacienteId by mutableStateOf<Long?>(null)
        private set
    var psicologoId by mutableStateOf<Long?>(null)
        private set
    var salaId by mutableStateOf<Long?>(null)
        private set
    var tipoAtendimentoId by mutableStateOf<Long?>(null)
        private set
    var convenioId by mutableStateOf<Long?>(null)
        private set

    var erroPaciente by mutableStateOf(false)
        private set
    var erroPsicologo by mutableStateOf(false)
        private set
    var erroSala by mutableStateOf(false)
        private set
    var erroTipoAtendimento by mutableStateOf(false)
        private set
    var erroConvenio by mutableStateOf(false)
        private set

    val dataAtendimento = CampoValidado()
    val horaInicio = CampoValidado(formatador = { MaskUtils.aplicarMascaraHora(it) })
    val horaFim = CampoValidado(formatador = { MaskUtils.aplicarMascaraHora(it) })

    val status = CampoValidado(AgendaStatus.AGENDADO.name)
    val observacoes = CampoValidado()
    val ativo = CampoValidado("true")

    fun selecionarPaciente(idSelecionado: Long?) {
        pacienteId = idSelecionado
        erroPaciente = idSelecionado == null
    }

    fun selecionarPsicologo(idSelecionado: Long?) {
        psicologoId = idSelecionado
        erroPsicologo = idSelecionado == null
    }

    fun selecionarTipoAtendimento(idSelecionado: Long?) {
        tipoAtendimentoId = idSelecionado
        erroTipoAtendimento = idSelecionado == null
    }

    fun selecionarConvenio(idSelecionado: Long?) {
        convenioId = idSelecionado
        erroConvenio = idSelecionado == null
    }

    fun selecionarSala(idSelecionado: Long?) {
        salaId = idSelecionado
        erroSala = idSelecionado == null
    }

    fun limparSelecaoSala() {
        salaId = null
        erroSala = false
    }

    fun validarDadosAtendimento(): Boolean {
        erroPaciente = pacienteId == null
        erroPsicologo = psicologoId == null
        erroTipoAtendimento = tipoAtendimentoId == null
        erroConvenio = convenioId == null

        if (erroPaciente || erroPsicologo || erroTipoAtendimento || erroConvenio) {
            mandarMensagem("Preencha todos os campos obrigatórios.")
            return false
        }
        return true
    }

    fun validarDataHorario(
        datasDisponiveis: List<LocalDate>,
        dataSelecionada: LocalDate?,
        horariosDisponiveis: List<HorarioAgendamento>,
        horarioSelecionado: HorarioAgendamento?
    ): Boolean {
        val v1 = datasDisponiveis.isNotEmpty()
        val v2 = dataSelecionada != null
        val v3 = horariosDisponiveis.isNotEmpty()
        val v4 = horarioSelecionado != null

        if (!v1) {
            mandarMensagem("Não há datas disponíveis. Selecione outro psicólogo ou atendimento.")
            return false
        }
        if (!v2) {
            mandarMensagem("Selecione uma data para continuar.")
            return false
        }
        if (!v3) {
            mandarMensagem("Não há horários livres para esta data. Selecione outra data.")
            return false
        }
        if (!v4) {
            mandarMensagem("Selecione um horário para continuar.")
            return false
        }
        return true
    }

    fun validarSalaEHorario(
        salasDisponiveis: List<SalaAtendimento>,
        horarioSelecionado: HorarioAgendamento?
    ): Boolean {
        val v1 = horarioSelecionado != null
        val salaSelecionadaDisponivel = salasDisponiveis.any { it.id == salaId }

        if (!v1) {
            mandarMensagem("Este horário não está mais disponível. Selecione outro.")
            return false
        }
        if (salasDisponiveis.isEmpty()) {
            erroSala = false
            mandarMensagem("Não há sala disponível. Escolha outra data e horário.")
            return false
        }
        if (!salaSelecionadaDisponivel) {
            erroSala = true
            mandarMensagem("Selecione uma sala disponível para continuar.")
            return false
        }
        erroSala = false
        return true
    }

    fun validarDisponibilidadeSala(
        salasDisponiveis: List<SalaAtendimento>,
        horarioSelecionado: HorarioAgendamento?
    ): Boolean {
        if (horarioSelecionado == null) {
            mandarMensagem("Selecione uma data e um horário disponíveis para continuar.")
            return false
        }
        if (salasDisponiveis.isEmpty()) {
            mandarMensagem("Não há sala disponível. Escolha outra data e horário.")
            return false
        }
        return true
    }

    fun diasDisponiveis(psicologoId: Long, tipoAtendimentoId: Long): List<LocalDate> {
        val hoje = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date
        val datas = (0..60)
            .map { hoje.plus(it, DateTimeUnit.DAY) }
            .filter { data -> buscarHorariosDisponiveis(data, psicologoId, tipoAtendimentoId).isNotEmpty() }
        val dataAtual = agendaEmEdicao()
            ?.dataHoraInicio
            ?.dataIsoParte()
            ?.toLocalDateOrNull()
        return (datas + listOfNotNull(dataAtual)).distinct().sorted()
    }

    fun buscarHorariosDisponiveis(
        data: LocalDate,
        psicologoId: Long,
        tipoAtendimentoId: Long
    ): List<HorarioAgendamento> {
        val diaSemana = when (data.dayOfWeek.ordinal) {
            0 -> DiaSemana.SEGUNDA
            1 -> DiaSemana.TERCA
            2 -> DiaSemana.QUARTA
            3 -> DiaSemana.QUINTA
            4 -> DiaSemana.SEXTA
            5 -> DiaSemana.SABADO
            else -> DiaSemana.DOMINGO
        }.name
        val duracao = _tiposAtendimento.value
            .firstOrNull { it.id == tipoAtendimentoId }
            ?.duracao
            ?.let(::duracaoEmMinutos)
            ?: return emptyList()
        if (duracao <= 0) return emptyList()

        val agora = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault())
        val minutosAgora = agora.hour * 60 + agora.minute

        val horarios = _horariosDisponiveis.value
            .asSequence()
            .filter {
                it.ativo &&
                    it.psicologoId == psicologoId &&
                    it.diaSemana.equals(diaSemana, ignoreCase = true)
            }
            .flatMap { horario ->
                val inicioFaixa = horaEmMinutos(horario.horaInicio) ?: return@flatMap emptySequence()
                val fimFaixa = horaEmMinutos(horario.horaFim) ?: return@flatMap emptySequence()
                if (fimFaixa <= inicioFaixa) return@flatMap emptySequence()

                generateSequence(inicioFaixa) { inicio ->
                    (inicio + duracao).takeIf { fim -> fim <= fimFaixa }?.let { inicio + duracao }
                }
                    .takeWhile { it + duracao <= fimFaixa }
                    .filter { inicio ->
                        val fim = inicio + duracao
                        (data > agora.date || data == agora.date && inicio > minutosAgora) &&
                            !temConflitoComBloqueio(data, inicio, fim, psicologoId) &&
                            !temConflitoComAgendamento(
                                agendamentos = _agendamentos.value,
                                data = data,
                                inicio = inicio,
                                fim = fim,
                                psicologoId = psicologoId
                            )
                    }
                    .map { inicio ->
                        HorarioAgendamento(
                            inicio = formatarHora(inicio),
                            fim = formatarHora(inicio + duracao)
                        )
                    }
            }
            .distinctBy { it.inicio }
            .sortedBy { it.inicio }
            .toList()

        val agendaAtual = agendaEmEdicao()?.takeIf {
            it.psicologoId == psicologoId && it.dataHoraInicio.dataIsoParte() == data.toString()
        }
        val inicioAtual = agendaAtual
            ?.dataHoraInicio
            ?.horaCurtaIsoParte()
            ?.let(::horaEmMinutos)
        val fimAtual = agendaAtual
            ?.dataHoraFim
            ?.horaCurtaIsoParte()
            ?.let(::horaEmMinutos)
        val horarioAtual = if (
            inicioAtual != null &&
            fimAtual != null &&
            fimAtual - inicioAtual == duracao &&
            !temConflitoComBloqueio(data, inicioAtual, fimAtual, psicologoId) &&
            !temConflitoComAgendamento(
                agendamentos = _agendamentos.value,
                data = data,
                inicio = inicioAtual,
                fim = fimAtual,
                psicologoId = psicologoId
            )
        ) {
            HorarioAgendamento(formatarHora(inicioAtual), formatarHora(fimAtual))
        } else {
            null
        }

        return (horarios + listOfNotNull(horarioAtual))
            .distinctBy { it.inicio }
            .sortedBy { it.inicio }
    }

    fun salasDisponiveis(data: LocalDate, horario: HorarioAgendamento): List<SalaAtendimento> {
        val inicio = horaEmMinutos(horario.inicio) ?: return emptyList()
        val fim = horaEmMinutos(horario.fim) ?: return emptyList()
        val disponiveis = _salas.value.filter { sala ->
            sala.ativo && !temConflitoComAgendamento(
                agendamentos = _agendamentos.value,
                data = data,
                inicio = inicio,
                fim = fim,
                salaId = sala.id
            )
        }
        val salaAtual = agendaEmEdicao()?.takeIf { agenda ->
            agenda.dataHoraInicio.dataIsoParte() == data.toString() &&
                agenda.dataHoraInicio.horaCurtaIsoParte() == horario.inicio &&
                agenda.dataHoraFim.horaCurtaIsoParte() == horario.fim
        }?.let { agenda ->
            _salas.value.firstOrNull { sala ->
                sala.id == agenda.salaId &&
                    !temConflitoComAgendamento(
                        agendamentos = _agendamentos.value,
                        data = data,
                        inicio = inicio,
                        fim = fim,
                        salaId = sala.id
                    )
            }
        }
        return (disponiveis + listOfNotNull(salaAtual)).distinctBy { it.id }
    }

    private fun agendaEmEdicao(): Agenda? =
        id.value.toLongOrNull()?.let { idEdicao ->
            _agendamentos.value.firstOrNull { it.id == idEdicao }
        }

    private fun temConflitoComBloqueio(
        data: LocalDate,
        inicio: Int,
        fim: Int,
        psicologoId: Long
    ): Boolean {
        val inicioAgendamento = "${data}T${formatarHora(inicio)}:00"
        val fimAgendamento = "${data}T${formatarHora(fim)}:00"
        return _bloqueios.value.any { bloqueio ->
            val inicioBloqueio = bloqueio.dataHoraInicio
            val fimBloqueio = bloqueio.dataHoraFim
            bloqueio.ativo &&
                bloqueio.psicologoId == psicologoId &&
                inicioBloqueio != null && fimBloqueio != null &&
                inicioAgendamento < fimBloqueio && fimAgendamento > inicioBloqueio
        }
    }

    fun salvar(onDisponibilidadeIndisponivel: () -> Unit = {}) {
        if (salvando) return

        val pacienteSelecionado = pacienteId
        val psicologoSelecionado = psicologoId
        val tipoSelecionado = tipoAtendimentoId
        val convenioSelecionado = convenioId
        val salaSelecionada = salaId

        erroPaciente = pacienteSelecionado == null
        erroPsicologo = psicologoSelecionado == null
        erroTipoAtendimento = tipoSelecionado == null
        erroConvenio = convenioSelecionado == null
        erroSala = salaSelecionada == null

        if (
            pacienteSelecionado == null ||
            psicologoSelecionado == null ||
            tipoSelecionado == null ||
            convenioSelecionado == null ||
            salaSelecionada == null
        ) {
            mandarMensagem("Selecione paciente, psicólogo, atendimento, convênio e sala.")
            return
        }

        val vData = dataAtendimento.validar()
        val vInicio = horaInicio.validar()
        val vFim = horaFim.validar()

        if (!(vData && vInicio && vFim)) {
            mandarMensagem("Por favor, preencha a data e os horários de início e fim.")
            return
        }

        val data = dataAtendimento.valor.value.toLocalDateOrNull()
        val inicioMinutos = horaEmMinutos(horaInicio.valor.value)
        val fimMinutos = horaEmMinutos(horaFim.valor.value)
        val tipoAtendimento = _tiposAtendimento.value.firstOrNull { it.id == tipoSelecionado }
        val duracao = tipoAtendimento?.duracao?.let(::duracaoEmMinutos)
        val hoje = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date

        if (data == null || inicioMinutos == null || fimMinutos == null || duracao == null) {
            mandarMensagem("Data, horários ou duração do atendimento inválidos.")
            return
        }
        if (data < hoje) {
            mandarMensagem("Não é possível agendar em uma data passada.")
            return
        }
        val agora = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault())
        if (data == hoje && inicioMinutos <= agora.hour * 60 + agora.minute) {
            mandarMensagem("Não é possível agendar em um horário que já passou.")
            return
        }
        if (fimMinutos <= inicioMinutos || fimMinutos - inicioMinutos != duracao) {
            mandarMensagem("O horário deve respeitar a duração do tipo de atendimento.")
            return
        }
        val statusSelecionado = AgendaStatus.deValorApi(status.valor.value)
        if (id.value.isEmpty() && statusSelecionado !in AgendaStatus.opcoesNovoAgendamento) {
            mandarMensagem("Para novos agendamentos, selecione Agendado ou Confirmado.")
            return
        }

        viewModelScope.launch {
            salvando = true
            try {
                val agendamentosAtualizados = agendaApi.carregar()
                _agendamentos.value = agendamentosAtualizados
                _horariosDisponiveis.value = horarioDisponivelApi.carregar()
                _bloqueios.value = bloqueioAgendaApi.carregar()
                _salas.value = salaApi.carregar()

                val horariosValidos = buscarHorariosDisponiveis(
                    data,
                    psicologoSelecionado,
                    tipoSelecionado
                )
                if (horariosValidos.none { it.inicio == horaInicio.valor.value && it.fim == horaFim.valor.value }) {
                    horaInicio.limpar()
                    horaFim.limpar()
                    limparSelecaoSala()
                    onDisponibilidadeIndisponivel()
                    return@launch
                }

                val salasValidas = salasDisponiveis(
                    data,
                    HorarioAgendamento(horaInicio.valor.value, horaFim.valor.value)
                )
                if (salasValidas.none { it.id == salaSelecionada }) {
                    limparSelecaoSala()
                    onDisponibilidadeIndisponivel()
                    return@launch
                }

                val dataFormatada = data.toString()
                val inicioFormatado = "${dataFormatada}T${horaInicio.valor.value}:00"
                val fimFormatado = "${dataFormatada}T${horaFim.valor.value}:00"

                val agenda = Agenda(
                    id = id.value.toLongOrNull(),
                    pacienteId = pacienteSelecionado,
                    psicologoId = psicologoSelecionado,
                    salaId = salaSelecionada,
                    tipoAtendimentoId = tipoSelecionado,
                    convenioId = convenioSelecionado,
                    dataHoraInicio = inicioFormatado,
                    dataHoraFim = fimFormatado,
                    status = statusSelecionado,
                    observacoes = observacoes.valor.value.ifEmpty { null },
                    ativo = ativo.valor.value.toBooleanStrictOrNull() ?: true
                )

                if (id.value.isEmpty()) {
                    agendaApi.salvar(agenda)
                } else {
                    agendaApi.atualizar(id.value.toLong(), agenda)
                }

                _agendamentos.value = agendaApi.carregar()

                val mensagemSucesso = if (id.value.isEmpty()) {
                    "Agendamento salvo com sucesso!"
                } else {
                    "Agendamento atualizado com sucesso!"
                }

                mandarMensagem(mensagemSucesso)
                limparCampos()

                backStack.clear()
                backStack.add(AgendaRotas.Listagem)
            } catch (e: Exception) {
                mandarMensagem(e.mensagemParaUsuario("Erro ao salvar"))
            } finally {
                salvando = false
            }
        }
    }

    fun alterarStatus(
        agenda: Agenda,
        novoStatus: AgendaStatus
    ) {
        viewModelScope.launch {
            try {
                val atualizado = agenda.copy(status = novoStatus)
                agendaApi.atualizar(
                    agenda.id!!,
                    atualizado
                )
                _agendamentos.value = agendaApi.carregar()
            } catch (e: Exception) {
                mandarMensagem(e.mensagemParaUsuario("Erro ao alterar status"))
            }
        }
    }

    private fun temConflitoComAgendamento(
        agendamentos: List<Agenda>,
        data: LocalDate,
        inicio: Int,
        fim: Int,
        psicologoId: Long? = null,
        salaId: Long? = null
    ): Boolean = agendamentos.any { agendamento ->
        val ocupaHorario = agendamento.ativo && agendamento.status != AgendaStatus.CANCELADO
        val mesmoRecurso = when {
            psicologoId != null -> agendamento.psicologoId == psicologoId
            salaId != null -> agendamento.salaId == salaId
            else -> false
        }
        val inicioExistente = horaEmMinutos(agendamento.dataHoraInicio.horaCurtaIsoParte())
        val fimExistente = horaEmMinutos(agendamento.dataHoraFim.horaCurtaIsoParte())

        agendamento.id?.toString() != id.value &&
            ocupaHorario &&
            mesmoRecurso &&
            agendamento.dataHoraInicio.dataIsoParte() == data.toString() &&
            inicioExistente != null &&
            fimExistente != null &&
            inicio < fimExistente &&
            fim > inicioExistente
    }

    fun limparCampos() {
        pacienteId = null
        psicologoId = null
        salaId = null
        tipoAtendimentoId = null
        convenioId = null

        erroPaciente = false
        erroPsicologo = false
        erroSala = false
        erroTipoAtendimento = false
        erroConvenio = false

        dataAtendimento.limpar()
        horaInicio.limpar()
        horaFim.limpar()
        if (id.value.isEmpty()) {
            status.definir(AgendaStatus.AGENDADO.name)
        }
        observacoes.limpar()
        ativo.definir("true")
    }

    fun apagar(agenda: Agenda) {
        viewModelScope.launch {
            try {
                agendaApi.apagar(agenda)
                _agendamentos.value = agendaApi.carregar()
                mandarMensagem("Agendamento apagado com sucesso!")
            } catch (e: Exception) {
                mandarMensagem(e.mensagemParaUsuario("Erro ao apagar"))
            }
        }
    }

    fun novoAgendamento() {
        if (backStack.lastOrNull() != AgendaRotas.Formulario) {
            backStack.add(AgendaRotas.Formulario)
        }
        id.value = ""
        limparCampos()
    }

    fun editar(agenda: Agenda) {
        if (backStack.lastOrNull() != AgendaRotas.Formulario) {
            backStack.add(AgendaRotas.Formulario)
        }
        id.value = agenda.id?.toString() ?: ""

        pacienteId = agenda.pacienteId
        erroPaciente = false

        psicologoId = agenda.psicologoId
        erroPsicologo = false

        salaId = agenda.salaId
        erroSala = false

        tipoAtendimentoId = agenda.tipoAtendimentoId
        erroTipoAtendimento = false

        convenioId = agenda.convenioId
        erroConvenio = false

        val dataIso = agenda.dataHoraInicio.dataIsoParte()
        val horaInicioIso = agenda.dataHoraInicio.horaCurtaIsoParte()
        val horaFimIso = agenda.dataHoraFim.horaCurtaIsoParte()

        if (dataIso.split("-").size == 3) {
            dataAtendimento.definir(formatarDataIsoParaBrasileira(dataIso))
        }
        if (horaInicioIso.isNotEmpty()) horaInicio.definir(horaInicioIso)
        if (horaFimIso.isNotEmpty()) horaFim.definir(horaFimIso)

        status.definir(agenda.status.name)
        observacoes.definir(agenda.observacoes ?: "")
        ativo.definir(agenda.ativo.toString())
    }
}