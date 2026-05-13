package com.arogyanidhi.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.arogyanidhi.MainViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HospitalListScreen(viewModel: MainViewModel, onBack: () -> Unit) {
    var searchDistrict by remember { mutableStateOf("") }
    val hospitals by viewModel.hospitals.collectAsState()

    // Fetch initially all or specific
    LaunchedEffect(Unit) {
        viewModel.searchHospitals("")
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Empaneled Hospitals") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        Column(modifier = Modifier.padding(padding).fillMaxSize().padding(16.dp)) {
            OutlinedTextField(
                value = searchDistrict,
                onValueChange = { 
                    searchDistrict = it
                    viewModel.searchHospitals(it)
                },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Search by District") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true
            )
            
            Spacer(modifier = Modifier.height(16.dp))

            if (hospitals.isEmpty()) {
                Text("No hospitals found.")
            } else {
                LazyColumn {
                    items(hospitals) { hospital ->
                        Card(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text(hospital.name, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(hospital.address + ", " + hospital.district, style = MaterialTheme.typography.bodyMedium)
                                Spacer(modifier = Modifier.height(8.dp))
                                Text("Accepts: ${hospital.supportedSchemes}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }
        }
    }
}
