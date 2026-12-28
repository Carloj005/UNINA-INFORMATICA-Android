package it.unina.informatica.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import it.unina.informatica.app.BuildConfig
import it.unina.informatica.app.data.model.CourseDto
import it.unina.informatica.app.data.model.DeviceCodePrompt
import it.unina.informatica.app.ui.GoogleCloudState
import it.unina.informatica.app.ui.components.HeroTranslucentButton
import it.unina.informatica.app.ui.components.SystemIntents
import it.unina.informatica.app.ui.components.UninaPillButton
import it.unina.informatica.app.ui.components.UninaSoftField
import it.unina.informatica.app.ui.screens.showcase.AppShowcaseScreen
import it.unina.informatica.app.ui.theme.ArchivoFonts
import it.unina.informatica.app.ui.theme.LocalDesignColors
import it.unina.informatica.app.ui.theme.LocalIsDarkTheme

enum class FirstRunStep {
    INTRO,
    ACCOUNT,
    ACADEMIC,
}

object FirstRunSpec {
    fun initialStep(introSeen: Boolean): FirstRunStep =
        if (introSeen) FirstRunStep.ACCOUNT else FirstRunStep.INTRO

    fun previousStep(current: FirstRunStep): FirstRunStep? = when (current) {
        FirstRunStep.INTRO -> null
        FirstRunStep.ACCOUNT -> FirstRunStep.INTRO
        FirstRunStep.ACADEMIC -> FirstRunStep.ACCOUNT
    }
}

@Composable
fun FirstRunFlowScreen(
    initialIntroSeen: Boolean,
    courses: List<CourseDto>,
    isSyncing: Boolean,
    googleCloudState: GoogleCloudState,
    isGithubLoggedIn: Boolean,
    githubUsername: String,
    devicePrompt: DeviceCodePrompt?,
    oauthMessage: String?,
    onMarkIntroSeen: () -> Unit,
    onSignInWithGoogle: (onCompleted: (restoredExistingBackup: Boolean) -> Unit) -> Unit,
    onStartGithubLogin: (customClientId: String) -> Unit,
    onRestoreGithubGist: () -> Unit,
    onRetrySync: () -> Unit,
    onFinishAcademic: (year: Int, channel: String, pinned: Set<String>) -> Unit,
) {
    var step by rememberSaveable { mutableStateOf(FirstRunSpec.initialStep(initialIntroSeen)) }

    when (step) {
        FirstRunStep.INTRO -> {
            AppShowcaseScreen(
                replayOnly = false,
                onFinishOrSkip = {
                    onMarkIntroSeen()
                    step = FirstRunStep.ACCOUNT
                },
            )
        }

        FirstRunStep.ACCOUNT -> {
            BackHandler {
                step = FirstRunStep.INTRO
            }
            AccountChoiceStep(
                googleCloudState = googleCloudState,
                isGithubLoggedIn = isGithubLoggedIn,
                githubUsername = githubUsername,
                devicePrompt = devicePrompt,
                oauthMessage = oauthMessage,
                onBackToIntro = { step = FirstRunStep.INTRO },
                onContinueLocal = { step = FirstRunStep.ACADEMIC },
                onSignInWithGoogle = {
                    onSignInWithGoogle { restored ->
                        if (!restored) {
                            step = FirstRunStep.ACADEMIC
                        }
                    }
                },
                onContinueWithSignedInGoogle = { step = FirstRunStep.ACADEMIC },
                onStartGithubLogin = onStartGithubLogin,
                onRestoreGithubGist = onRestoreGithubGist,
                onContinueWithGithub = { step = FirstRunStep.ACADEMIC },
            )
        }

        FirstRunStep.ACADEMIC -> {
            OnboardingScreen(
                courses = courses,
                isSyncing = isSyncing,
                onRetrySync = onRetrySync,
                onBack = { step = FirstRunStep.ACCOUNT },
                onFinish = onFinishAcademic,
            )
        }
    }
}

@Composable
fun AccountChoiceStep(
    googleCloudState: GoogleCloudState,
    isGithubLoggedIn: Boolean,
    githubUsername: String,
    devicePrompt: DeviceCodePrompt?,
    oauthMessage: String?,
    onBackToIntro: () -> Unit,
    onContinueLocal: () -> Unit,
    onSignInWithGoogle: () -> Unit,
    onContinueWithSignedInGoogle: () -> Unit,
    onStartGithubLogin: (customClientId: String) -> Unit,
    onRestoreGithubGist: () -> Unit,
    onContinueWithGithub: () -> Unit,
) {
    val context = LocalContext.current
    val ext = LocalDesignColors.current
    var githubExpanded by rememberSaveable { mutableStateOf(false) }
    var customClientId by rememberSaveable { mutableStateOf("") }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onBackToIntro, modifier = Modifier.size(48.dp)) {
                    Icon(
                        Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Torna alla presentazione",
                        tint = MaterialTheme.colorScheme.onBackground,
                    )
                }
                Text(
                    text = "Presentazione",
                    fontFamily = ArchivoFonts.body,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.clickable(onClick = onBackToIntro),
                )
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Come vuoi usare l'app?",
                        fontFamily = ArchivoFonts.displayWide,
                        fontWeight = FontWeight.Bold,
                        fontSize = 27.sp,
                        lineHeight = 32.sp,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = "Puoi cambiare o collegare un account quando vuoi dalle Impostazioni.",
                        fontFamily = ArchivoFonts.body,
                        fontSize = 14.5.sp,
                        lineHeight = 20.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                // 1. ACCOUNT LOCALE (Consigliato · Senza login)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(26.dp))
                        .background(ext.deep)
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color.White.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                Icons.Rounded.Smartphone,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = "Account locale",
                                fontFamily = ArchivoFonts.displayWide,
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp,
                                color = Color.White,
                            )
                            Text(
                                text = "Consigliato · Senza login",
                                fontFamily = ArchivoFonts.body,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.5.sp,
                                color = Color.White.copy(alpha = 0.85f),
                            )
                        }
                    }
                    Text(
                        text = "Tutto resta sul telefono, pronto subito e privato. Backup JSON manuale sempre disponibile.",
                        fontFamily = ArchivoFonts.body,
                        fontSize = 14.sp,
                        lineHeight = 20.sp,
                        color = Color.White.copy(alpha = 0.90f),
                    )
                    HeroTranslucentButton(
                        text = "Continua in locale",
                        solidWhite = true,
                        onFill = Color.White,
                        onClick = onContinueLocal,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                // 2. GOOGLE · CLOUD GRATUITO (Firebase Spark 0 €)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(26.dp))
                        .background(ext.tile)
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                Icons.Rounded.CloudDone,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = "Google · Cloud gratuito",
                                fontFamily = ArchivoFonts.displayWide,
                                fontWeight = FontWeight.Bold,
                                fontSize = 17.5.sp,
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "Firebase Spark 0 €",
                                fontFamily = ArchivoFonts.body,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.5.sp,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                    Text(
                        text = "Sincronizza gratis libretto, corsi e progressi. Se hai già un backup cloud, viene ripristinato subito.",
                        fontFamily = ArchivoFonts.body,
                        fontSize = 14.sp,
                        lineHeight = 20.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    if (googleCloudState.isSignedIn) {
                        val label = googleCloudState.displayName.ifBlank {
                            googleCloudState.email.ifBlank { "Google" }
                        }
                        Text(
                            text = "Connesso come $label",
                            fontFamily = ArchivoFonts.body,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.5.sp,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        UninaPillButton(
                            text = "Continua con Google",
                            icon = Icons.Rounded.AccountCircle,
                            primary = true,
                            enabled = !googleCloudState.busy,
                            onClick = onContinueWithSignedInGoogle,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    } else {
                        if (!googleCloudState.isConfigured) {
                            Text(
                                text = "Configurazione Firebase non presente in questa build.",
                                fontFamily = ArchivoFonts.body,
                                fontSize = 13.sp,
                                lineHeight = 18.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(MaterialTheme.colorScheme.surface)
                                    .padding(horizontal = 12.dp, vertical = 9.dp),
                            )
                        }
                        if (googleCloudState.isConfigured) {
                            UninaPillButton(
                                text = if (googleCloudState.busy) "Accesso in corso..." else "Accedi con Google",
                                icon = Icons.Rounded.AccountCircle,
                                primary = true,
                                enabled = !googleCloudState.busy,
                                onClick = onSignInWithGoogle,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        } else {
                            AccountCardSurfaceButton(
                                text = "Accedi con Google",
                                icon = Icons.Rounded.AccountCircle,
                                enabled = false,
                                onClick = {},
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }

                    googleCloudState.message?.let { msg ->
                        Text(
                            text = msg,
                            fontFamily = ArchivoFonts.body,
                            fontSize = 13.5.sp,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    googleCloudState.error?.let { err ->
                        Text(
                            text = err,
                            fontFamily = ArchivoFonts.body,
                            fontSize = 13.5.sp,
                            color = ext.err,
                        )
                    }
                }

                // 3. GITHUB · GIST & ISSUE (OAuth Device Flow)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(26.dp))
                        .background(ext.tile)
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.surface),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                Icons.Rounded.Code,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = "GitHub · Gist & Issue",
                                fontFamily = ArchivoFonts.displayWide,
                                fontWeight = FontWeight.Bold,
                                fontSize = 17.5.sp,
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "Facoltativo · OAuth Device Flow",
                                fontFamily = ArchivoFonts.body,
                                fontWeight = FontWeight.Medium,
                                fontSize = 12.5.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    Text(
                        text = "Salva il backup in un tuo Gist privato e firma le segnalazioni con il tuo profilo GitHub.",
                        fontFamily = ArchivoFonts.body,
                        fontSize = 14.sp,
                        lineHeight = 20.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    if (isGithubLoggedIn) {
                        Text(
                            text = "Connesso come @${githubUsername.ifBlank { "GitHub" }}",
                            fontFamily = ArchivoFonts.body,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.5.sp,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            AccountCardSurfaceButton(
                                text = "Ripristina",
                                icon = Icons.Rounded.CloudDownload,
                                onClick = onRestoreGithubGist,
                                modifier = Modifier.weight(1f),
                            )
                            UninaPillButton(
                                text = "Continua",
                                primary = true,
                                onClick = onContinueWithGithub,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    } else {
                        val showInlineFlow = githubExpanded || devicePrompt != null
                        if (!showInlineFlow) {
                            AccountCardSurfaceButton(
                                text = "Collega GitHub",
                                icon = Icons.Rounded.Link,
                                onClick = {
                                    githubExpanded = true
                                    if (BuildConfig.GITHUB_OAUTH_CLIENT_ID.isNotBlank()) {
                                        onStartGithubLogin("")
                                    }
                                },
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }

                        AnimatedVisibility(visible = showInlineFlow) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                if (BuildConfig.GITHUB_OAUTH_CLIENT_ID.isBlank() && devicePrompt == null) {
                                    UninaSoftField(
                                        label = "GitHub OAuth Client ID",
                                        value = customClientId,
                                        onValueChange = { customClientId = it },
                                        placeholder = "Ov23li...",
                                    )
                                    UninaPillButton(
                                        text = "Avvia collegamento",
                                        icon = Icons.Rounded.Link,
                                        primary = true,
                                        onClick = { onStartGithubLogin(customClientId.trim()) },
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                                devicePrompt?.let { p ->
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(18.dp))
                                            .background(MaterialTheme.colorScheme.surface)
                                            .padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        Text(
                                            text = "Codice dispositivo: ${p.userCode}",
                                            fontFamily = ArchivoFonts.displayWide,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 17.sp,
                                            color = MaterialTheme.colorScheme.onBackground,
                                        )
                                        UninaPillButton(
                                            text = "Copia e apri GitHub",
                                            icon = Icons.Rounded.ContentCopy,
                                            primary = true,
                                            onClick = {
                                                SystemIntents.copyToClipboard(context, "Codice GitHub", p.userCode)
                                                SystemIntents.openCustomTab(context, p.verificationUri)
                                            },
                                            modifier = Modifier.fillMaxWidth(),
                                        )
                                    }
                                }
                            }
                        }
                    }

                    oauthMessage?.let { msg ->
                        Text(
                            text = msg,
                            fontFamily = ArchivoFonts.body,
                            fontSize = 13.5.sp,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AccountCardSurfaceButton(
    text: String,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isDark = LocalIsDarkTheme.current
    val bg = if (isDark) {
        Color.White.copy(alpha = if (enabled) 0.11f else 0.05f)
    } else {
        MaterialTheme.colorScheme.surface.copy(alpha = if (enabled) 1f else 0.55f)
    }
    val fg = MaterialTheme.colorScheme.onBackground.copy(alpha = if (enabled) 1f else 0.45f)
    Row(
        modifier = modifier
            .height(52.dp)
            .clip(RoundedCornerShape(26.dp))
            .background(bg)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(19.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(
            text = text,
            fontFamily = ArchivoFonts.body,
            fontSize = 15.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = fg,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
