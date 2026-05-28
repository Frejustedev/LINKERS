package com.example.ui.screens

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CloudQueue
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.Category
import com.example.data.Link
import com.example.ui.LinkViewModel
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: LinkViewModel,
    onNavigateToAdd: () -> Unit,
    onNavigateToSettings: () -> Unit
) {
    val links by viewModel.allLinks.collectAsStateWithLifecycle()
    val categories by viewModel.allCategories.collectAsStateWithLifecycle()
    var selectedCategoryId by remember { mutableStateOf<Int?>(null) }
    var searchQuery by remember { mutableStateOf("") }

    var sortMode by remember { mutableStateOf("Date") }
    var showOnlyFavorites by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    val filteredLinks = links.filter { link ->
        (selectedCategoryId == null || link.categoryId == selectedCategoryId) &&
        (searchQuery.isEmpty() || link.title.contains(searchQuery, ignoreCase = true) || link.url.contains(searchQuery, ignoreCase = true)) &&
        (!showOnlyFavorites || link.isFavorite)
    }.sortedWith { a, b ->
        when (sortMode) {
            "Alphabétique" -> a.title.compareTo(b.title, ignoreCase = true)
            "Populaire" -> b.clickCount.compareTo(a.clickCount)
            else -> b.timestamp.compareTo(a.timestamp)
        }
    }

    Scaffold(
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.background)
                    .padding(horizontal = 24.dp, vertical = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "LinkSaver Pro",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground,
                        letterSpacing = (-0.5).sp
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF22C55E))
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "LOCAL STORAGE ACTIVE",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium,
                            color = com.example.ui.theme.Slate500,
                            letterSpacing = 1.sp
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    IconButton(
                        onClick = { showOnlyFavorites = !showOnlyFavorites },
                        modifier = Modifier
                            .size(40.dp)
                            .background(if (showOnlyFavorites) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface, CircleShape)
                    ) {
                        Icon(
                            imageVector = if (showOnlyFavorites) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = "Filtrer par favoris",
                            tint = if (showOnlyFavorites) MaterialTheme.colorScheme.onPrimaryContainer else com.example.ui.theme.TextMuted
                        )
                    }
                    val context = androidx.compose.ui.platform.LocalContext.current
                    var isSyncing by remember { mutableStateOf(false) }
                    IconButton(
                        onClick = {
                            if (!isSyncing) {
                                isSyncing = true
                                viewModel.syncWithCloud(context) { success, message ->
                                    isSyncing = false
                                    coroutineScope.launch {
                                        snackbarHostState.showSnackbar(message)
                                    }
                                }
                            }
                        },
                        modifier = Modifier
                            .size(40.dp)
                            .background(MaterialTheme.colorScheme.secondaryContainer, CircleShape)
                    ) {
                        if (isSyncing) {
                            androidx.compose.material3.CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.CloudQueue,
                                contentDescription = "Sync",
                                tint = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }
                    IconButton(
                        onClick = onNavigateToSettings,
                        modifier = Modifier
                            .size(40.dp)
                            .background(MaterialTheme.colorScheme.surface, CircleShape)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = "Settings",
                            tint = com.example.ui.theme.Slate500
                        )
                    }
                }
            }
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item {
                    // Quick Add Section equivalent
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(28.dp))
                            .padding(20.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "Quick Action",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                "Add a new link right now",
                                fontSize = 12.sp,
                                color = com.example.ui.theme.Slate500
                            )
                        }
                        Button(
                            onClick = onNavigateToAdd,
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                            shape = RoundedCornerShape(100)
                        ) {
                            Text("Add Now", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                        }
                    }
                }

                item {
                    // Bento Grid Stats Area (2 columns, using Row and Column for layout)
                    Row(
                        modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Left Column (Reminders / Stats)
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(32.dp))
                                .padding(20.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxHeight()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .background(Color.White.copy(alpha = 0.2f), RoundedCornerShape(12.dp)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Default.Notifications, contentDescription = null, tint = Color.White)
                                    }
                                    Text("SMART REMINDERS", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.White.copy(alpha = 0.8f), letterSpacing = 1.sp)
                                }
                                Spacer(modifier = Modifier.height(16.dp))
                                Column {
                                    val count = links.count { it.hasReminder }
                                    Text("$count", fontSize = 24.sp, fontWeight = FontWeight.Light, color = Color.White)
                                    Text("Active reminders", fontSize = 12.sp, color = Color.White.copy(alpha = 0.9f))
                                }
                            }
                        }

                        // Right Column (Categories and Storage)
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            // Categories
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(32.dp))
                                    .padding(20.dp)
                            ) {
                                Column {
                                    Text("CATEGORIES", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = com.example.ui.theme.Slate500, letterSpacing = 1.sp)
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text("${categories.size}", fontSize = 24.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                                    Text("Folders created", fontSize = 12.sp, color = com.example.ui.theme.Slate500)
                                }
                            }

                            // Storage (Recents style)
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(MaterialTheme.colorScheme.tertiaryContainer, RoundedCornerShape(32.dp))
                                    .padding(20.dp)
                            ) {
                                Column {
                                    Text("LINKS", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onTertiaryContainer, letterSpacing = 1.sp)
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text("${links.size} items", fontSize = 14.sp, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onTertiaryContainer)
                                }
                            }
                        }
                    }
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            modifier = Modifier.weight(1f),
                            placeholder = { Text("Rechercher un lien...") },
                            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = com.example.ui.theme.Slate500) },
                            shape = RoundedCornerShape(20.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                                focusedContainerColor = MaterialTheme.colorScheme.surface,
                                unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                                focusedBorderColor = MaterialTheme.colorScheme.primary
                            )
                        )
                        var sortExpanded by remember { mutableStateOf(false) }
                        Box {
                            IconButton(
                                onClick = { sortExpanded = true },
                                modifier = Modifier
                                    .size(56.dp)
                                    .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(20.dp))
                            ) {
                                Icon(Icons.Default.MoreVert, contentDescription = "Trier", tint = MaterialTheme.colorScheme.onSurface)
                            }
                            DropdownMenu(
                                expanded = sortExpanded,
                                onDismissRequest = { sortExpanded = false }
                            ) {
                                listOf("Date", "Alphabétique", "Populaire").forEach { option ->
                                    DropdownMenuItem(
                                        text = { 
                                            Text(
                                                option,
                                                fontWeight = if (sortMode == option) FontWeight.Bold else FontWeight.Normal,
                                                color = if (sortMode == option) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                            )
                                        },
                                        onClick = {
                                            sortMode = option
                                            sortExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                item {
                    // Categories Scroll
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        item {
                            CategoryChip(
                                name = "Tous",
                                isSelected = selectedCategoryId == null,
                                onClick = { selectedCategoryId = null }
                            )
                        }
                        items(categories) { category ->
                            CategoryChip(
                                name = category.name,
                                isSelected = selectedCategoryId == category.id,
                                onClick = { selectedCategoryId = category.id }
                            )
                        }
                    }
                }

                // Links List
                if (filteredLinks.isEmpty()) {
                    item {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 64.dp, horizontal = 32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(80.dp)
                                    .background(MaterialTheme.colorScheme.surface, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(40.dp), tint = com.example.ui.theme.TextMuted)
                            }
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                "Aucun lien trouvé",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                "Ajoutez un nouveau lien ou modifiez\nvotre recherche pour continuer.",
                                fontSize = 14.sp,
                                color = com.example.ui.theme.TextMuted,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                            )
                        }
                    }
                } else {
                    items(items = filteredLinks, key = { it.id }) { link ->
                        LinkCard(
                            link = link,
                            category = categories.find { it.id == link.categoryId },
                            modifier = Modifier.animateItem(),
                            onDelete = { 
                                viewModel.deleteLink(link)
                                coroutineScope.launch {
                                    val result = snackbarHostState.showSnackbar(
                                        message = "Lien supprimé",
                                        actionLabel = "Annuler",
                                        duration = SnackbarDuration.Short
                                    )
                                    if (result == SnackbarResult.ActionPerformed) {
                                        viewModel.insertLink(link)
                                    }
                                }
                            },
                            onUpdateLink = { updatedLink -> viewModel.updateLink(updatedLink) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun CategoryChip(name: String, isSelected: Boolean, onClick: () -> Unit) {
    Surface(
        modifier = Modifier.clickable { onClick() },
        shape = CircleShape,
        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
        contentColor = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
        border = if (!isSelected) null else null
    ) {
        Text(
            text = name,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold)
        )
    }
}

@Composable
fun LinkCard(link: Link, category: Category?, modifier: Modifier = Modifier, onDelete: () -> Unit, onUpdateLink: (Link) -> Unit) {
    var expandedMenu by remember { mutableStateOf(false) }
    var expandedStats by remember { mutableStateOf(false) }
    val context = androidx.compose.ui.platform.LocalContext.current
    
    Card(
        modifier = modifier.fillMaxWidth().clickable {
            try {
                var finalUrl = link.url
                if (!finalUrl.startsWith("http://") && !finalUrl.startsWith("https://")) {
                    finalUrl = "https://$finalUrl"
                }
                
                // Update stats
                onUpdateLink(
                    link.copy(
                        clickCount = link.clickCount + 1,
                        lastOpenedTimestamp = System.currentTimeMillis()
                    )
                )

                val intent = android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(finalUrl))
                context.startActivity(intent)
            } catch (e: Exception) {
                // Ignore or handle invalid URL
            }
        },
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(modifier = Modifier.padding(20.dp).animateContentSize()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                // Left Column (Favicon & Text)
                Row(modifier = Modifier.weight(1f).padding(end = 8.dp), verticalAlignment = Alignment.Top) {
                    var finalUrl = link.url
                    if (!finalUrl.startsWith("http://") && !finalUrl.startsWith("https://")) {
                        finalUrl = "https://$finalUrl"
                    }
                    val host = try { android.net.Uri.parse(finalUrl).host } catch (e: Exception) { null }
                    
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .background(MaterialTheme.colorScheme.background, RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        if (host != null) {
                            coil.compose.AsyncImage(
                                model = "https://www.google.com/s2/favicons?domain=${host}&sz=128",
                                contentDescription = null,
                                modifier = Modifier.size(24.dp).clip(RoundedCornerShape(4.dp))
                            )
                        } else {
                            Icon(Icons.Default.CloudQueue, contentDescription = null, tint = com.example.ui.theme.TextMuted)
                        }
                    }
                    
                    Spacer(modifier = Modifier.width(12.dp))
                    
                    Column {
                        Text(
                            text = link.title.ifEmpty { "Sans titre" },
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = link.url,
                            style = MaterialTheme.typography.bodyMedium,
                            color = com.example.ui.theme.TextMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                
                // Right Column (Actions)
                Row(verticalAlignment = Alignment.Top) {
                    IconButton(onClick = { onUpdateLink(link.copy(isFavorite = !link.isFavorite)) }, modifier = Modifier.size(32.dp)) {
                        Icon(
                            imageVector = if (link.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = "Favori",
                            tint = if (link.isFavorite) com.example.ui.theme.ErrorRed else com.example.ui.theme.TextMuted
                        )
                    }
                    Box {
                        IconButton(onClick = { expandedMenu = true }, modifier = Modifier.size(32.dp)) {
                            Icon(Icons.Default.MoreVert, contentDescription = "Options", tint = com.example.ui.theme.TextMuted)
                        }
                        DropdownMenu(
                            expanded = expandedMenu,
                            onDismissRequest = { expandedMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text(if (expandedStats) "Masquer les statistiques" else "Voir les statistiques") },
                                onClick = {
                                    expandedStats = !expandedStats
                                    expandedMenu = false
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Partager") },
                                onClick = {
                                    expandedMenu = false
                                    val sendIntent: android.content.Intent = android.content.Intent().apply {
                                        action = android.content.Intent.ACTION_SEND
                                        putExtra(android.content.Intent.EXTRA_TEXT, link.url)
                                        type = "text/plain"
                                    }
                                    try {
                                        val shareIntent = android.content.Intent.createChooser(sendIntent, "Partager le lien")
                                        context.startActivity(shareIntent)
                                    } catch (e: Exception) {
                                        // Ignore
                                    }
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Supprimer") },
                                onClick = {
                                    expandedMenu = false
                                    onDelete()
                                }
                            )
                        }
                    }
                }
            }
            
            if (!link.description.isNullOrEmpty()) {
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = link.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = com.example.ui.theme.TextMuted,
                    maxLines = if (expandedStats) 10 else 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.background, RoundedCornerShape(12.dp))
                        .padding(12.dp)
                )
            }
            
            if (expandedStats) {
                Spacer(modifier = Modifier.height(16.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.background, RoundedCornerShape(12.dp))
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Statistiques du lien", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha=0.2f))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Ajouté le", fontSize = 12.sp, color = com.example.ui.theme.TextMuted)
                        Text(java.text.SimpleDateFormat("dd MMM yyyy, HH:mm", java.util.Locale.getDefault()).format(java.util.Date(link.timestamp)), fontSize = 12.sp, color = MaterialTheme.colorScheme.onBackground)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Dernière édition", fontSize = 12.sp, color = com.example.ui.theme.TextMuted)
                        Text(java.text.SimpleDateFormat("dd MMM yyyy, HH:mm", java.util.Locale.getDefault()).format(java.util.Date(link.lastEditedTimestamp)), fontSize = 12.sp, color = MaterialTheme.colorScheme.onBackground)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Dernière ouverture", fontSize = 12.sp, color = com.example.ui.theme.TextMuted)
                        
                        val timeString = if (link.lastOpenedTimestamp != null) {
                            val diff = System.currentTimeMillis() - link.lastOpenedTimestamp
                            when {
                                diff < 60000 -> "À l'instant"
                                diff < 3600000 -> "Il y a ${diff / 60000} min"
                                diff < 86400000 -> "Il y a ${diff / 3600000}h"
                                else -> "Il y a ${diff / 86400000} jours"
                            }
                        } else "Jamais"
                        
                        Text(timeString, fontSize = 12.sp, color = MaterialTheme.colorScheme.onBackground)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Nombre de clics", fontSize = 12.sp, color = com.example.ui.theme.TextMuted)
                        Text("${link.clickCount}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onBackground, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
            
            Spacer(modifier = Modifier.height(16.dp))
            
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (category != null) {
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer)
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = category.name.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.5.sp
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.width(1.dp))
                }
                
                if (link.hasReminder && link.dueDate != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .background(MaterialTheme.colorScheme.secondaryContainer, CircleShape)
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Notifications,
                            contentDescription = "Rappel",
                            modifier = Modifier.size(14.dp),
                            tint = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale.getDefault()).format(java.util.Date(link.dueDate)),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
            }
        }
    }
}
