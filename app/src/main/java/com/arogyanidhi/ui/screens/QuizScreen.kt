package com.arogyanidhi.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExitToApp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.arogyanidhi.MainViewModel
import com.arogyanidhi.domain.FamilyDetails

@Composable
fun QuizScreen(onNavigateToResult: () -> Unit, viewModel: MainViewModel, onLogout: () -> Unit = {}) {
    var step by remember { mutableStateOf(0) }

    var incomeStr by remember { mutableStateOf("") }
    var isBpl by remember { mutableStateOf(false) }
    var occupation by remember { mutableStateOf("") }
    var familySizeStr by remember { mutableStateOf("4") }
    var hasSeniorCitizen by remember { mutableStateOf(false) }

    val totalSteps = 5

    // Per-step validation: determines whether the Next / Show Results button is enabled
    val isNextEnabled = when (step) {
        0 -> incomeStr.isNotBlank() && incomeStr.toIntOrNull() != null && (incomeStr.toIntOrNull() ?: -1) >= 0
        2 -> occupation.isNotBlank()
        else -> true
    }

    // Whether the income field has an invalid (non-numeric) value typed
    val incomeHasError = step == 0 && incomeStr.isNotBlank() && incomeStr.toIntOrNull() == null

    Column(modifier = Modifier.fillMaxSize().padding(24.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "Find Your Health Schemes",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.primary
            )
            IconButton(onClick = onLogout) {
                Icon(
                    Icons.Default.ExitToApp,
                    contentDescription = "Logout",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        LinearProgressIndicator(
            progress = (step + 1) / totalSteps.toFloat(),
            modifier = Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = "Step ${step + 1} of $totalSteps",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.align(Alignment.End).padding(top = 4.dp)
        )
        Spacer(modifier = Modifier.height(24.dp))

        AnimatedContent(targetState = step, label = "stepper") { currentStep ->
            Column(modifier = Modifier.fillMaxWidth()) {
                when (currentStep) {
                    0 -> {
                        Text(
                            "What is your family's annual income (in ₹)?",
                            style = MaterialTheme.typography.titleLarge
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        OutlinedTextField(
                            value = incomeStr,
                            onValueChange = { incomeStr = it },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            isError = incomeHasError,
                            supportingText = {
                                AnimatedVisibility(visible = incomeHasError) {
                                    Text(
                                        "Please enter a valid number",
                                        color = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        )
                    }
                    1 -> {
                        Text(
                            "Do you have a BPL (Below Poverty Line) card?",
                            style = MaterialTheme.typography.titleLarge
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(selected = isBpl, onClick = { isBpl = true })
                            Text("Yes")
                            Spacer(modifier = Modifier.width(16.dp))
                            RadioButton(selected = !isBpl, onClick = { isBpl = false })
                            Text("No")
                        }
                    }
                    2 -> {
                        Text(
                            "What is the primary occupation of the breadwinner?",
                            style = MaterialTheme.typography.titleLarge
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        OutlinedTextField(
                            value = occupation,
                            onValueChange = { occupation = it },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            isError = occupation.isBlank(),
                            supportingText = {
                                AnimatedVisibility(visible = occupation.isBlank()) {
                                    Text(
                                        "Occupation is required",
                                        color = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        )
                    }
                    3 -> {
                        Text(
                            "How many members are in your family?",
                            style = MaterialTheme.typography.titleLarge
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        OutlinedTextField(
                            value = familySizeStr,
                            onValueChange = { familySizeStr = it },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )
                    }
                    4 -> {
                        Text(
                            "Is there any senior citizen (above 60 years) in the family?",
                            style = MaterialTheme.typography.titleLarge
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(selected = hasSeniorCitizen, onClick = { hasSeniorCitizen = true })
                            Text("Yes")
                            Spacer(modifier = Modifier.width(16.dp))
                            RadioButton(selected = !hasSeniorCitizen, onClick = { hasSeniorCitizen = false })
                            Text("No")
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.weight(1f))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            if (step > 0) {
                OutlinedButton(onClick = { step-- }) {
                    Text("Back")
                }
            } else {
                Spacer(modifier = Modifier.width(8.dp))
            }

            Button(
                onClick = {
                    if (step < totalSteps - 1) {
                        step++
                    } else {
                        val details = FamilyDetails(
                            annualIncome = incomeStr.toIntOrNull() ?: 0,
                            isBpl = isBpl,
                            occupation = occupation.ifEmpty { "Unemployed" },
                            familySize = familySizeStr.toIntOrNull() ?: 1,
                            hasSeniorCitizen = hasSeniorCitizen
                        )
                        viewModel.submitQuiz(details)
                        onNavigateToResult()
                    }
                },
                enabled = isNextEnabled
            ) {
                Text(if (step == totalSteps - 1) "Show Results" else "Next")
            }
        }
    }
}
