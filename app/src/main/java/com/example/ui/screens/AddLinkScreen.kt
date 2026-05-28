package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.Category
import com.example.data.Link
import com.example.ui.LinkViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddLinkScreen(
    viewModel: LinkViewModel,
    initialUrl: String = "",
    onNavigateBack: () -> Unit
) {
    var url by remember { mutableStateOf(initialUrl) }
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var imageUrl by remember { mutableStateOf<String?>(null) }
    var fullTextContent by remember { mutableStateOf<String?>(null) }
    var isLoadingMetadata by remember { mutableStateOf(false) }
    
    var selectedCategoryId by remember { mutableStateOf<Int?>(null) }
    
    val categories by viewModel.allCategories.collectAsStateWithLifecycle()
    
    // Automatically fetch metadata
    LaunchedEffect(url) {
        if (url.length > 5 && title.isBlank() && !isLoadingMetadata) {
            val potentialUrl = if (!url.startsWith("http")) "https://$url" else url
            if (android.util.Patterns.WEB_URL.matcher(potentialUrl).matches()) {
                kotlinx.coroutines.delay(1000) // Debounce
                isLoadingMetadata = true
                val metadata = viewModel.fetchMetadata(potentialUrl)
                if (metadata != null) {
                    if (title.isBlank()) title = metadata.title
                    if (description.isBlank()) description = metadata.description
                    imageUrl = metadata.imageUrl
                    fullTextContent = metadata.fullTextContent
                    
                    val aiCategory = com.example.ui.categorizeLink(metadata.title, metadata.description, categories)
                    if (aiCategory != null && selectedCategoryId == null) {
                       selectedCategoryId = aiCategory.id
                    }
                }
                isLoadingMetadata = false
            }
        }
    }
    var hasReminder by remember { mutableStateOf(false) }
    
    // Reminder states
    var reminderType by remember { mutableStateOf("Une fois") } // "Une fois" ou "Périodique"
    var showDatePicker by remember { mutableStateOf(false) }
    var selectedDateMillis by remember { mutableStateOf<Long?>(null) }
    var periodicInterval by remember { mutableStateOf(7) } // days

    // Category dialog
    var showNewCategoryDialog by remember { mutableStateOf(false) }
    var newCategoryName by remember { mutableStateOf("") }

    if (showNewCategoryDialog) {
        AlertDialog(
            onDismissRequest = { showNewCategoryDialog = false },
            title = { Text("Nouvelle catégorie", fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = newCategoryName,
                    onValueChange = { newCategoryName = it },
                    label = { Text("Nom de la catégorie") },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (newCategoryName.isNotEmpty()) {
                            viewModel.insertCategory(Category(name = newCategoryName, colorHex = "#7A87B0"))
                            newCategoryName = ""
                            showNewCategoryDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) { Text("Ajouter") }
            },
            dismissButton = {
                TextButton(onClick = { showNewCategoryDialog = false }) { Text("Annuler", color = MaterialTheme.colorScheme.primary) }
            },
            containerColor = MaterialTheme.colorScheme.surface
        )
    }
    
    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = System.currentTimeMillis())
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    selectedDateMillis = datePickerState.selectedDateMillis
                    showDatePicker = false
                }) { Text("OK", color = MaterialTheme.colorScheme.primary) }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Annuler", color = MaterialTheme.colorScheme.primary) }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Nouveau Lien", fontWeight = FontWeight.Bold, fontSize = 20.sp) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Retour")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // Main Fields
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(24.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Détails du lien", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
                        if (isLoadingMetadata) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                    if (imageUrl != null) {
                        coil.compose.AsyncImage(
                            model = imageUrl,
                            contentDescription = "Preview",
                            modifier = Modifier.fillMaxWidth().height(120.dp).clip(RoundedCornerShape(12.dp)),
                            contentScale = androidx.compose.ui.layout.ContentScale.Crop
                        )
                    }
                    OutlinedTextField(
                        value = url,
                        onValueChange = { url = it },
                        label = { Text("URL / Lien web") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha=0.5f)
                        )
                    )
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Titre du lien") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha=0.5f)
                        )
                    )
                    OutlinedTextField(
                        value = description,
                        onValueChange = { description = it },
                        label = { Text("Description / Commentaire (optionnel)") },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 100.dp),
                        shape = RoundedCornerShape(16.dp),
                        maxLines = 4,
                        colors = OutlinedTextFieldDefaults.colors(
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha=0.5f)
                        )
                    )
                }
            }
            
            // Categories
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(24.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Catégorie", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
                        IconButton(
                            onClick = { showNewCategoryDialog = true },
                            modifier = Modifier.size(32.dp).background(MaterialTheme.colorScheme.primaryContainer, CircleShape)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = "Ajouter", tint = MaterialTheme.colorScheme.onPrimaryContainer)
                        }
                    }
                    if (categories.isEmpty()) {
                        Text("Aucune catégorie pour le moment.", fontSize = 14.sp, color = Color.Gray)
                    } else {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(categories) { category ->
                                Surface(
                                    modifier = Modifier.clickable { 
                                        selectedCategoryId = if (selectedCategoryId == category.id) null else category.id 
                                    },
                                    shape = CircleShape,
                                    color = if (selectedCategoryId == category.id) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                                    contentColor = if (selectedCategoryId == category.id) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                    border = if (selectedCategoryId != category.id) androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline) else null
                                ) {
                                    Text(
                                        text = category.name,
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Reminders
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                shape = RoundedCornerShape(24.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Rappel intelligent", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                            Text("Revisitez ce lien plus tard", fontSize = 12.sp, color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha=0.7f))
                        }
                        Switch(checked = hasReminder, onCheckedChange = { hasReminder = it })
                    }
                    
                    if (hasReminder) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha=0.1f))
                        
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            FilterChip(
                                selected = reminderType == "Une fois",
                                onClick = { reminderType = "Une fois" },
                                label = { Text("Une fois") }
                            )
                            FilterChip(
                                selected = reminderType == "Périodique",
                                onClick = { reminderType = "Périodique" },
                                label = { Text("Périodique") }
                            )
                        }

                        if (reminderType == "Une fois") {
                            OutlinedCard(
                                onClick = { showDatePicker = true },
                                shape = RoundedCornerShape(12.dp),
                                colors = CardDefaults.outlinedCardColors(containerColor = Color.Transparent)
                            ) {
                                Row(
                                    modifier = Modifier.padding(16.dp).fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    val dateStr = if (selectedDateMillis != null) {
                                        SimpleDateFormat("dd MMMM yyyy", Locale.getDefault()).format(Date(selectedDateMillis!!))
                                    } else "Choisir une date"
                                    Text(dateStr, color = MaterialTheme.colorScheme.onPrimaryContainer)
                                    Icon(Icons.Default.CalendarToday, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                }
                            }
                        } else {
                            var expanded by remember { mutableStateOf(false) }
                            Box {
                                OutlinedCard(
                                    onClick = { expanded = true },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = CardDefaults.outlinedCardColors(containerColor = Color.Transparent)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(16.dp).fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        val freqStr = when(periodicInterval) {
                                            1 -> "Tous les jours"
                                            7 -> "Toutes les semaines"
                                            14 -> "Toutes les 2 semaines"
                                            30 -> "Tous les mois"
                                            else -> "Tous les $periodicInterval jours"
                                        }
                                        Text(freqStr, color = MaterialTheme.colorScheme.onPrimaryContainer)
                                        Icon(Icons.Default.ArrowDropDown, contentDescription = null)
                                    }
                                }
                                DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                                    DropdownMenuItem(text = { Text("Tous les jours") }, onClick = { periodicInterval = 1; expanded = false })
                                    DropdownMenuItem(text = { Text("Toutes les semaines") }, onClick = { periodicInterval = 7; expanded = false })
                                    DropdownMenuItem(text = { Text("Tous les mois") }, onClick = { periodicInterval = 30; expanded = false })
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            
            Button(
                onClick = {
                    if (url.isNotBlank() && title.isNotBlank()) {
                        var finalUrl = url.trim()
                        if (!finalUrl.startsWith("http://") && !finalUrl.startsWith("https://")) {
                            finalUrl = "https://$finalUrl"
                        }

                        val finalDueDate = if (hasReminder && reminderType == "Une fois") {
                            selectedDateMillis ?: (System.currentTimeMillis() + 86400000)
                        } else if (hasReminder && reminderType == "Périodique") {
                            System.currentTimeMillis() + (periodicInterval * 86400000L)
                        } else null

                        val newLink = Link(
                            url = finalUrl,
                            title = title,
                            description = description.ifEmpty { null },
                            imageUrl = imageUrl,
                            categoryId = selectedCategoryId,
                            hasReminder = hasReminder,
                            dueDate = finalDueDate,
                            isPeriodic = (hasReminder && reminderType == "Périodique"),
                            periodicIntervalDays = if (hasReminder && reminderType == "Périodique") periodicInterval else null,
                            fullTextContent = fullTextContent
                        )
                        viewModel.insertLink(newLink)
                        onNavigateBack()
                    }
                },
                modifier = Modifier.fillMaxWidth().height(64.dp),
                shape = RoundedCornerShape(100),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary, disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant),
                enabled = url.isNotBlank() && title.isNotBlank()
            ) {
                Text("Sauvegarder le lien", fontSize = 16.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
            }
        }
    }
}
