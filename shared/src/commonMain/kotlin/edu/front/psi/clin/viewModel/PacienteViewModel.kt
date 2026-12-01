package edu.front.psi.clin.ui.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation3.runtime.NavBackStack
import edu.front.psi.clin.api.PacienteAPI
import edu.front.psi.clin.api.httpClientManager
import edu.front.psi.clin.api.mensagemParaUsuario
import edu.front.psi.clin.model.Paciente
import edu.front.psi.clin.navigation.PacienteRotas
import edu.front.psi.clin.ui.componentes.CampoValidado
import edu.front.psi.clin.utils.MaskUtils
import edu.front.psi.clin.utils.formatarDataBrasileiraParaIso
import edu.front.psi.clin.utils.formatarDataIsoParaBrasileira
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock

class PacienteViewModel(
    private val mandarMensagem: (String) -> Unit
) : ViewModel() {

    private val httpClient = httpClientManager()
    private val pacienteApi = PacienteAPI(httpClient)

    private val _pacientes = MutableStateFlow<List<Paciente>>(emptyList())

    private val _filtro = MutableStateFlow("")
    val filtro = _filtro.asStateFlow()

    var salvando by mutableStateOf(false)
        private set

    init {
        viewModelScope.launch {
            try {
                _pacientes.value = pacienteApi.carregar()
            } catch (e: Exception) {
                mandarMensagem(e.mensagemParaUsuario("Erro ao carregar pacientes do servidor"))
            }
        }
    }

    fun atualizarFiltro(novoFiltro: String) {
        _filtro.value = novoFiltro
    }

    val pacientesFiltrados = combine(_pacientes, _filtro) { pacientes, filtro ->
        if (filtro.isEmpty()) {
            pacientes
        } else {
            pacientes.filter { it.nome.contains(filtro, ignoreCase = true) }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val backStack = NavBackStack<PacienteRotas>(
        PacienteRotas.Listagem
    )

    val id = mutableStateOf("")
    val nome = CampoValidado()
    val cpf = CampoValidado(formatador = { MaskUtils.aplicarMascaraCpf(it) })
    val dataNascimento = CampoValidado(
        validadorExtra = { texto ->
            val data = try {
                if (texto.matches(Regex("\\d{2}/\\d{2}/\\d{4}"))) {
                    val (dia, mes, ano) = texto.split("/").map(String::toInt)
                    LocalDate(ano, mes, dia)
                } else {
                    LocalDate.parse(texto.substringBefore('T'))
                }
            } catch (_: Exception) {
                null
            }

            val hoje = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date
            val limiteMinimo = hoje.minus(120, DateTimeUnit.YEAR)
            val limiteMaximo = hoje.minus(1, DateTimeUnit.DAY)
            data != null && data in limiteMinimo..limiteMaximo
        },
        mensagemErroPersonalizada = "Data deve estar entre há 120 anos e ontem"
    )

    val email = CampoValidado(
        validadorExtra = { MaskUtils.validarEmail(it) },
        mensagemErroPersonalizada = "E-mail inválido"
    )

    val telefone = CampoValidado(formatador = { MaskUtils.aplicarMascaraTelefone(it) })
    val endereco = CampoValidado()
    val observacoes = CampoValidado()
    val ativo = CampoValidado("true")

    fun salvar() {
        if (salvando) return
        val v1 = nome.validar()
        val v2 = cpf.validar()
        val v3 = dataNascimento.validar()
        val v4 = email.validar()
        val v5 = telefone.validar()
        val v6 = endereco.validar()
        val v7 = ativo.validar()

        if (!(v1 && v2 && v3 && v4 && v5 && v6 && v7)) {
            mandarMensagem("Por favor, corrija os erros no formulário.")
            return
        }
        val dataFormatada = formatarDataBrasileiraParaIso(dataNascimento.valor.value)

        viewModelScope.launch {
            salvando = true
            try {
                val paciente = Paciente(
                    id = id.value.toLongOrNull(),
                    nome = nome.valor.value,
                    cpf = cpf.valor.value,
                    dataNascimento = dataFormatada,
                    email = email.valor.value,
                    telefone = telefone.valor.value,
                    endereco = endereco.valor.value,
                    observacoes = observacoes.valor.value,
                    ativo = ativo.valor.value.toBooleanStrictOrNull() ?: true
                )

                if (id.value.isEmpty()) {
                    pacienteApi.salvar(paciente)
                } else {
                    val idNumber = id.value.toLong()
                    pacienteApi.atualizar(idNumber, paciente)
                }

                _pacientes.value = pacienteApi.carregar()

                val mensagemSucesso = if (id.value.isEmpty()) {
                    "Paciente salvo com sucesso!"
                } else {
                    "Paciente atualizado com sucesso!"
                }

                mandarMensagem(mensagemSucesso)
                limparCampos()

                backStack.clear()
                backStack.add(PacienteRotas.Listagem)
            } catch (e: Exception) {
                mandarMensagem(e.mensagemParaUsuario("Erro ao salvar"))
            } finally {
                salvando = false
            }
        }
    }

    fun apagar(paciente: Paciente) {
        viewModelScope.launch {
            try {
                pacienteApi.apagar(paciente)
                _pacientes.value = pacienteApi.carregar()
                mandarMensagem("Paciente apagado com sucesso!")
            } catch (e: Exception) {
                mandarMensagem(e.mensagemParaUsuario("Erro ao apagar"))
            }
        }
    }

    fun novoPaciente() {
        if (backStack.lastOrNull() != PacienteRotas.Formulario) {
            backStack.add(PacienteRotas.Formulario)
        }
        id.value = ""
        limparCampos()
    }

    fun editar(paciente: Paciente) {
        if (backStack.lastOrNull() != PacienteRotas.Formulario) {
            backStack.add(PacienteRotas.Formulario)
        }
        id.value = paciente.id?.toString() ?: ""
        nome.definir(paciente.nome)
        cpf.definir(paciente.cpf)
        dataNascimento.definir(formatarDataIsoParaBrasileira(paciente.dataNascimento))
        email.definir(paciente.email)
        telefone.definir(paciente.telefone)
        endereco.definir(paciente.endereco)
        observacoes.definir(paciente.observacoes)
        ativo.definir(paciente.ativo.toString())
    }

    fun limparCampos() {
        nome.limpar()
        cpf.limpar()
        dataNascimento.limpar()
        email.limpar()
        telefone.limpar()
        endereco.limpar()
        observacoes.limpar()
        ativo.definir("true")
    }
}