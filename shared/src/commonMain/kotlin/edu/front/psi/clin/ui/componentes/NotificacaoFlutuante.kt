package edu.front.psi.clin.ui.componentes

import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import edu.front.psi.clin.ui.theme.BordaErro
import edu.front.psi.clin.ui.theme.FundoErro
import edu.front.psi.clin.ui.theme.FundoSucesso
import edu.front.psi.clin.ui.theme.TextoErro
import edu.front.psi.clin.ui.theme.VerdeSuave
import edu.front.psi.clin.ui.theme.VerdeSucesso
import edu.front.psi.clin.utils.MensagemFeedbackUtils

@Composable
fun NotificacaoFlutuante(
    mensagem: String?,
    modifier: Modifier = Modifier
) {
    var mensagemExibida by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(mensagem) {
        if (!mensagem.isNullOrEmpty()) {
            mensagemExibida = mensagem
        }
    }

    val ehErro = mensagemExibida?.let(MensagemFeedbackUtils::ehErro) == true

    Box(
        modifier = modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .padding(24.dp),
        contentAlignment = Alignment.BottomEnd
    ) {
        AnimatedVisibility(
            visible = !mensagem.isNullOrEmpty(),
            enter = fadeIn() + slideInVertically { it / 2 },
            exit = fadeOut() + slideOutVertically { it / 2 }
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (ehErro) FundoErro else FundoSucesso,
                shadowElevation = 8.dp,
                border = BorderStroke(1.dp, if (ehErro) BordaErro else VerdeSuave),
                modifier = Modifier.widthIn(max = 460.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = if (ehErro) "!" else "✓",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        color = if (ehErro) TextoErro else VerdeSucesso,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = mensagemExibida ?: "",
                        style = MaterialTheme.typography.bodyLarge,
                        color = if (ehErro) TextoErro else VerdeSucesso,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                }
            }
        }
    }
}