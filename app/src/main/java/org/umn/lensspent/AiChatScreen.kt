package org.umn.lensspent

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.input.ImeAction
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import org.umn.lensspent.ui.components.*
import org.umn.lensspent.ui.markdown.MarkdownText
import org.umn.lensspent.ui.theme.*

@Composable
fun AiChatScreen(
    onNavigateBack: () -> Unit,
    viewModel: AiChatViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val list = rememberLazyListState()
    val scheme = MaterialTheme.colorScheme
    LaunchedEffect(state.messages.size, state.isAwaitingReply, state.availability.notice) {
        val index = state.messages.size + (if (state.isAwaitingReply) 1 else 0)
        list.scrollToItem(index)
    }

    Scaffold(Modifier.imePadding(), bottomBar = {
        Column(Modifier.fillMaxWidth().background(scheme.surfaceContainerLow)
            .navigationBarsPadding().padding(horizontal = Spacing.xl, vertical = Spacing.xs),
            verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            Text("Sends your question and monthly totals by category", style = LensType.label)
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
                verticalAlignment = Alignment.CenterVertically) {
                LensField(state.draft, viewModel::onDraftChange, "Ask about spending",
                    Modifier.weight(1f), singleLine = false, maxLines = 4,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(onSend = { viewModel.send() }))
                LensButton("Send", viewModel::send, enabled = state.canSend, primary = true)
            }
        }
    }) { inset ->
        Column(Modifier.fillMaxSize().padding(inset)) {
            Row(Modifier.fillMaxWidth().padding(horizontal = Spacing.xl, vertical = Spacing.xs),
                horizontalArrangement = Arrangement.SpaceBetween) {
                Text("AI Insights", Modifier.weight(1f), style = LensType.screen)
                LensBack(onNavigateBack)
            }
            LazyColumn(
                Modifier.weight(1f).fillMaxWidth(), state = list,
                contentPadding = PaddingValues(Spacing.xl),
                verticalArrangement = Arrangement.spacedBy(Spacing.md)
            ) {
                item("ai-gate") {
                    val availability = state.availability
                    if (!availability.isKnown) {
                        LensLoading("Checking availability")
                    } else {
                        LensPanel(Modifier.fillMaxWidth()) {
                            Text(if (availability.isAvailable) "AI enabled" else "Optional network feature",
                                style = LensType.row)
                            Text(availability.notice ?: "Only your question and monthly totals by category are sent.",
                                style = LensType.supporting)
                            if (availability.needsConsent) LensButton("Review what is sent", viewModel::onShowDisclosure)
                        }
                    }
                }
                itemsIndexed(state.messages, key = { index, message -> "turn-$index-${message.author}" }) { _, turn ->
                    ChatTurn(turn)
                }
                if (state.isAwaitingReply) item("reply-loading") { LensLoading("Waiting for an AI reply") }
                item("ai-disclaimer") {
                    Text(AiInsightsDisclaimer, style = LensType.supporting, color = scheme.onSurfaceVariant)
                }
            }
        }
    }
    if (state.isShowingDisclosure) {
        AiPrivacyDisclosureDialog(viewModel::onDismissDisclosure, viewModel::onConsentAccepted)
    }
}

@Composable
private fun ChatTurn(message: AiChatMessage) {
    val scheme = MaterialTheme.colorScheme
    val user = message.author == AiChatAuthor.User
    val background = when {
        message.isError -> scheme.errorContainer
        user -> scheme.surfaceContainerHigh
        else -> scheme.surfaceContainer
    }
    Column(Modifier.fillMaxWidth().clip(if (user) LensShape.field else LensShape.panel)
        .background(background).padding(Spacing.lg),
        verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
        Text(if (user) "You" else if (message.isError) "Couldn’t get a reply" else "AI Insights",
            style = LensType.label, color = if (message.isError) scheme.onErrorContainer else scheme.onSurfaceVariant)
        if (user) Text(message.text, style = LensType.body)
        else MarkdownText(message.text, color = if (message.isError) scheme.onErrorContainer else scheme.onSurface)
    }
}

@Composable
internal fun AiPrivacyDisclosureDialog(onDismiss: () -> Unit, onAccept: () -> Unit) {
    LensDialog(AiPrivacyDisclosureTitle, onDismiss, "I understand, enable AI", onAccept, cancelLabel = "Not now") {
        Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            AiPrivacyDisclosureLines.forEach { Text(it, style = LensType.supporting) }
        }
    }
}
