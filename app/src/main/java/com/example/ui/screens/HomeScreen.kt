package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.Category
import com.example.data.Link
import com.example.ui.LinkViewModel
import com.example.ui.theme.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

// Preset safe primary colors for Categories with beautiful representation (sober & modern pastel-minimalist tones)
val Indigo505 = Color(0xFF7A87B0) // Muted steel-indigo
val Emerald505 = Color(0xFF7EA18F) // Sober sage green
val Rose505 = Color(0xFFBD8E96) // Sober dusty rose
val Orange505 = Color(0xFFC78A69) // Sober ceramic terracotta
val Amber505 = Color(0xFFC7AF84) // Sober warm wheat sand
val Blue605 = Color(0xFF6C8BB0) // Sober mineral blue
val Violet505 = Color(0xFF9A8CB3) // Muted elegant lavender-gray
val Slate505 = Color(0xFF7F8C99) // Clean mineral slate-grey

fun parseSoberColor(hexString: String?): Color {
    val hex = hexString?.uppercase() ?: "#7F8C99"
    return when {
        hex.contains("6366F1") || hex.contains("3B82F6") || hex.contains("2563EB") -> Indigo505
        hex.contains("10B981") || hex.contains("14B8A6") || hex.contains("06B6D4") -> Emerald505
        hex.contains("F43F5E") || hex.contains("EC4899") || hex.contains("EF4444") -> Rose505
        hex.contains("F97316") || hex.contains("F59E0B") -> Orange505
        hex.contains("8B5CF6") -> Violet505
        else -> {
            try {
                val base = Color(android.graphics.Color.parseColor(hex))
                // Blend original color with soft slate gray to make it beautifully sober & desaturated
                Color(
                    red = (base.red * 0.45f + 0.35f),
                    green = (base.green * 0.45f + 0.37f),
                    blue = (base.blue * 0.45f + 0.41f),
                    alpha = 1f
                )
            } catch (e: Exception) {
                Slate505
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: LinkViewModel,
    onNavigateToAdd: () -> Unit,
    onNavigateToSettings: () -> Unit
) {
    val links by viewModel.allLinks.collectAsStateWithLifecycle()
    val categories by viewModel.allCategories.collectAsStateWithLifecycle()
    
    val currentUser by viewModel.currentUser.collectAsStateWithLifecycle()
    val isNetworkAvailable by viewModel.isNetworkAvailable.collectAsStateWithLifecycle()
    val syncStatus by viewModel.syncStatus.collectAsStateWithLifecycle()
    
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val coroutineScope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    
    // Page state control: "accueil", "all_links", "categories", "favorites", "reminders", "statistics", "settings"
    var currentDrawerPage by remember { mutableStateOf("accueil") }
    
    // Legacy search/sorting states (housed or used in views)
    var selectedCategoryId by remember { mutableStateOf<Int?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var searchActive by remember { mutableStateOf(false) }
    var searchHistory by remember { mutableStateOf(listOf("technologie", "github", "kotlin", "cuisine")) }
    
    var sortMode by remember { mutableStateOf("Date") }
    var selectedQuickFilter by remember { mutableStateOf("Tous") }
    var sortExpanded by remember { mutableStateOf(false) }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(
                drawerContainerColor = MaterialTheme.colorScheme.surface,
                modifier = Modifier.width(320.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(vertical = 24.dp, horizontal = 12.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    // Top Drawer list
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        // Profil section
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(52.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = currentUser?.name?.take(1)?.uppercase() ?: "U",
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                            Spacer(modifier = Modifier.width(16.dp))
                            Column {
                                Text(
                                    text = currentUser?.name ?: "Utilisateur Local",
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = currentUser?.email ?: "local@linksaver.com",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                                )
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        // Beautiful Menu Navigation Options
                        Text(
                            text = "NAVIGATION",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp
                            ),
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )

                        val menuItems = listOf(
                            Triple("accueil", "Accueil", Icons.Default.Home),
                            Triple("all_links", "Tous mes liens", Icons.Default.List),
                            Triple("categories", "Catégories", Icons.Default.Folder),
                            Triple("favorites", "Favoris", Icons.Default.Favorite),
                            Triple("reminders", "Rappels", Icons.Default.Notifications),
                            Triple("statistics", "Statistiques", Icons.Default.Equalizer),
                            Triple("settings", "Paramètres", Icons.Default.Settings)
                        )

                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            menuItems.forEach { (pageId, label, icon) ->
                                NavigationDrawerItem(
                                    label = { Text(label, fontWeight = FontWeight.SemiBold, fontSize = 15.sp) },
                                    selected = currentDrawerPage == pageId,
                                    onClick = {
                                        currentDrawerPage = pageId
                                        coroutineScope.launch { drawerState.close() }
                                    },
                                    icon = { Icon(icon, contentDescription = label, modifier = Modifier.size(22.dp)) },
                                    colors = NavigationDrawerItemDefaults.colors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                                        selectedIconColor = MaterialTheme.colorScheme.primary,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        unselectedContainerColor = Color.Transparent,
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f)
                                    ),
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier.padding(horizontal = 8.dp)
                                )
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        // Cloud & Service options
                        Text(
                            text = "CLOUD ET SERVICE",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp
                            ),
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )

                        // Connection Status Card
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = if (isNetworkAvailable) {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
                                } else {
                                    MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.08f)
                                }
                            ),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(if (isNetworkAvailable) Color(0xFF7EA18F) else Color(0xFFD06B6B))
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = if (isNetworkAvailable) "Internet connecté" else "Mode Hors-ligne",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = if (isNetworkAvailable) Color(0xFF7EA18F) else Color(0xFFD06B6B)
                                    )
                                    Text(
                                        text = if (isNetworkAvailable) "Sauvegardes synchronisées." else "Le cache stocke vos changements.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                                    )
                                }
                            }
                        }

                        // Toggle status
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Sauvegarde auto",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Synchro cloud Firebase",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = currentUser?.isBackupOnlineEnabled == true,
                                onCheckedChange = { enabled ->
                                    viewModel.toggleBackupOnline(enabled)
                                },
                                modifier = Modifier.scale(0.85f)
                            )
                        }
                    }

                    // Logout sticky bottom button
                    Button(
                        onClick = {
                            viewModel.logoutUser()
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.15f),
                            contentColor = MaterialTheme.colorScheme.onErrorContainer
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Default.ExitToApp, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Déconnexion", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    ) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Column {
                            Text(
                                text = when (currentDrawerPage) {
                                    "accueil" -> "Tableau de Bord"
                                    "all_links" -> "Tous mes Liens"
                                    "categories" -> "Catégories & Dossiers"
                                    "favorites" -> "Mes Favoris ❤️"
                                    "reminders" -> "Rappels & Agendas"
                                    "statistics" -> "Statistiques & Analyses"
                                    "settings" -> "Paramètres Globaux"
                                    else -> "LinkSaver Pro"
                                },
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = { coroutineScope.launch { drawerState.open() } }) {
                            Icon(
                                Icons.Default.Menu,
                                contentDescription = "Ouvrir le menu principal",
                                tint = MaterialTheme.colorScheme.onBackground
                            )
                        }
                    },
                    actions = {
                        // Quick status indicators in TopBar
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(end = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (currentUser?.isBackupOnlineEnabled == true) {
                                val context = LocalContext.current
                                var manualSyncActive by remember { mutableStateOf(false) }
                                
                                IconButton(
                                    onClick = {
                                        if (!manualSyncActive) {
                                            manualSyncActive = true
                                            viewModel.syncWithCloud(context) { _, msg ->
                                                manualSyncActive = false
                                                coroutineScope.launch {
                                                    snackbarHostState.showSnackbar(msg)
                                                }
                                            }
                                        }
                                    },
                                    modifier = Modifier
                                        .size(36.dp)
                                        .background(MaterialTheme.colorScheme.primaryContainer, CircleShape)
                                ) {
                                    if (manualSyncActive) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(18.dp),
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            strokeWidth = 2.dp
                                        )
                                    } else {
                                        Icon(
                                            Icons.Default.Sync,
                                            contentDescription = "Sync",
                                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                            
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .scale(1f)
                                    .clip(CircleShape)
                                    .background(if (isNetworkAvailable) Color(0xFF7EA18F) else Color(0xFFD06B6B))
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
                )
            },
            floatingActionButton = {
                // Show floating add bookmark action everywhere except simple settings/stats
                if (currentDrawerPage in listOf("accueil", "all_links", "favorites", "reminders")) {
                    FloatingActionButton(
                        onClick = onNavigateToAdd,
                        modifier = Modifier
                            .testTag("add_link_fab")
                            .padding(bottom = 8.dp, end = 8.dp),
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        shape = RoundedCornerShape(20.dp)
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = "Ajouter un lien", modifier = Modifier.size(28.dp))
                    }
                }
            },
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            containerColor = MaterialTheme.colorScheme.background
        ) { padding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
            ) {
                AnimatedContent(
                    targetState = currentDrawerPage,
                    transitionSpec = {
                        fadeIn(animationSpec = spring()) togetherWith fadeOut(animationSpec = spring())
                    },
                    label = "MultiViewTransition"
                ) { targetPage ->
                    when (targetPage) {
                        "accueil" -> DashboardView(
                            viewModel = viewModel,
                            links = links,
                            categories = categories,
                            onNavigateToAdd = onNavigateToAdd,
                            onViewAllLinks = { currentDrawerPage = "all_links" },
                            onViewReminders = { currentDrawerPage = "reminders" },
                            onSelectCategory = { catId ->
                                selectedCategoryId = catId
                                currentDrawerPage = "all_links"
                            }
                        )
                        "all_links" -> AllLinksView(
                            viewModel = viewModel,
                            links = links,
                            categories = categories,
                            selectedCategoryId = selectedCategoryId,
                            onSelectCategoryId = { selectedCategoryId = it },
                            searchQuery = searchQuery,
                            onQueryChange = { searchQuery = it },
                            searchActive = searchActive,
                            onSearchActiveChange = { searchActive = it },
                            searchHistory = searchHistory,
                            onSearchHistoryChange = { searchHistory = it },
                            sortMode = sortMode,
                            onSortModeChange = { sortMode = it },
                            selectedQuickFilter = selectedQuickFilter,
                            onSelectedQuickFilterChange = { selectedQuickFilter = it },
                            sortExpanded = sortExpanded,
                            onSortExpandedChange = { sortExpanded = it },
                            snackbarHostState = snackbarHostState
                        )
                        "categories" -> CategoriesView(
                            viewModel = viewModel,
                            categories = categories,
                            links = links,
                            onSelectCategory = { catId ->
                                selectedCategoryId = catId
                                currentDrawerPage = "all_links"
                            }
                        )
                        "favorites" -> FavoritesView(
                            viewModel = viewModel,
                            links = links,
                            categories = categories,
                            snackbarHostState = snackbarHostState
                        )
                        "reminders" -> RemindersView(
                            viewModel = viewModel,
                            links = links,
                            categories = categories,
                            snackbarHostState = snackbarHostState
                        )
                        "statistics" -> StatisticsView(
                            links = links,
                            categories = categories
                        )
                        "settings" -> SettingsView(
                            viewModel = viewModel,
                            categories = categories
                        )
                    }
                }
            }
        }
    }
}

// ------------------- VIEW 1: ACCUEIL / TABLEAU DE BORD -------------------
@Composable
fun DashboardView(
    viewModel: LinkViewModel,
    links: List<Link>,
    categories: List<Category>,
    onNavigateToAdd: () -> Unit,
    onViewAllLinks: () -> Unit,
    onViewReminders: () -> Unit,
    onSelectCategory: (Int?) -> Unit
) {
    val coroutineScope = rememberCoroutineScope()
    val currentUser by viewModel.currentUser.collectAsStateWithLifecycle()
    
    var quickUrl by remember { mutableStateOf("") }
    var quickIsLoading by remember { mutableStateOf(false) }
    var quickMessage by remember { mutableStateOf<String?>(null) }
    val keyboardController = LocalSoftwareKeyboardController.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // Welcome Banner and count summary
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha=0.3f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.1f)
                            )
                        )
                    )
                    .padding(24.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Bonjour, ${currentUser?.name ?: "l'Ami"}! 👋",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Vous avez actuellement ${links.size} liens web enregistrés et classés dans ${categories.size} dossiers.",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
                        lineHeight = 22.sp
                    )
                }
            }
        }

        // Quick Link Pasting Bar
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Enregistrer un lien rapide ⚡",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = quickUrl,
                        onValueChange = { quickUrl = it },
                        placeholder = { Text("Coller l'URL directement ici...") },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Uri,
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(onDone = { keyboardController?.hide() }),
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                        )
                    )
                    
                    Button(
                        onClick = {
                            if (quickUrl.isNotBlank()) {
                                quickIsLoading = true
                                quickMessage = null
                                keyboardController?.hide()
                                coroutineScope.launch {
                                    val metadata = viewModel.fetchMetadata(quickUrl)
                                    val newLink = Link(
                                        url = quickUrl,
                                        title = metadata?.title ?: "Lien rapide",
                                        description = metadata?.description ?: "Enregistré depuis le tableau de bord",
                                        imageUrl = metadata?.imageUrl,
                                        fullTextContent = metadata?.fullTextContent
                                    )
                                    viewModel.insertLink(newLink)
                                    quickUrl = ""
                                    quickIsLoading = false
                                    quickMessage = "Lien sauvegardé avec succès !"
                                }
                            }
                        },
                        modifier = Modifier.height(56.dp),
                        shape = RoundedCornerShape(16.dp),
                        enabled = !quickIsLoading && quickUrl.isNotBlank()
                    ) {
                        if (quickIsLoading) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Default.Send, contentDescription = "Envoyer", modifier = Modifier.size(18.dp))
                        }
                    }
                }
                
                quickMessage?.let { msg ->
                    Text(
                        text = msg,
                        fontSize = 12.sp,
                        color = Color(0xFF7EA18F),
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(start = 4.dp)
                    )
                }
            }
        }

        // Bento Stats Grid Section (Clicking navigates to specific sections)
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = "APERÇU DE COLLECTION",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 1.sp),
                color = Slate505
            )
            
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(130.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Total link
                Card(
                    onClick = onViewAllLinks,
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha=0.3f))
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp).fillMaxSize(),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha=0.5f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.List, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                        }
                        Column {
                            Text("${links.size} items", fontSize = 20.sp, fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.onSurface)
                            Text("Tous mes liens", fontSize = 11.sp, color = Slate505)
                        }
                    }
                }

                // Favoris
                Card(
                    onClick = { onSelectCategory(null) }, // redirects to all links, but let's navigate to all links
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha=0.3f))
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp).fillMaxSize(),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha=0.5f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Favorite, contentDescription = null, tint = Color(0xFFBD8E96), modifier = Modifier.size(18.dp))
                        }
                        Column {
                            val favoritesCount = links.count { it.isFavorite }
                            Text("$favoritesCount favoris", fontSize = 20.sp, fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.onSurface)
                            Text("Mes pépites ❤️", fontSize = 11.sp, color = Slate505)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(100.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Rappels active
                Card(
                    onClick = onViewReminders,
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha=0.3f))
                ) {
                    Row(
                        modifier = Modifier
                            .padding(16.dp)
                            .fillMaxSize(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha=0.5f), RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Notifications, contentDescription = null, tint = Color(0xFFC7AF84), modifier = Modifier.size(20.dp))
                        }
                        Column {
                            val count = links.count { it.hasReminder }
                            Text("$count actifs", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                            Text("Rappels d'agenda", fontSize = 11.sp, color = Slate505)
                        }
                    }
                }
            }
        }

        // Recent Additions List (Last 3 links)
        val recentLinks = links.sortedByDescending { it.timestamp }.take(3)
        if (recentLinks.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "AJOUTS RÉCENTS",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 1.sp),
                        color = Slate505
                    )
                    Text(
                        text = "Voir tout",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.clickable { onViewAllLinks() }
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    recentLinks.forEach { link ->
                        DashboardMiniLinkRow(link = link, categories = categories, viewModel = viewModel)
                    }
                }
            }
        }

        // Popular Links Section
        val popularLinks = links.sortedByDescending { it.clickCount }.take(3).filter { it.clickCount > 0 }
        if (popularLinks.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "LES PLUS POPULAIRES 🔥",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 1.sp),
                    color = Slate505
                )

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    popularLinks.forEach { link ->
                        DashboardMiniLinkRow(link = link, categories = categories, viewModel = viewModel)
                    }
                }
            }
        }
    }
}

@Composable
fun DashboardMiniLinkRow(link: Link, categories: List<Category>, viewModel: LinkViewModel) {
    val context = LocalContext.current
    val parsedColor = try {
        val cat = categories.find { it.id == link.categoryId }
        parseSoberColor(cat?.colorHex)
    } catch (e: Exception) {
        MaterialTheme.colorScheme.primary
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable {
                try {
                    var finalUrl = link.url
                    if (!finalUrl.startsWith("http://") && !finalUrl.startsWith("https://")) {
                        finalUrl = "https://$finalUrl"
                    }
                    viewModel.updateLink(
                        link.copy(
                            clickCount = link.clickCount + 1,
                            lastOpenedTimestamp = System.currentTimeMillis()
                        )
                    )
                    val intent = android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(finalUrl))
                    context.startActivity(intent)
                } catch (e: Exception) {
                    // Ignore
                }
            },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier
                .padding(12.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                // Favicon loader
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .background(MaterialTheme.colorScheme.background, RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    val host = try { android.net.Uri.parse(link.url).host } catch (e: Exception) { null }
                    if (host != null) {
                        coil.compose.AsyncImage(
                            model = "https://www.google.com/s2/favicons?domain=${host}&sz=128",
                            contentDescription = null,
                            modifier = Modifier.size(20.dp).clip(RoundedCornerShape(4.dp))
                        )
                    } else {
                        Icon(Icons.Default.CloudQueue, contentDescription = null, tint = Slate505, modifier = Modifier.size(16.dp))
                    }
                }
                
                Spacer(modifier = Modifier.width(12.dp))
                
                Column {
                    Text(
                        text = link.title.ifEmpty { "Sans titre" },
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = link.url,
                        fontSize = 11.sp,
                        color = Slate505,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (link.clickCount > 0) {
                    Box(
                        modifier = Modifier
                            .background(MaterialTheme.colorScheme.primary.copy(alpha=0.1f), CircleShape)
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text("${link.clickCount} clics", fontSize = 10.sp, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                    }
                }
                
                Icon(Icons.Default.ChevronRight, contentDescription = null, tint = Slate505.copy(alpha = 0.5f), modifier = Modifier.size(16.dp))
            }
        }
    }
}

// ------------------- VIEW 2: TOUS LES LIENS (FULL INTERACTIVE LIST) -------------------
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AllLinksView(
    viewModel: LinkViewModel,
    links: List<Link>,
    categories: List<Category>,
    selectedCategoryId: Int?,
    onSelectCategoryId: (Int?) -> Unit,
    searchQuery: String,
    onQueryChange: (String) -> Unit,
    searchActive: Boolean,
    onSearchActiveChange: (Boolean) -> Unit,
    searchHistory: List<String>,
    onSearchHistoryChange: (List<String>) -> Unit,
    sortMode: String,
    onSortModeChange: (String) -> Unit,
    selectedQuickFilter: String,
    onSelectedQuickFilterChange: (String) -> Unit,
    sortExpanded: Boolean,
    onSortExpandedChange: (Boolean) -> Unit,
    snackbarHostState: SnackbarHostState
) {
    val scope = rememberCoroutineScope()
    
    val filteredLinks = links.filter { link ->
        (selectedCategoryId == null || link.categoryId == selectedCategoryId) &&
        (searchQuery.isEmpty() || 
         link.title.contains(searchQuery, ignoreCase = true) || 
         link.url.contains(searchQuery, ignoreCase = true) || 
         (link.description?.contains(searchQuery, ignoreCase = true) == true) ||
         (link.fullTextContent?.contains(searchQuery, ignoreCase = true) == true)
        ) &&
        when (selectedQuickFilter) {
            "Non lus" -> link.clickCount == 0
            "Favoris" -> link.isFavorite
            "Rappels" -> link.hasReminder
            else -> true
        }
    }.sortedWith { a, b ->
        when (sortMode) {
            "Alphabétique" -> a.title.compareTo(b.title, ignoreCase = true)
            "Populaire" -> b.clickCount.compareTo(a.clickCount)
            else -> b.timestamp.compareTo(a.timestamp)
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Floating M3 SearchBar with history search
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp)
        ) {
            SearchBar(
                query = searchQuery,
                onQueryChange = onQueryChange,
                onSearch = { 
                    if (it.isNotBlank() && !searchHistory.contains(it)) {
                        onSearchHistoryChange((listOf(it) + searchHistory).take(6))
                    }
                    onSearchActiveChange(false) 
                },
                active = searchActive,
                onActiveChange = onSearchActiveChange,
                placeholder = { Text("Rechercher un titre, mots clés, URL ou notes...", color = TextMuted) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = Slate505) },
                trailingIcon = {
                    if (searchActive) {
                        IconButton(onClick = { onQueryChange("") }) {
                            Icon(Icons.Default.Clear, contentDescription = "Effacer")
                        }
                    } else if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onQueryChange("") }) {
                            Icon(Icons.Default.Close, contentDescription = "Vider")
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                colors = SearchBarDefaults.colors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                content = {
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (searchHistory.isNotEmpty()) {
                            item {
                                Text(
                                    text = "Recherches récentes",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(bottom = 8.dp, start = 4.dp)
                                )
                            }
                            items(searchHistory) { historyItem ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable {
                                            onQueryChange(historyItem)
                                            onSearchActiveChange(false)
                                        }
                                        .padding(vertical = 12.dp, horizontal = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Default.History,
                                            contentDescription = null,
                                            tint = TextMuted
                                        )
                                        Spacer(modifier = Modifier.width(16.dp))
                                        Text(
                                            text = historyItem,
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                    IconButton(
                                        modifier = Modifier.size(24.dp),
                                        onClick = {
                                            onSearchHistoryChange(searchHistory.filter { it != historyItem })
                                        }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = "Supprimer",
                                            tint = TextMuted,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                            item {
                                TextButton(
                                    onClick = { onSearchHistoryChange(emptyList()) },
                                    modifier = Modifier.align(Alignment.End)
                                ) {
                                    Text("Effacer l'historique", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                                }
                            }
                        } else {
                            item {
                                Text(
                                    text = "Aucun historique de recherche récent",
                                    modifier = Modifier.padding(16.dp),
                                    color = TextMuted,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }
                    }
                }
            )
        }

        // Filters and List LazyColumn
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            // Quick Filters Color Row (Non lus, Favoris, Rappels actifs)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "FILTRES RAPIDES",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Slate505,
                        letterSpacing = 1.sp,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(listOf("Tous", "Non lus", "Favoris", "Rappels")) { filter ->
                            val isSelected = selectedQuickFilter == filter
                            val icon = when (filter) {
                                "Favoris" -> Icons.Rounded.Favorite
                                "Rappels" -> Icons.Default.Notifications
                                else -> null
                            }
                            val count = when (filter) {
                                "Non lus" -> links.count { it.clickCount == 0 }
                                "Favoris" -> links.count { it.isFavorite }
                                "Rappels" -> links.count { it.hasReminder }
                                else -> links.size
                            }
                            
                            Surface(
                                modifier = Modifier
                                    .clickable { onSelectedQuickFilterChange(filter) }
                                    .clip(CircleShape),
                                shape = CircleShape,
                                color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                                contentColor = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                                tonalElevation = 1.dp
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                                ) {
                                    if (icon != null) {
                                        Icon(
                                            imageVector = icon,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp),
                                            tint = if (isSelected) MaterialTheme.colorScheme.primary else TextMuted
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                    }
                                    Text(
                                        text = filter,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Box(
                                        modifier = Modifier
                                            .background(
                                                if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha=0.2f) else MaterialTheme.colorScheme.background,
                                                CircleShape
                                            )
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = count.toString(),
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = if (isSelected) MaterialTheme.colorScheme.primary else TextMuted
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Categories list filter
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "DOSSIERS & CATÉGORIES",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Slate505,
                        letterSpacing = 1.sp,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        item {
                            CategoryChip(
                                name = "Tous",
                                isSelected = selectedCategoryId == null,
                                color = null,
                                onClick = { onSelectCategoryId(null) }
                            )
                        }
                        items(categories) { category ->
                            val parsedColor = try { parseSoberColor(category.colorHex) } catch (e: Exception) { null }
                            CategoryChip(
                                name = category.name,
                                isSelected = selectedCategoryId == category.id,
                                color = parsedColor,
                                onClick = { onSelectCategoryId(category.id) }
                            )
                        }
                    }
                }
            }

            // Results count and sorting
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${filteredLinks.size} liens trouvés",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    )
                    
                    Box {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onSortExpandedChange(true) }
                                .background(MaterialTheme.colorScheme.surface)
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Sort,
                                contentDescription = "Trier",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Trier : $sortMode",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                        DropdownMenu(
                            expanded = sortExpanded,
                            onDismissRequest = { onSortExpandedChange(false) },
                            modifier = Modifier.background(MaterialTheme.colorScheme.surface)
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
                                        onSortModeChange(option)
                                        onSortExpandedChange(false)
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // Empty state or Swipeable Links items
            if (filteredLinks.isEmpty()) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 64.dp, horizontal = 32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(80.dp)
                                .background(MaterialTheme.colorScheme.surface, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(40.dp), tint = TextMuted)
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
                            "Créez ou modifiez votre recherche ou\nvos filtres pour afficher des résultats.",
                            fontSize = 14.sp,
                            color = TextMuted,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                items(items = filteredLinks, key = { it.id }) { link ->
                    val dismissState = rememberSwipeToDismissBoxState(
                        confirmValueChange = { value ->
                            when (value) {
                                SwipeToDismissBoxValue.EndToStart -> {
                                    // Swipe Left -> Delete
                                    viewModel.deleteLink(link)
                                    scope.launch {
                                        val result = snackbarHostState.showSnackbar(
                                            message = "Lien supprimé",
                                            actionLabel = "Annuler",
                                            duration = SnackbarDuration.Short
                                        )
                                        if (result == SnackbarResult.ActionPerformed) {
                                            viewModel.insertLink(link)
                                        }
                                    }
                                    true
                                }
                                SwipeToDismissBoxValue.StartToEnd -> {
                                    // Swipe Right -> Favorite toggle
                                    viewModel.updateLink(link.copy(isFavorite = !link.isFavorite))
                                    false // back to position nicely
                                }
                                else -> false
                            }
                        }
                    )

                    SwipeToDismissBox(
                        state = dismissState,
                        backgroundContent = {
                            val color = when (dismissState.dismissDirection) {
                                SwipeToDismissBoxValue.StartToEnd -> MaterialTheme.colorScheme.primaryContainer
                                SwipeToDismissBoxValue.EndToStart -> MaterialTheme.colorScheme.errorContainer
                                else -> Color.Transparent
                            }
                            val icon = when (dismissState.dismissDirection) {
                                SwipeToDismissBoxValue.StartToEnd -> Icons.Rounded.Favorite
                                SwipeToDismissBoxValue.EndToStart -> Icons.Default.Delete
                                else -> null
                            }
                            val iconColor = when (dismissState.dismissDirection) {
                                SwipeToDismissBoxValue.StartToEnd -> MaterialTheme.colorScheme.primary
                                SwipeToDismissBoxValue.EndToStart -> MaterialTheme.colorScheme.error
                                else -> Color.Transparent
                            }
                            val textText = when (dismissState.dismissDirection) {
                                SwipeToDismissBoxValue.StartToEnd -> if (link.isFavorite) "Retirer Favori" else "Favoriser"
                                SwipeToDismissBoxValue.EndToStart -> "Supprimer"
                                else -> ""
                            }

                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(24.dp))
                                    .background(color)
                                    .padding(horizontal = 24.dp),
                                contentAlignment = if (dismissState.dismissDirection == SwipeToDismissBoxValue.StartToEnd) Alignment.CenterStart else Alignment.CenterEnd
                            ) {
                                if (icon != null) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        if (dismissState.dismissDirection == SwipeToDismissBoxValue.StartToEnd) {
                                            Icon(icon, contentDescription = null, tint = iconColor, modifier = Modifier.size(24.dp))
                                            Spacer(modifier = Modifier.width(12.dp))
                                            Text(textText, color = iconColor, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                        } else {
                                            Text(textText, color = iconColor, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                            Spacer(modifier = Modifier.width(12.dp))
                                            Icon(icon, contentDescription = null, tint = iconColor, modifier = Modifier.size(24.dp))
                                        }
                                    }
                                }
                            }
                        },
                        modifier = Modifier.animateItem(),
                        content = {
                            LinkCard(
                                link = link,
                                category = categories.find { it.id == link.categoryId },
                                onDelete = {
                                    viewModel.deleteLink(link)
                                    scope.launch {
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
                    )
                }
            }
        }
    }
}

// ------------------- VIEW 3: CATÉGORIES / DOSSIERS MANAGER -------------------
@Composable
fun CategoriesView(
    viewModel: LinkViewModel,
    categories: List<Category>,
    links: List<Link>,
    onSelectCategory: (Int) -> Unit
) {
    var newCategoryName by remember { mutableStateOf("") }
    var selectedHex by remember { mutableStateOf("#7A87B0") }
    
    val presetColors = listOf(
        Pair("#7A87B0", Indigo505),
        Pair("#7EA18F", Emerald505),
        Pair("#BD8E96", Rose505),
        Pair("#C78A69", Orange505),
        Pair("#C7AF84", Amber505),
        Pair("#6C8BB0", Blue605),
        Pair("#9A8CB3", Violet505)
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // Form to add a Category
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = "Créer un nouveau Dossier",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                
                OutlinedTextField(
                    value = newCategoryName,
                    onValueChange = { newCategoryName = it },
                    label = { Text("Nom du dossier") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha=0.4f)
                    ),
                    singleLine = true
                )
                
                // Color Picker Row
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Sélectionner la teinte :",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextMuted,
                        fontWeight = FontWeight.Medium
                    )
                    
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(presetColors) { (hex, color) ->
                            val isSelected = selectedHex == hex
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(color)
                                    .clickable { selectedHex = hex }
                                    .padding(4.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                if (isSelected) {
                                    Box(
                                        modifier = Modifier
                                            .size(16.dp)
                                            .clip(CircleShape)
                                            .background(Color.White)
                                    )
                                }
                            }
                        }
                    }
                }
                
                Button(
                    onClick = {
                        if (newCategoryName.isNotBlank()) {
                            viewModel.insertCategory(Category(name = newCategoryName, colorHex = selectedHex))
                            newCategoryName = ""
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    enabled = newCategoryName.isNotBlank()
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Créer le dossier", fontWeight = FontWeight.Bold)
                }
            }
        }

        Text(
            text = "MES DOSSIERS ACTIFS",
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 1.sp),
            color = Slate505,
            modifier = Modifier.padding(start = 4.dp)
        )

        // Grid of Categories
        if (categories.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxWidth().weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Text("Aucun dossier créé. Créez votre premier dossier ci-dessus.", color = TextMuted, textAlign = TextAlign.Center)
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(categories) { category ->
                    val parsedColor = try {
                        parseSoberColor(category.colorHex)
                    } catch (e: Exception) {
                        MaterialTheme.colorScheme.primary
                    }
                    val count = links.count { it.categoryId == category.id }

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(130.dp)
                            .clickable { onSelectCategory(category.id) },
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(
                            modifier = Modifier
                                .padding(16.dp)
                                .fillMaxSize(),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(parsedColor.copy(alpha = 0.15f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Default.Folder, contentDescription = null, tint = parsedColor, modifier = Modifier.size(20.dp))
                                }
                                
                                // Clean trash button
                                IconButton(
                                    onClick = { viewModel.deleteCategory(category) },
                                    modifier = Modifier.size(24.dp)
                                ) {
                                    Icon(Icons.Default.Delete, contentDescription = "Supprimer", tint = MaterialTheme.colorScheme.error.copy(alpha=0.7f), modifier = Modifier.size(16.dp))
                                }
                            }
                            
                            Column {
                                Text(
                                    text = category.name.uppercase(),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "$count liens",
                                    fontSize = 11.sp,
                                    color = TextMuted
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// ------------------- VIEW 4: FAVORIS EXCLUSIFS -------------------
@Composable
fun FavoritesView(
    viewModel: LinkViewModel,
    links: List<Link>,
    categories: List<Category>,
    snackbarHostState: SnackbarHostState
) {
    val favLinks = links.filter { it.isFavorite }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (favLinks.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(32.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Favorite, contentDescription = null, modifier = Modifier.size(36.dp), tint = Color(0xFFBD8E96))
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        "Aucun favori enregistré",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        "Glissez un de vos liens vers la droite ou cliquez sur l'icône de cœur pour l'enregistrer dans ce coffre.",
                        fontSize = 13.sp,
                        color = TextMuted,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                item {
                    Text(
                        text = "VOS LIENS COUP DE COEUR",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 1.sp),
                        color = Slate505,
                        modifier = Modifier.padding(start = 4.dp)
                    )
                }
                
                items(favLinks) { link ->
                    LinkCard(
                        link = link,
                        category = categories.find { it.id == link.categoryId },
                        onDelete = { viewModel.deleteLink(link) },
                        onUpdateLink = { updatedLink -> viewModel.updateLink(updatedLink) }
                    )
                }
            }
        }
    }
}

// ------------------- VIEW 5: RAPPELS & ECHEANCES -------------------
@Composable
fun RemindersView(
    viewModel: LinkViewModel,
    links: List<Link>,
    categories: List<Category>,
    snackbarHostState: SnackbarHostState
) {
    val reminderLinks = links.filter { it.hasReminder && it.dueDate != null }
    val now = System.currentTimeMillis()
    
    // Categorize reminders
    val lateReminders = reminderLinks.filter { it.dueDate!! < now }
    val futureReminders = reminderLinks.filter { it.dueDate!! >= now }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (reminderLinks.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(32.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Notifications, contentDescription = null, modifier = Modifier.size(36.dp), tint = Color(0xFFC7AF84))
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        "Aucun rappel programmé",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        "Configurez des alertes d'agenda lors de l'enregistrement de vos URL pour vous souvenir d'en faire la lecture.",
                        fontSize = 13.sp,
                        color = TextMuted,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                // Late Section
                if (lateReminders.isNotEmpty()) {
                    item {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Warning, contentDescription = null, tint = Color(0xFFD06B6B), modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "EN RETARD ⚠️ (${lateReminders.size})",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 1.sp),
                                color = Color(0xFFD06B6B)
                            )
                        }
                    }
                    
                    items(lateReminders) { link ->
                        Box(modifier = Modifier.fillMaxWidth()) {
                            LinkCard(
                                link = link,
                                category = categories.find { it.id == link.categoryId },
                                onDelete = { viewModel.deleteLink(link) },
                                onUpdateLink = { updatedLink -> viewModel.updateLink(updatedLink) }
                            )
                        }
                    }
                }
                
                // Upcoming / Future Section
                if (futureReminders.isNotEmpty()) {
                    item {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Schedule, contentDescription = null, tint = Color(0xFF7EA18F), modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "PLANIFIÉS 🗓️ (${futureReminders.size})",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 1.sp),
                                color = Color(0xFF7EA18F)
                            )
                        }
                    }
                    
                    items(futureReminders) { link ->
                        LinkCard(
                            link = link,
                            category = categories.find { it.id == link.categoryId },
                            onDelete = { viewModel.deleteLink(link) },
                            onUpdateLink = { updatedLink -> viewModel.updateLink(updatedLink) }
                        )
                    }
                }
            }
        }
    }
}

// ------------------- VIEW 6: STATISTIQUES & ANALYSES (WITH DONUT GRAPH) -------------------
@Composable
fun StatisticsView(
    links: List<Link>,
    categories: List<Category>
) {
    val totalLinks = links.size
    val totalClicks = links.sumOf { it.clickCount }
    val avgClicks = if (totalLinks > 0) String.format("%.1f", totalClicks.toDouble() / totalLinks) else "0"
    val favoritesCount = links.count { it.isFavorite }
    
    // Sort links by click count
    val topFivePopular = links.sortedByDescending { it.clickCount }.take(5).filter { it.clickCount > 0 }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // Stats grid
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Card(
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Vue globale clicks", fontSize = 11.sp, color = TextMuted)
                    Text("$totalClicks clics", fontSize = 20.sp, fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.primary)
                    Text("Trafic cumulé", fontSize = 10.sp, color = Slate505)
                }
            }

            Card(
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Ratio d'utilisation", fontSize = 11.sp, color = TextMuted)
                    Text("$avgClicks / lien", fontSize = 20.sp, fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.secondary)
                    Text("Moyenne consultations", fontSize = 10.sp, color = Slate505)
                }
            }
        }

        // Custom Donut Chart Arc drawing
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Répartition des liens par dossiers",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.align(Alignment.Start)
                )

                if (totalLinks == 0) {
                    Box(
                        modifier = Modifier.height(130.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("Aucun lien enregistré pour l'analyse.", color = TextMuted)
                    }
                } else {
                    // Group links by categoryId
                    val catGroups = links.groupBy { it.categoryId }
                    val elements = categories.map { category ->
                        val count = catGroups[category.id]?.size ?: 0
                        val color = try { parseSoberColor(category.colorHex) } catch (e: Exception) { Color.Gray }
                        Triple(category.name, count, color)
                    }.filter { it.second > 0 }

                    val uncategorizedCount = links.count { it.categoryId == null }
                    val finalElements = if (uncategorizedCount > 0) {
                        elements + Triple("Sans Dossier", uncategorizedCount, Slate505)
                    } else elements

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(24.dp)
                    ) {
                        // Graphique donut
                        Canvas(modifier = Modifier.size(110.dp)) {
                            var currentStartAngle = 0f
                            finalElements.forEach { (_, count, color) ->
                                val sweepAngle = (count.toFloat() / totalLinks) * 360f
                                drawArc(
                                    color = color,
                                    startAngle = currentStartAngle,
                                    sweepAngle = sweepAngle,
                                    useCenter = false,
                                    style = Stroke(width = 16.dp.toPx())
                                )
                                currentStartAngle += sweepAngle
                            }
                        }
                        
                        // Légende
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            finalElements.forEach { (name, count, color) ->
                                val percentage = ((count.toFloat() / totalLinks) * 100).toInt()
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(color)
                                    )
                                    Text(
                                        text = "$name ($percentage%)",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Leaderboard Top 5 Visites
        if (topFivePopular.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "TOP 5 DES LIENS PLUS VISITÉS 🏆",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 1.sp),
                    color = Slate505,
                    modifier = Modifier.padding(start = 4.dp)
                )

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    topFivePopular.forEachIndexed { idx, link ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp).fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                                    // Golden rank index
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(
                                                when (idx) {
                                                    0 -> Color(0xFFC7AF84).copy(alpha = 0.15f) // Gold
                                                    1 -> Color(0xFF8EA0B1).copy(alpha = 0.15f) // Silver
                                                    2 -> Color(0xFFAC8870).copy(alpha = 0.15f) // Bronze
                                                    else -> MaterialTheme.colorScheme.background
                                                }
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "#${idx + 1}",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = when (idx) {
                                                0 -> Color(0xFFC7AF84)
                                                1 -> Color(0xFF8EA0B1)
                                                2 -> Color(0xFFAC8870)
                                                else -> Slate505
                                            }
                                        )
                                    }
                                    
                                    Spacer(modifier = Modifier.width(12.dp))
                                    
                                    Column {
                                        Text(
                                            text = link.title.ifEmpty { "Sans titre" },
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = link.url,
                                            fontSize = 11.sp,
                                            color = TextMuted,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                
                                Text(
                                    text = "${link.clickCount} clics",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Black,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// ------------------- VIEW 7: PARAMÈTRES / ZONE DE DANGER -------------------
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsView(
    viewModel: LinkViewModel,
    categories: List<Category>
) {
    var newCategoryName by remember { mutableStateOf("") }
    var isCloudSyncEnabled by remember { mutableStateOf(false) }
    var showConfirmDialog by remember { mutableStateOf(false) }

    if (showConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showConfirmDialog = false },
            title = { Text("Confirmer la suppression") },
            text = { Text("Voulez-vous vraiment supprimer définitivement TOUS vos liens web ? Cette action est définitive.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteAllLinks()
                        showConfirmDialog = false
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Supprimer tout")
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmDialog = false }) {
                    Text("Annuler")
                }
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp)
    ) {
        // Cloud Sync Options
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Row(
                modifier = Modifier
                    .padding(20.dp)
                    .fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.CloudSync, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.width(16.dp))
                    Column {
                        Text("Synchronisation Cloud", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                        Text("Sauvegarde en ligne Firebase", style = MaterialTheme.typography.bodyMedium, color = TextMuted)
                    }
                }
                Switch(
                    checked = isCloudSyncEnabled,
                    onCheckedChange = { isCloudSyncEnabled = it }
                )
            }
        }

        // Zone de Danger
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.12f))
        ) {
            Row(
                modifier = Modifier
                    .padding(20.dp)
                    .fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Zone de Danger", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.error)
                    Text("Vider l'application et supprimer tous les liens.", fontSize = 12.sp, color = TextMuted)
                }
                Button(
                    onClick = { showConfirmDialog = true },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Vider")
                }
            }
        }

        // Folders list and visual highlights inside Settings
        Text(
            text = "Gestion des catégories",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = newCategoryName,
                onValueChange = { newCategoryName = it },
                label = { Text("Nouveau dossier") },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha=0.4f)
                ),
                singleLine = true
            )
            Button(
                onClick = {
                    if (newCategoryName.isNotBlank()) {
                        viewModel.insertCategory(Category(name = newCategoryName, colorHex = "#7A87B0"))
                        newCategoryName = ""
                    }
                },
                modifier = Modifier.height(56.dp),
                shape = RoundedCornerShape(16.dp),
                enabled = newCategoryName.isNotBlank()
            ) {
                Text("Ajouter")
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                categories.forEach { category ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(category.name.uppercase(), fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                        IconButton(onClick = { viewModel.deleteCategory(category) }) {
                            Icon(Icons.Default.Delete, contentDescription = "Supprimer", tint = MaterialTheme.colorScheme.error.copy(alpha=0.8f), modifier = Modifier.size(20.dp))
                        }
                    }
                }
            }
        }
    }
}

// ------------------- HELPER MUTED COMPOSABLES -------------------

@Composable
fun CategoryChip(
    name: String,
    isSelected: Boolean,
    color: Color?,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (isSelected) {
            color?.copy(alpha = 0.15f) ?: MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surface
        },
        border = if (isSelected) {
            androidx.compose.foundation.BorderStroke(2.dp, color ?: MaterialTheme.colorScheme.primary)
        } else {
            androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
        },
        tonalElevation = if (isSelected) 0.dp else 1.dp
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
        ) {
            if (color != null) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(color)
                )
                Spacer(modifier = Modifier.width(8.dp))
            }
            Text(
                text = name,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                color = if (isSelected) {
                    color ?: MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f)
                }
            )
        }
    }
}

@Composable
fun LinkCard(
    link: Link,
    category: Category?,
    onDelete: () -> Unit,
    onUpdateLink: (Link) -> Unit
) {
    val context = LocalContext.current
    var isStatsExpanded by remember { mutableStateOf(false) }
    
    val categoryColor = try {
        category?.colorHex?.let { parseSoberColor(it) } ?: Slate505
    } catch (e: Exception) {
        Slate505
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable {
                try {
                    var finalUrl = link.url
                    if (!finalUrl.startsWith("http://") && !finalUrl.startsWith("https://")) {
                        finalUrl = "https://$finalUrl"
                    }
                    onUpdateLink(
                        link.copy(
                            clickCount = link.clickCount + 1,
                            lastOpenedTimestamp = System.currentTimeMillis()
                        )
                    )
                    val intent = android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(finalUrl))
                    context.startActivity(intent)
                } catch (e: Exception) {
                    // Ignore
                }
            },
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column {
            // Hero Image if present (from metadata scraping)
            if (!link.imageUrl.isNullOrBlank()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                ) {
                    coil.compose.AsyncImage(
                        model = link.imageUrl,
                        contentDescription = "Aperçu de l'image",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                    )
                    
                    // Category badge floating inside card image
                    category?.let { cat ->
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(12.dp)
                                .background(categoryColor.copy(alpha = 0.9f), RoundedCornerShape(10.dp))
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = cat.name.uppercase(),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White,
                                letterSpacing = 0.5.sp
                            )
                        }
                    }
                }
            }

            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Header (Favicon, Domain name, controls)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Favicon loader
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .background(MaterialTheme.colorScheme.background, RoundedCornerShape(8.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            val host = try { android.net.Uri.parse(link.url).host } catch (e: Exception) { null }
                            if (host != null) {
                                coil.compose.AsyncImage(
                                    model = "https://www.google.com/s2/favicons?domain=${host}&sz=128",
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp).clip(RoundedCornerShape(2.dp))
                                )
                            } else {
                                Icon(Icons.Default.CloudQueue, contentDescription = null, tint = Slate505, modifier = Modifier.size(14.dp))
                            }
                        }
                        
                        Spacer(modifier = Modifier.width(10.dp))
                        
                        val domainLabel = try {
                            val hostStr = android.net.Uri.parse(link.url).host ?: link.url
                            hostStr.removePrefix("www.")
                        } catch (e: Exception) {
                            "Lien"
                        }
                        
                        Text(
                            text = domainLabel,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Slate505,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    // Favorite / share / delete row
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        // Favorite checkbox
                        IconButton(
                            onClick = { onUpdateLink(link.copy(isFavorite = !link.isFavorite)) },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = if (link.isFavorite) Icons.Filled.Favorite else Icons.Rounded.FavoriteBorder,
                                contentDescription = "Favoris",
                                tint = if (link.isFavorite) Color(0xFFBD8E96) else TextMuted,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        
                        // Share icon
                        IconButton(
                            onClick = {
                                try {
                                    val sendIntent = android.content.Intent().apply {
                                        action = android.content.Intent.ACTION_SEND
                                        putExtra(android.content.Intent.EXTRA_TEXT, link.url)
                                        type = "text/plain"
                                    }
                                    val shareIntent = android.content.Intent.createChooser(sendIntent, "Partager via")
                                    context.startActivity(shareIntent)
                                } catch (e: Exception) {}
                            },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(Icons.Default.Share, contentDescription = "Partager", tint = TextMuted, modifier = Modifier.size(16.dp))
                        }
                    }
                }

                // Title and description
                Text(
                    text = link.title.ifEmpty { "Sans titre" },
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                if (!link.description.isNullOrBlank()) {
                    Text(
                        text = link.description,
                        fontSize = 13.sp,
                        color = TextMuted,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        lineHeight = 18.sp
                    )
                }

                // Bottom Metadata tags row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Category badge if no hero image was rendered
                        if (link.imageUrl.isNullOrBlank() && category != null) {
                            Box(
                                modifier = Modifier
                                    .background(categoryColor.copy(alpha = 0.12f), RoundedCornerShape(8.dp))
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = category.name.uppercase(),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = categoryColor
                                )
                            }
                        }

                        // Reminder indicators
                        if (link.hasReminder && link.dueDate != null) {
                            val sdf = SimpleDateFormat("dd MMM, HH:mm", Locale.FRANCE)
                            val dateStr = sdf.format(Date(link.dueDate))
                            
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .background(Color(0xFFC7AF84).copy(alpha = 0.12f), RoundedCornerShape(8.dp))
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Icon(Icons.Default.Notifications, contentDescription = null, tint = Color(0xFFC7AF84), modifier = Modifier.size(10.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(dateStr, fontSize = 10.sp, color = Color(0xFFC7AF84), fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    
                    // Stats drop trigger
                    IconButton(
                        onClick = { isStatsExpanded = !isStatsExpanded },
                        modifier = Modifier.size(24.dp)
                    ) {
                        Icon(
                            imageVector = if (isStatsExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = "Afficher les détails de visite",
                            tint = TextMuted,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                // Stats Collapsible section
                AnimatedVisibility(
                    visible = isStatsExpanded,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.background)
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val addedSdf = SimpleDateFormat("dd MMMM yyyy, HH:mm", Locale.FRANCE)
                        val addedStr = addedSdf.format(Date(link.timestamp))
                        
                        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            Text("Enregistré le :", fontSize = 11.sp, color = TextMuted)
                            Text(addedStr, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                        }
                        
                        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            Text("Nombre de visites :", fontSize = 11.sp, color = TextMuted)
                            Text("${link.clickCount} clics", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        }

                        if (link.lastOpenedTimestamp != null) {
                            val lastStr = addedSdf.format(Date(link.lastOpenedTimestamp))
                            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                Text("Dernière visite :", fontSize = 11.sp, color = TextMuted)
                                Text(lastStr, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                            }
                        }
                        
                        if (!link.fullTextContent.isNullOrBlank()) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f), modifier = Modifier.padding(vertical = 4.dp))
                            Text(
                                "Texte de la page indexé (Recherche intégrale)",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = link.fullTextContent.take(160) + "...",
                                fontSize = 11.sp,
                                color = TextMuted,
                                fontStyle = androidx.compose.ui.text.font.FontStyle.Italic,
                                lineHeight = 14.sp
                            )
                        }

                        Spacer(modifier = Modifier.height(6.dp))
                        Button(
                            onClick = onDelete,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha=0.2f),
                                contentColor = MaterialTheme.colorScheme.error
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth().height(32.dp),
                            contentPadding = PaddingValues(0.dp)
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(12.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Supprimer définitivement", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}
