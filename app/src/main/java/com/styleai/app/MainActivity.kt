package com.styleai.app

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Checkroom
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Style
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import android.widget.ImageView
import java.io.File
import java.util.UUID

private val Ink = Color(0xFF111111)
private val Panel = Color(0xFF1D1D1D)
private val Gold = Color(0xFFD6B36A)
private val Cream = Color(0xFFF3EBDD)
private val Muted = Color(0xFFAAA49A)

data class Garment(val id: String, val path: String, val category: String, val color: String = "Unknown")
data class SavedLook(val id: String, val occasion: String, val garmentIds: List<String>)
private val garmentTypes = listOf("Top", "Shirt", "T-shirt", "Sweater", "Jacket", "Coat", "Trousers", "Jeans", "Shorts", "Skirt", "Dress", "Shoes", "Bag", "Accessory", "Unsorted")
private val garmentColors = listOf("Black", "White", "Grey", "Navy", "Blue", "Beige", "Brown", "Cream", "Green", "Olive", "Red", "Pink", "Purple", "Yellow", "Orange", "Multi-color", "Unknown")

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { StyleAiApp() }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StyleAiApp() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("style_ai", 0) }
    var garments by remember { mutableStateOf(loadGarments(prefs)) }
    var savedLooks by remember { mutableStateOf(loadSavedLooks(prefs)) }
    var selectedTab by remember { mutableIntStateOf(0) }
    var occasion by remember { mutableStateOf("Everyday") }
    var selectedIds by remember { mutableStateOf(setOf<String>()) }
    var matchFeedback by remember { mutableStateOf("") }
    var showAiInfo by remember { mutableStateOf(false) }

    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(20)
    ) { uris ->
        val added = uris.mapNotNull { uri ->
            val saved = saveImage(context, uri)
            if (saved != null) Garment(UUID.randomUUID().toString(), saved, "Unsorted", "Unknown") else null
        }
        val updated = garments + added
        garments = updated
        storeGarments(prefs, updated)
    }

    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Gold,
            background = Ink,
            surface = Panel,
            onPrimary = Ink,
            onBackground = Cream,
            onSurface = Cream
        )
    ) {
        Scaffold(
            containerColor = Ink,
            bottomBar = {
                NavigationBar(containerColor = Panel, contentColor = Cream) {
                    NavigationBarItem(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        icon = { Icon(Icons.Default.Style, null) },
                        label = { Text("Style") }
                    )
                    NavigationBarItem(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        icon = { Icon(Icons.Default.Checkroom, null) },
                        label = { Text("Wardrobe") }
                    )
                    NavigationBarItem(
                        selected = selectedTab == 2,
                        onClick = { selectedTab = 2 },
                        icon = { Icon(Icons.Default.Favorite, null) },
                        label = { Text("Saved") }
                    )
                }
            }
        ) { padding ->
            Column(
                modifier = Modifier.fillMaxSize().padding(padding)
                    .padding(horizontal = 20.dp)
                    .then(if (selectedTab == 1) Modifier else Modifier.verticalScroll(rememberScrollState()))
            ) {
                Spacer(Modifier.height(24.dp))
                Text("STYLE AI", color = Gold, fontSize = 13.sp, fontWeight = FontWeight.Bold, letterSpacing = 3.sp)
                Text(
                    if (selectedTab == 1) "Your wardrobe" else if (selectedTab == 2) "Saved looks" else "Dress with confidence",
                    color = Cream, fontSize = 29.sp, fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    if (selectedTab == 1) "A private home for the pieces you own."
                    else if (selectedTab == 2) "Your favourite combinations will live here."
                    else "A little inspiration for what to wear today.",
                    color = Muted, fontSize = 14.sp
                )
                Spacer(Modifier.height(22.dp))

                when (selectedTab) {
                    1 -> WardrobeScreen(garments, selectedIds, modifier = Modifier.weight(1f), onToggle = { id ->
                        selectedIds = if (id in selectedIds) selectedIds - id else selectedIds + id
                    }, onAdd = {
                        picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }, onUpdate = { updated ->
                        garments = garments.map { if (it.id == updated.id) updated else it }
                        storeGarments(prefs, garments)
                    }, onDelete = { item ->
                        File(item.path).delete()
                        garments = garments.filterNot { it.id == item.id }
                        selectedIds = selectedIds - item.id
                        storeGarments(prefs, garments)
                    })
                    2 -> SavedLooksScreen(
                        looks = savedLooks,
                        garments = garments,
                        onWearAgain = { look ->
                            selectedIds = look.garmentIds.filter { id -> garments.any { it.id == id } }.toSet()
                            selectedTab = 0
                        },
                        onDelete = { look ->
                            savedLooks = savedLooks.filterNot { it.id == look.id }
                            storeSavedLooks(prefs, savedLooks)
                        }
                    )
                    else -> {
                        Text("CHOOSE AN OCCASION", color = Gold, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
                        Spacer(Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("Everyday", "Work", "Date", "Party").forEach { label ->
                                FilterChip(
                                    selected = occasion == label,
                                    onClick = { occasion = label },
                                    label = { Text(label) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = Gold,
                                        selectedLabelColor = Ink,
                                        labelColor = Cream
                                    )
                                )
                            }
                        }
                        Spacer(Modifier.height(18.dp))
                        OutfitPreview(garments = garments.filter { it.id in selectedIds }, onChoose = { selectedTab = 1 })
                        if (selectedIds.isNotEmpty()) {
                            Spacer(Modifier.height(8.dp))
                            OutlinedButton(
                                onClick = {
                                    val look = SavedLook(
                                        id = UUID.randomUUID().toString(),
                                        occasion = occasion,
                                        garmentIds = garments.filter { it.id in selectedIds }.map { it.id }
                                    )
                                    savedLooks = listOf(look) + savedLooks
                                    storeSavedLooks(prefs, savedLooks)
                                    matchFeedback = "Look saved. You can find it anytime in the Saved tab."
                                },
                                modifier = Modifier.fillMaxWidth(),
                                border = androidx.compose.foundation.BorderStroke(1.dp, Gold)
                            ) {
                                Icon(Icons.Default.Favorite, null, tint = Gold)
                                Spacer(Modifier.width(8.dp))
                                Text("Save this look", color = Gold)
                            }
                        }
                        Spacer(Modifier.height(14.dp))
                        MatchTools(
                            selected = garments.filter { it.id in selectedIds },
                            wardrobe = garments,
                            feedback = matchFeedback,
                            onManualMatch = { matchFeedback = manualMatchFeedback(garments.filter { it.id in selectedIds }) },
                            onAutoMatch = {
                                val suggestion = findAutomaticMatch(garments, occasion)
                                if (suggestion.isEmpty()) {
                                    matchFeedback = "Add and label at least one top and one bottom in your wardrobe. Shoes are optional."
                                } else {
                                    selectedIds = suggestion.map { it.id }.toSet()
                                    matchFeedback = "A suggested outfit has been selected from your own wardrobe. Review the colors and occasion before wearing it."
                                }
                            },
                            onAiMatch = { showAiInfo = true }
                        )
                        Spacer(Modifier.height(18.dp))
                        Card(
                            colors = CardDefaults.cardColors(containerColor = Panel),
                            shape = RoundedCornerShape(24.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(Modifier.padding(20.dp)) {
                                Text("YOUR DAILY EDIT", color = Gold, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
                                Spacer(Modifier.height(12.dp))
                                Text("Build your look.", color = Cream, fontSize = 24.sp, fontWeight = FontWeight.SemiBold)
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    "Add the clothes you own to your wardrobe. Style AI will be ready to help you create combinations from your own pieces.",
                                    color = Muted, fontSize = 14.sp, lineHeight = 21.sp
                                )
                                Spacer(Modifier.height(18.dp))
                                Button(
                                    onClick = {
                                        selectedTab = 1
                                        picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = Gold, contentColor = Ink),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Default.Add, null)
                                    Spacer(Modifier.width(8.dp))
                                    Text("Add clothes")
                                }
                            }
                        }
                        Spacer(Modifier.height(18.dp))
                        Text("WARDROBE SNAPSHOT", color = Gold, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
                        Spacer(Modifier.height(8.dp))
                        Text(garments.size.toString() + " pieces saved", color = Cream, fontSize = 20.sp, fontWeight = FontWeight.Medium)
                        Text("Your photos are stored on this device.", color = Muted, fontSize = 12.sp)
                    }
                }
            }
        }
        if (showAiInfo) {
            AlertDialog(
                onDismissRequest = { showAiInfo = false },
                containerColor = Panel,
                titleContentColor = Cream,
                textContentColor = Cream,
                title = { Text("AI Stylist") },
                text = { Text("Real AI photo recognition and styling are not connected yet. This needs a secure AI service connection. The manual matcher and wardrobe-based automatic suggestions are available separately.") },
                confirmButton = { TextButton(onClick = { showAiInfo = false }) { Text("Got it", color = Gold) } }
            )
        }
    }
}

@Composable
fun WardrobeScreen(
    garments: List<Garment>,
    selectedIds: Set<String>,
    modifier: Modifier = Modifier,
    onToggle: (String) -> Unit,
    onAdd: () -> Unit,
    onUpdate: (Garment) -> Unit,
    onDelete: (Garment) -> Unit
) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Text(garments.size.toString() + " items", color = Muted, modifier = Modifier.weight(1f))
        Button(onClick = onAdd, colors = ButtonDefaults.buttonColors(containerColor = Gold, contentColor = Ink)) {
            Icon(Icons.Default.Add, null)
            Text(" Add")
        }
    }
    Spacer(Modifier.height(14.dp))
    if (garments.isEmpty()) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Default.Checkroom, null, tint = Gold, modifier = Modifier.size(52.dp))
                Spacer(Modifier.height(12.dp))
                Text("Your wardrobe is waiting", color = Cream, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                Text("Tap Add to upload your first clothing photos.", color = Muted, fontSize = 13.sp)
            }
        }
    } else {
        LazyVerticalGrid(
            modifier = modifier.fillMaxWidth(),
            columns = GridCells.Fixed(2),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(bottom = 20.dp)
        ) {
            items(garments, key = { it.id }) { item ->
                var showTypeDialog by remember(item.id) { mutableStateOf(false) }
                var showColorDialog by remember(item.id) { mutableStateOf(false) }
                Card(
                    colors = CardDefaults.cardColors(containerColor = Panel),
                    shape = RoundedCornerShape(18.dp),
                    border = if (item.id in selectedIds) androidx.compose.foundation.BorderStroke(2.dp, Gold) else null,
                ) {
                    Column {
                        AndroidView(
                            factory = { viewContext ->
                                ImageView(viewContext).apply {
                                    scaleType = ImageView.ScaleType.CENTER_CROP
                                }
                            },
                            update = { imageView ->
                                imageView.setImageURI(Uri.fromFile(File(item.path)))
                            },
                            modifier = Modifier.fillMaxWidth().height(170.dp)
                        )
                        Button(
                            onClick = { onToggle(item.id) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (item.id in selectedIds) Gold else Color(0xFF333333),
                                contentColor = if (item.id in selectedIds) Ink else Cream
                            ),
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp)
                        ) {
                            Text(if (item.id in selectedIds) "Selected ✓" else "Select")
                        }
                        OutlinedButton(onClick = { showTypeDialog = true }, modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp), border = androidx.compose.foundation.BorderStroke(1.dp, Gold), contentPadding = PaddingValues(4.dp)) {
                            Text("Type: ${item.category}", color = Cream, fontSize = 11.sp)
                        }
                        OutlinedButton(onClick = { showColorDialog = true }, modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp), border = androidx.compose.foundation.BorderStroke(1.dp, Gold), contentPadding = PaddingValues(4.dp)) {
                            Text("Color: ${item.color}", color = Cream, fontSize = 11.sp)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(if (item.id in selectedIds) "Selected" else item.category, color = if (item.id in selectedIds) Gold else Cream, modifier = Modifier.weight(1f), fontSize = 13.sp, fontWeight = if (item.id in selectedIds) FontWeight.Bold else FontWeight.Normal)
                            IconButton(onClick = { onDelete(item) }) {
                                Icon(Icons.Default.Delete, "Delete", tint = Muted)
                            }
                        }
                    }
                }
                if (showTypeDialog) ChoiceDialog("Choose clothing type", garmentTypes, item.category, { showTypeDialog = false }) { onUpdate(item.copy(category = it)) }
                if (showColorDialog) ChoiceDialog("Choose main color", garmentColors, item.color, { showColorDialog = false }) { onUpdate(item.copy(color = it)) }
            }
        }
    }
}

@Composable
fun MatchTools(
    selected: List<Garment>,
    wardrobe: List<Garment>,
    feedback: String,
    onManualMatch: () -> Unit,
    onAutoMatch: () -> Unit,
    onAiMatch: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = Panel),
        shape = RoundedCornerShape(22.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(16.dp)) {
            Text("OUTFIT MATCHING", color = Gold, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp)
            Spacer(Modifier.height(6.dp))
            Text("Choose how you want to build a look.", color = Muted, fontSize = 13.sp)
            Spacer(Modifier.height(12.dp))
            Button(
                onClick = onManualMatch,
                enabled = selected.isNotEmpty(),
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = Gold, contentColor = Ink, disabledContainerColor = Color(0xFF444444))
            ) { Text("Manual match selected clothes") }
            OutlinedButton(
                onClick = onAutoMatch,
                enabled = wardrobe.size >= 2,
                modifier = Modifier.fillMaxWidth(),
                border = androidx.compose.foundation.BorderStroke(1.dp, Gold)
            ) { Text("Find outfit from my wardrobe", color = Gold) }
            OutlinedButton(
                onClick = onAiMatch,
                modifier = Modifier.fillMaxWidth(),
                border = androidx.compose.foundation.BorderStroke(1.dp, Muted)
            ) { Text("AI Stylist – connection needed", color = Cream) }
            if (feedback.isNotBlank()) {
                Spacer(Modifier.height(10.dp))
                Text(feedback, color = Cream, fontSize = 13.sp, lineHeight = 19.sp)
            }
        }
    }
}

fun findAutomaticMatch(items: List<Garment>, occasion: String): List<Garment> {
    val tops = items.filter { it.category in listOf("Top", "Shirt", "T-shirt", "Sweater") }
    val bottoms = items.filter { it.category in listOf("Trousers", "Jeans", "Shorts", "Skirt") }
    val dresses = items.filter { it.category == "Dress" }
    val outerwear = items.filter { it.category in listOf("Jacket", "Coat") }
    val shoes = items.filter { it.category == "Shoes" }
    val bags = items.filter { it.category == "Bag" }
    val accessories = items.filter { it.category == "Accessory" }

    val neutral = setOf("Black", "White", "Grey", "Beige", "Brown", "Cream", "Navy")
    fun colorScore(a: Garment, b: Garment): Int {
        if (a.color == "Unknown" || b.color == "Unknown") return 1
        if (a.color == b.color) return 1
        if (a.color in neutral && b.color in neutral) return 4
        if (a.color in neutral || b.color in neutral) return 5
        return 2
    }
    fun fitScore(candidate: Garment, base: List<Garment>): Int =
        base.sumOf { colorScore(candidate, it) }

    val base = if (tops.isNotEmpty() && bottoms.isNotEmpty()) {
        tops.flatMap { top -> bottoms.map { bottom -> listOf(top, bottom) } }
            .maxByOrNull { outfit -> colorScore(outfit[0], outfit[1]) } ?: emptyList()
    } else {
        dresses.maxByOrNull { it.color != "Unknown" }?.let { listOf(it) } ?: emptyList()
    }
    if (base.isEmpty()) return emptyList()

    val result = base.toMutableList()
    fun addBest(candidates: List<Garment>) {
        candidates.filterNot { candidate -> result.any { it.id == candidate.id } }
            .maxByOrNull { fitScore(it, result) }?.let { result.add(it) }
    }

    // Complete the outfit with available pieces from the user's own wardrobe.
    addBest(shoes)
    addBest(outerwear)
    addBest(bags)
    addBest(accessories)

    // Occasion is deliberately accepted so every occasion uses the same complete-wardrobe
    // matching path; it can be used for more specific rules without dropping wardrobe items.
    return result
}

@Composable
fun ChoiceDialog(title: String, choices: List<String>, current: String, onDismiss: () -> Unit, onSelect: (String) -> Unit) {
    AlertDialog(onDismissRequest = onDismiss, title = { Text(title) }, text = {
        androidx.compose.foundation.lazy.LazyColumn(modifier = Modifier.heightIn(max = 400.dp)) {
            items(choices.size) { index ->
                val choice = choices[index]
                TextButton(onClick = { onSelect(choice); onDismiss() }, modifier = Modifier.fillMaxWidth()) {
                    Text(if (choice == current) "✓  $choice" else choice, color = if (choice == current) Gold else Cream)
                }
            }
        }
    }, confirmButton = { TextButton(onClick = onDismiss) { Text("Close", color = Gold) } }, containerColor = Panel, titleContentColor = Cream, textContentColor = Cream)
}

@Composable
fun OutfitPreview(garments: List<Garment>, onChoose: () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = Panel),
        shape = RoundedCornerShape(22.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(16.dp)) {
            Text("YOUR OUTFIT PREVIEW", color = Gold, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp)
            Spacer(Modifier.height(10.dp))
            if (garments.isEmpty()) {
                Text("Your selected pieces will appear together here.", color = Muted, fontSize = 13.sp)
                Spacer(Modifier.height(10.dp))
                OutlinedButton(onClick = onChoose, border = androidx.compose.foundation.BorderStroke(1.dp, Gold)) {
                    Text("Choose from wardrobe", color = Gold)
                }
            } else {
                Text(garments.size.toString() + " pieces in this look", color = Cream, fontSize = 13.sp)
                Spacer(Modifier.height(10.dp))
                androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(garments.size) { index ->
                        val item = garments[index]
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            AndroidView(
                                factory = { viewContext -> ImageView(viewContext).apply { scaleType = ImageView.ScaleType.CENTER_CROP } },
                                update = { imageView -> imageView.setImageURI(Uri.fromFile(File(item.path))) },
                                modifier = Modifier.size(width = 104.dp, height = 126.dp).clip(RoundedCornerShape(14.dp))
                            )
                            Text(item.category, color = Muted, fontSize = 11.sp)
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                TextButton(onClick = onChoose) { Text("Edit outfit", color = Gold) }
            }
        }
    }
}

fun manualMatchFeedback(items: List<Garment>): String {
    if (items.size < 2) return "Choose at least two pieces. Select them in Wardrobe, then return here."

    fun category(item: Garment): String {
        val value = item.category.trim().lowercase()
        return when {
            value in listOf("top", "shirt", "t-shirt", "tshirt", "sweater", "blouse", "hoodie", "jacket", "coat") -> "top"
            value in listOf("trousers", "pants", "jeans", "shorts", "skirt", "bottom") -> "bottom"
            value in listOf("dress", "jumpsuit", "romper") -> "one-piece"
            value in listOf("shoes", "sneakers", "boots", "heels", "sandals") -> "shoes"
            value in listOf("bag", "accessory") -> "accessory"
            else -> "other"
        }
    }

    val tops = items.filter { category(it) == "top" }
    val bottoms = items.filter { category(it) == "bottom" }
    val onePieces = items.filter { category(it) == "one-piece" }
    val shoes = items.filter { category(it) == "shoes" }
    val unknownTypes = items.filter { category(it) == "other" }
    val unknownColors = items.filter { it.color == "Unknown" || it.color.isBlank() }
    val neutral = setOf("Black", "White", "Grey", "Beige", "Brown", "Cream", "Navy")
    val colorNames = items.map { it.color }.filter { it !in listOf("Unknown", "Multi-color", "") }.distinct()

    if (tops.isEmpty() && bottoms.isEmpty() && onePieces.isEmpty()) {
        val labels = items.joinToString { it.category }
        return "I can't identify a main outfit piece yet. Your selected types are: " + labels + ". In Wardrobe, edit Type and choose a top, trousers, jeans, skirt, or dress."
    }

    if (onePieces.isEmpty() && (tops.isEmpty() || bottoms.isEmpty())) {
        val missing = if (tops.isEmpty()) "a top (shirt, T-shirt or sweater)" else "a bottom (trousers, jeans or skirt)"
        var message = "Your selection is missing " + missing + ". Add it to create a complete outfit. Selected: " +
            items.joinToString { it.category + " / " + it.color }
        if (unknownColors.isNotEmpty()) message += " Also set the main color for each selected item."
        return message
    }

    val colorAdvice = when {
        unknownColors.isNotEmpty() -> "Color check is incomplete: set the color for " + unknownColors.size + " selected item(s) in Wardrobe."
        colorNames.size < 2 -> "The colors are very similar; consider adding contrast with an accessory or shoes."
        colorNames.all { it in neutral } -> "Strong choice: these neutral shades are generally easy to combine."
        colorNames.any { it in neutral } -> "Good balance: the neutral piece helps anchor the stronger color."
        colorNames.size == 2 -> {
            val a = colorNames[0]
            val b = colorNames[1]
            val knownPairs = setOf(
                setOf("Blue", "White"), setOf("Navy", "Beige"), setOf("Green", "Beige"),
                setOf("Olive", "Cream"), setOf("Brown", "Cream"), setOf("Red", "Black"),
                setOf("Pink", "Grey"), setOf("Purple", "Grey"), setOf("Blue", "Beige"),
                setOf("Green", "White"), setOf("Navy", "White")
            )
            if (setOf(a, b) in knownPairs) a + " and " + b + " make a balanced color pairing."
            else "The colors can work together; keep one as the dominant color and the other as an accent."
        }
        else -> "There are several strong colors. Keep one dominant and let the others act as accents."
    }

    val structure = if (onePieces.isNotEmpty()) {
        "You have a dress or one-piece outfit. Shoes and one accessory can complete the look."
    } else {
        "You have a top and a bottom: the main outfit structure is complete."
    }
    val finishing = if (shoes.isNotEmpty()) " Shoes are included." else " Add shoes suited to the occasion to finish the look."
    val extras = if (unknownTypes.isNotEmpty()) " Review the type of " + unknownTypes.size + " item(s) marked Unsorted; they were not included in the outfit check." else ""
    return structure + finishing + " " + colorAdvice + " This is a styling-rules assessment, not AI photo recognition." + extras
}

@Composable
fun SavedLooksScreen(
    looks: List<SavedLook>,
    garments: List<Garment>,
    onWearAgain: (SavedLook) -> Unit,
    onDelete: (SavedLook) -> Unit
) {
    if (looks.isEmpty()) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Default.Favorite, null, tint = Gold, modifier = Modifier.size(48.dp))
                Spacer(Modifier.height(12.dp))
                Text("No saved looks yet", color = Cream, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                Text("Select clothes in Style and tap Save this look.", color = Muted, fontSize = 13.sp)
            }
        }
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
            looks.forEach { look ->
                val pieces = garments.filter { it.id in look.garmentIds }
                Card(
                    colors = CardDefaults.cardColors(containerColor = Panel),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Text("${look.occasion} Look", color = Cream, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(4.dp))
                        Text("${pieces.size} wardrobe pieces", color = Muted, fontSize = 13.sp)
                        Spacer(Modifier.height(12.dp))
                        if (pieces.isNotEmpty()) {
                            androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(pieces.size) { index ->
                                    val item = pieces[index]
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        AndroidView(
                                            factory = { viewContext -> ImageView(viewContext).apply { scaleType = ImageView.ScaleType.CENTER_CROP } },
                                            update = { imageView -> imageView.setImageURI(Uri.fromFile(File(item.path))) },
                                            modifier = Modifier.size(width = 76.dp, height = 92.dp).clip(RoundedCornerShape(10.dp))
                                        )
                                        Text(item.category, color = Muted, fontSize = 10.sp)
                                    }
                                }
                            }
                        } else {
                            Text("Some pieces are no longer in your wardrobe.", color = Muted, fontSize = 12.sp)
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { onWearAgain(look) },
                                enabled = pieces.isNotEmpty(),
                                colors = ButtonDefaults.buttonColors(containerColor = Gold, contentColor = Ink),
                                modifier = Modifier.weight(1f)
                            ) { Text("Wear again") }
                            OutlinedButton(
                                onClick = { onDelete(look) },
                                border = androidx.compose.foundation.BorderStroke(1.dp, Muted)
                            ) { Text("Delete", color = Cream) }
                        }
                    }
                }
            }
        }
    }
}

fun saveImage(context: android.content.Context, uri: Uri): String? {
    return try {
        val folder = File(context.filesDir, "wardrobe")
        if (!folder.exists()) folder.mkdirs()
        val destination = File(folder, UUID.randomUUID().toString() + ".jpg")
        context.contentResolver.openInputStream(uri)?.use { input ->
            destination.outputStream().use { output -> input.copyTo(output) }
        }
        if (destination.exists() && destination.length() > 0) destination.absolutePath else null
    } catch (_: Exception) {
        null
    }
}

fun loadGarments(prefs: android.content.SharedPreferences): List<Garment> {
    val raw = prefs.getString("items", "") ?: ""
    if (raw.isBlank()) return emptyList()
    return raw.split("\n").mapNotNull { line ->
        val parts = line.split("|")
        if (parts.size >= 3 && File(parts[1]).exists()) Garment(parts[0], parts[1], parts[2], parts.getOrElse(3) { "Unknown" }) else null
    }
}

fun storeGarments(prefs: android.content.SharedPreferences, items: List<Garment>) {
    val raw = items.joinToString("\n") { it.id + "|" + it.path + "|" + it.category + "|" + it.color }
    prefs.edit().putString("items", raw).apply()
}

fun loadSavedLooks(prefs: android.content.SharedPreferences): List<SavedLook> {
    val raw = prefs.getString("saved_looks", "") ?: ""
    if (raw.isBlank()) return emptyList()
    return raw.split("\n").mapNotNull { line ->
        val parts = line.split("|")
        if (parts.size < 3) null
        else SavedLook(parts[0], parts[1], parts[2].split(",").filter { it.isNotBlank() })
    }
}

fun storeSavedLooks(prefs: android.content.SharedPreferences, looks: List<SavedLook>) {
    val raw = looks.joinToString("\n") { look ->
        look.id + "|" + look.occasion + "|" + look.garmentIds.joinToString(",")
    }
    prefs.edit().putString("saved_looks", raw).apply()
}
