package com.example.trivify.ui.game

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.trivify.ui.theme.AccentCyan
import com.example.trivify.ui.theme.BackgroundNavy
import com.example.trivify.ui.theme.CardBackground
import com.example.trivify.ui.theme.CardBorder
import com.example.trivify.ui.theme.CorrectGreen
import com.example.trivify.ui.theme.CorrectGreenBackground
import com.example.trivify.ui.theme.GoldMedal
import com.example.trivify.ui.theme.PrimaryPurple
import com.example.trivify.ui.theme.PrimaryPurpleLight
import com.example.trivify.ui.theme.SurfaceNavy
import com.example.trivify.ui.theme.TextPrimary
import com.example.trivify.ui.theme.TextSecondary
import com.example.trivify.ui.theme.WarningAmber
import com.example.trivify.ui.theme.WrongRed
import com.example.trivify.ui.theme.WrongRedBackground

@Composable
fun GameScreen(
    viewModel: GameViewModel,
    onNavigateToLeaderboard: (roomCode: String, username: String) -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(key1 = true) {
        viewModel.uiEvent.collect { event ->
            when (event) {
                is GameUiEvent.NavigateToLeaderboard -> {
                    onNavigateToLeaderboard(event.roomCode, event.username)
                }
                is GameUiEvent.ShowSnackbar -> {
                    snackbarHostState.showSnackbar(event.message)
                }
            }
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = BackgroundNavy
    ) { innerPadding ->
        if (state.isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(
                        color = AccentCyan,
                        strokeWidth = 3.dp
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "Loading Trivia Questions...",
                        style = MaterialTheme.typography.bodyMedium.copy(color = TextSecondary)
                    )
                }
            }
        } else if (state.questions.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = state.errorMessage ?: "No questions found.",
                    style = MaterialTheme.typography.bodyLarge.copy(color = TextSecondary)
                )
            }
        } else {
            val currentQuestion = state.currentQuestion
            val timerFraction = state.timeRemainingSeconds / 30f
            val animatedTimerProgress by animateFloatAsState(
                targetValue = timerFraction,
                label = "TimerProgress"
            )

            // Timer color changes to amber under 10s, coral red under 5s
            val timerColor by animateColorAsState(
                targetValue = when {
                    state.timeRemainingSeconds <= 5 -> WrongRed
                    state.timeRemainingSeconds <= 10 -> WarningAmber
                    else -> AccentCyan
                },
                label = "TimerColor"
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(horizontal = 20.dp, vertical = 16.dp)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Top Header: Question count and Live Score badge
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    // Question index chip
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = SurfaceNavy,
                        border = androidx.compose.foundation.BorderStroke(1.dp, CardBorder)
                    ) {
                        Text(
                            text = "Question ${state.currentQuestionIndex + 1} / ${state.totalQuestions}",
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary
                            )
                        )
                    }

                    // Score Badge
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = GoldMedal.copy(alpha = 0.15f),
                        border = androidx.compose.foundation.BorderStroke(1.dp, GoldMedal.copy(alpha = 0.5f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Star,
                                contentDescription = "Score",
                                tint = GoldMedal,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "${state.score} pts",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    color = GoldMedal
                                )
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Timer Section
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Notifications,
                            contentDescription = "Timer",
                            tint = timerColor,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "${state.timeRemainingSeconds}s remaining",
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontWeight = FontWeight.SemiBold,
                                color = timerColor
                            )
                        )
                    }

                    if (state.isTimeUp) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = WrongRed.copy(alpha = 0.2f),
                            border = androidx.compose.foundation.BorderStroke(1.dp, WrongRed)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Warning,
                                    contentDescription = null,
                                    tint = WrongRed,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Time's Up!",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = WrongRed,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Animated Linear Progress Indicator for 30-sec Countdown
                LinearProgressIndicator(
                    progress = { animatedTimerProgress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = timerColor,
                    trackColor = SurfaceNavy
                )

                Spacer(modifier = Modifier.height(24.dp))

                // Question Text Card
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = CardBackground),
                    shape = RoundedCornerShape(20.dp),
                    border = androidx.compose.foundation.BorderStroke(1.5.dp, CardBorder)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = currentQuestion?.text ?: "",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.Bold,
                                lineHeight = 30.sp,
                                textAlign = TextAlign.Center,
                                color = TextPrimary
                            )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                // 4 Answer Option Cards
                currentQuestion?.options?.forEachIndexed { index, optionText ->
                    val isSelected = state.selectedOptionIndex == index
                    val isCorrect = state.correctOptionIndex == index
                    val isWrongSelection = isSelected && state.correctOptionIndex != null && !isCorrect

                    AnswerOptionCard(
                        index = index,
                        optionText = optionText,
                        isSelected = isSelected,
                        isCorrect = isCorrect,
                        isWrongSelection = isWrongSelection,
                        showFeedback = state.correctOptionIndex != null || state.isTimeUp,
                        enabled = !state.isAnswerLocked && !state.isTimeUp,
                        onClick = { viewModel.selectOption(index) }
                    )

                    Spacer(modifier = Modifier.height(12.dp))
                }

                // Waiting for other players banner
                AnimatedVisibility(
                    visible = state.isWaitingForOthers,
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp),
                        shape = RoundedCornerShape(14.dp),
                        color = AccentCyan.copy(alpha = 0.12f),
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            AccentCyan.copy(alpha = 0.5f)
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                color = AccentCyan,
                                strokeWidth = 2.dp
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = "Waiting for other players (${state.answeredCount}/${state.totalPlayers})...",
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    color = TextPrimary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AnswerOptionCard(
    index: Int,
    optionText: String,
    isSelected: Boolean,
    isCorrect: Boolean,
    isWrongSelection: Boolean,
    showFeedback: Boolean,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val optionLetters = listOf("A", "B", "C", "D")
    val letter = optionLetters.getOrElse(index) { "${index + 1}" }

    // Dynamic color determination based on state
    val backgroundColor by animateColorAsState(
        targetValue = when {
            isCorrect -> CorrectGreenBackground
            isWrongSelection -> WrongRedBackground
            isSelected -> PrimaryPurple.copy(alpha = 0.25f)
            else -> SurfaceNavy
        },
        label = "OptionBackground"
    )

    val borderColor by animateColorAsState(
        targetValue = when {
            isCorrect -> CorrectGreen
            isWrongSelection -> WrongRed
            isSelected -> PrimaryPurpleLight
            else -> CardBorder
        },
        label = "OptionBorder"
    )

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(enabled = enabled, onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = backgroundColor,
        border = androidx.compose.foundation.BorderStroke(
            width = if (isCorrect || isWrongSelection || isSelected) 2.dp else 1.dp,
            color = borderColor
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Option letter chip (A, B, C, D)
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(
                        when {
                            isCorrect -> CorrectGreen
                            isWrongSelection -> WrongRed
                            isSelected -> PrimaryPurpleLight
                            else -> CardBackground
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = letter,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.Bold,
                        color = when {
                            isCorrect || isWrongSelection || isSelected -> Color.White
                            else -> TextSecondary
                        }
                    )
                )
            }

            Spacer(modifier = Modifier.width(16.dp))

            // Option Text
            Text(
                text = optionText,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontWeight = if (isSelected || isCorrect) FontWeight.Bold else FontWeight.Medium,
                    color = TextPrimary
                )
            )

            // Feedback Icon (Green check or Red X)
            if (showFeedback) {
                if (isCorrect) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = "Correct",
                        tint = CorrectGreen,
                        modifier = Modifier.size(24.dp)
                    )
                } else if (isWrongSelection) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Incorrect",
                        tint = WrongRed,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }
    }
}